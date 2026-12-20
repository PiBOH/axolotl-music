package com.metrolist.desktop.sync

import com.metrolist.innertubex.extraction.AudioQuality
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.Playlist
import com.metrolist.shared.db.entities.PlaylistEntity
import com.metrolist.shared.db.entities.PlaylistSongMap
import com.metrolist.shared.db.entities.Song
import com.metrolist.shared.db.entities.SongEntity
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.ThemeMode
import com.metrolist.shared.state.SongLikeState
import com.piboh.axolotl.sync.LibrarySnapshot
import com.piboh.axolotl.sync.PlaybackSnapshot
import com.piboh.axolotl.sync.SyncClient
import com.piboh.axolotl.sync.SyncConnectionState
import com.piboh.axolotl.sync.SyncEvent
import com.piboh.axolotl.sync.SyncServer
import com.piboh.axolotl.sync.SyncSnapshot
import com.piboh.axolotl.sync.SyncedPlaylist
import com.piboh.axolotl.sync.SyncedSong
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.koin.core.context.GlobalContext

data class SyncLogLine(val at: Long, val text: String)

/**
 * Desktop half of Device Sync (protocol in `com.piboh.axolotl.sync`, relay in
 * `sync-server/` and [LanSyncRelay]). It pairs with the Android app, pushes the
 * shared settings subset, the local liked songs / local playlists and the live
 * playback session, and applies the peer's snapshots.
 *
 * The database is resolved lazily from Koin so a test can run the pairing and
 * playback path without Room (`databaseProvider = { null }`).
 */
class DesktopSyncManager(
    identityFile: SyncIdentityFile? = null,
    private val databaseProvider: (() -> MusicDatabase?)? = null,
) {
    private val identityFile = identityFile ?: SyncIdentityStore.defaultStore
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val database: MusicDatabase? by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        (databaseProvider ?: { runCatching { GlobalContext.get().get<MusicDatabase>() }.getOrNull() })
            .invoke()
    }

    private val _identity = MutableStateFlow(this.identityFile.load())
    val identity: StateFlow<SyncIdentity> = _identity.asStateFlow()

    private val _connectionState = MutableStateFlow(SyncConnectionState.DISCONNECTED)
    val connectionState: StateFlow<SyncConnectionState> = _connectionState.asStateFlow()

    private val _pairingCode = MutableStateFlow<String?>(null)
    val pairingCode: StateFlow<String?> = _pairingCode.asStateFlow()

    private val _pairId = MutableStateFlow(Settings.shared.deviceSyncPairId)
    val pairId: StateFlow<String> = _pairId.asStateFlow()

    private val _peerDeviceId = MutableStateFlow(Settings.shared.deviceSyncPeerDeviceId)
    val peerDeviceId: StateFlow<String> = _peerDeviceId.asStateFlow()

    private val _peerDeviceName = MutableStateFlow(Settings.shared.deviceSyncPeerName)
    val peerDeviceName: StateFlow<String> = _peerDeviceName.asStateFlow()

    private val _peerOnline = MutableStateFlow(false)
    val peerOnline: StateFlow<Boolean> = _peerOnline.asStateFlow()

    private val _sharingEnabled = MutableStateFlow(_identity.value.sharingEnabled)
    val sharingEnabled: StateFlow<Boolean> = _sharingEnabled.asStateFlow()

    private val _lanAddress = MutableStateFlow("")
    val lanAddress: StateFlow<String> = _lanAddress.asStateFlow()

    private val _logs = MutableStateFlow<List<SyncLogLine>>(emptyList())
    val logs: StateFlow<List<SyncLogLine>> = _logs.asStateFlow()

    private val _incomingPlayback = MutableSharedFlow<PlaybackSnapshot>(extraBufferCapacity = 8)
    val incomingPlayback: SharedFlow<PlaybackSnapshot> = _incomingPlayback.asSharedFlow()

    private var client: SyncClient? = null
    private val relay = LanSyncRelay()
    private var eventsJob: Job? = null
    private var stateJob: Job? = null
    private var autoResyncJob: Job? = null
    private var started = false

    @Volatile private var suppressPushUntil = 0L
    @Volatile private var lastKnownPlayback: PlaybackSnapshot? = null
    @Volatile private var lastRemoteSettings: Map<String, String>? = null
    @Volatile private var lastRemoteLibrary: LibrarySnapshot? = null
    @Volatile private var lastSentPlaybackKey: String? = null
    @Volatile private var lastSentSettings: Map<String, String>? = null
    @Volatile private var lastRemoteTrackTitle: String? = null
    @Volatile private var lastPlaybackPushAt = 0L
    @Volatile private var lastLibrary: LibrarySnapshot? = null
    @Volatile private var applyingRemote = false
    @Volatile private var lastLikedIds: Set<String> = emptySet()

    private val libraryMutex = Mutex()
    private val likeTombstones = ConcurrentHashMap<String, Long>()

    fun start() {
        synchronized(this) {
            if (started) return
            started = true
        }
        lastLikedIds = SongLikeState.likedSongIds
        observeLibrary()
        autoResyncJob = scope.launch {
            while (isActive) {
                delay(AUTO_RESYNC_INTERVAL_MS)
                autoTick()
            }
        }
        if (_pairId.value.isNotEmpty() && client == null) {
            val mode = Settings.shared.deviceSyncMode
            val relayUrl = Settings.shared.deviceSyncRelayUrl
            scope.launch { beginPairingInternal(mode, relayUrl, requestCode = false) }
        }
    }

    fun shutdown() {
        eventsJob?.cancel()
        stateJob?.cancel()
        autoResyncJob?.cancel()
        runCatching { relay.shutdownNotify() }
        client?.disconnect()
        runBlocking { runCatching { relay.stop() } }
        scope.cancel()
    }

    /** Generates a pairing code in the selected mode ("relay" or "lan"). */
    fun beginPairing(mode: String = "relay", relayUrl: String = "") {
        scope.launch { beginPairingInternal(mode, relayUrl, requestCode = true) }
    }

    fun joinPair(code: String) {
        val trimmed = code.trim()
        if (trimmed.isEmpty()) return
        val c = client
        if (c == null) {
            // Joiner: connect first in the stored mode, then send the code.
            scope.launch {
                beginPairingInternal(Settings.shared.deviceSyncMode, Settings.shared.deviceSyncRelayUrl, requestCode = false)
                delay(400)
                client?.joinPair(trimmed)
                log("Joining with code $trimmed")
            }
        } else {
            c.joinPair(trimmed)
            log("Joining with code $trimmed")
        }
    }

    fun setMode(mode: String) {
        Settings.shared.deviceSyncMode = if (mode == "lan") "lan" else "relay"
        if (Settings.shared.deviceSyncMode == "relay") {
            scope.launch {
                if (_lanAddress.value.isNotEmpty()) {
                    runCatching { relay.stop() }
                    _lanAddress.value = ""
                }
            }
        }
    }

    fun setRelayUrl(relayUrl: String) {
        val normalized = normalizeRelayUrl(relayUrl)
        Settings.shared.deviceSyncRelayUrl = normalized
        _identity.value = identityFile.update { it.copy(serverUrl = normalized) }
        log("Relay URL set to $normalized")
    }

    fun disconnect() {
        scope.launch {
            eventsJob?.cancel()
            stateJob?.cancel()
            client?.disconnect()
            client = null
            runCatching { relay.stop() }
            _lanAddress.value = ""
            _pairingCode.value = null
            _peerOnline.value = false
            _connectionState.value = SyncConnectionState.DISCONNECTED
            log("Disconnected")
        }
    }

    fun unpair() {
        scope.launch {
            client?.unpair()
            delay(300)
            eventsJob?.cancel()
            stateJob?.cancel()
            client?.disconnect()
            client = null
            runCatching { relay.stop() }
            _lanAddress.value = ""
            _pairingCode.value = null
            _pairId.value = ""
            _peerDeviceId.value = ""
            _peerDeviceName.value = ""
            _peerOnline.value = false
            _connectionState.value = SyncConnectionState.DISCONNECTED
            lastRemoteTrackTitle = null
            lastRemoteSettings = null
            lastRemoteLibrary = null
            val prefs = Settings.shared
            prefs.deviceSyncPairId = ""
            prefs.deviceSyncPeerDeviceId = ""
            prefs.deviceSyncPeerName = ""
            prefs.deviceSyncEnabled = false
            _identity.value = identityFile.update { it.copy(pairId = "") }
            log("Unpaired")
        }
    }

    fun setSharingEnabled(enabled: Boolean) {
        _sharingEnabled.value = enabled
        _identity.value = identityFile.update { it.copy(sharingEnabled = enabled) }
        if (enabled) pushSnapshot(force = true)
    }

    /** Called by the runtime every tick with the current player state. */
    fun updatePlayback(snapshot: PlaybackSnapshot) {
        val now = System.currentTimeMillis()
        lastKnownPlayback = snapshot
        if (now < suppressPushUntil) return
        val key = buildString {
            append(snapshot.trackId).append('|')
            append(snapshot.queueIndex).append('|')
            append(snapshot.isPlaying).append('|')
            append(snapshot.isResolving).append('|')
            append(snapshot.repeatMode).append('|')
            append(snapshot.isShuffle).append('|')
            append(snapshot.volume).append('|')
            append(snapshot.queue.joinToString(",") { it.id }.hashCode())
        }
        val changed = key != lastSentPlaybackKey
        if (!changed && !snapshot.userSeek && now - lastPlaybackPushAt < PLAYBACK_DRIFT_MS) return
        lastSentPlaybackKey = key
        lastPlaybackPushAt = now
        pushSnapshot(force = true)
    }

    /** Position of [snapshot] advanced by the time since it was sampled, capped at 1.5 s. */
    fun effectivePosition(snapshot: PlaybackSnapshot): Long {
        val base = snapshot.positionMs.coerceAtLeast(0L)
        if (!snapshot.isPlaying || snapshot.isResolving || snapshot.positionAtMs <= 0L) return base
        val elapsed = (System.currentTimeMillis() - snapshot.positionAtMs).coerceIn(0L, 1_500L)
        return base + elapsed
    }

    private suspend fun beginPairingInternal(mode: String, relayUrl: String, requestCode: Boolean) {
        val normalizedMode = if (mode == "lan") "lan" else "relay"
        Settings.shared.deviceSyncMode = normalizedMode
        val url: String
        if (normalizedMode == "lan") {
            val port = withContext(Dispatchers.IO) { relay.start() }
            val ip = lanIpAddress()
            _lanAddress.value = "ws://$ip:$port"
            url = "ws://127.0.0.1:$port"
            log("LAN relay ready at ws://$ip:$port")
        } else {
            withContext(Dispatchers.IO) { runCatching { relay.stop() } }
            _lanAddress.value = ""
            val candidate =
                relayUrl.ifBlank { Settings.shared.deviceSyncRelayUrl }.ifBlank { _identity.value.serverUrl }
            url = normalizeRelayUrl(candidate)
            Settings.shared.deviceSyncRelayUrl = url
            _identity.value = identityFile.update { it.copy(serverUrl = url) }
            log("Connecting to relay $url")
        }

        eventsJob?.cancel()
        stateJob?.cancel()
        client?.disconnect()
        _pairingCode.value = null
        _peerOnline.value = false
        val id = _identity.value
        val newClient = SyncClient(serverUrl = url, deviceId = id.deviceId, deviceName = id.deviceName)
        client = newClient
        eventsJob = scope.launch { newClient.events.collect { handleEvent(it) } }
        stateJob = scope.launch {
            newClient.connectionState.collect { state ->
                if (client === newClient) _connectionState.value = state
            }
        }
        newClient.connect()
        if (requestCode) {
            newClient.requestPairingCode()
        } else {
            log("Reconnecting to peer")
        }
    }

    private suspend fun autoTick() {
        val c = client ?: return
        if (_connectionState.value != SyncConnectionState.CONNECTED) return
        if (_pairId.value.isEmpty()) return
        if (desktopSettingsMap() != lastSentSettings) pushSnapshot(force = true)
        if (Settings.shared.deviceSyncAutoResync) c.pullSnapshot()
    }

    private fun pushSnapshot(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now < suppressPushUntil) return
        if (!_sharingEnabled.value) return
        val c = client ?: return
        if (_connectionState.value != SyncConnectionState.CONNECTED) return
        val settingsMap = desktopSettingsMap()
        lastSentSettings = settingsMap
        val id = _identity.value
        c.pushSnapshot(
            SyncSnapshot(
                deviceId = id.deviceId,
                deviceName = id.deviceName,
                updatedAt = now,
                settings = settingsMap,
                playback = lastKnownPlayback,
                library = lastLibrary,
            ),
        )
    }

    private suspend fun handleEvent(event: SyncEvent) {
        when (event) {
            is SyncEvent.PairCode -> {
                _pairingCode.value = event.code
                log("Pair code ${event.code} ready — scan the QR code with the Android app")
            }
            is SyncEvent.Paired -> {
                _pairingCode.value = null
                _pairId.value = event.pairId
                _peerDeviceId.value = event.peerDeviceId
                _peerDeviceName.value = event.peerDeviceName
                _peerOnline.value = event.peerOnline
                val pairId = event.pairId
                _identity.value = identityFile.update { it.copy(pairId = pairId) }
                val prefs = Settings.shared
                prefs.deviceSyncPairId = pairId
                prefs.deviceSyncPeerDeviceId = event.peerDeviceId
                prefs.deviceSyncPeerName = event.peerDeviceName
                prefs.deviceSyncEnabled = true
                suppressPushUntil = 0L
                log("Paired with ${event.peerDeviceName.ifBlank { "device" }}")
                pushSnapshot(force = true)
                client?.pullSnapshot()
            }
            is SyncEvent.SnapshotReceived -> handleSnapshot(event)
            is SyncEvent.Presence -> {
                if (event.deviceId == _peerDeviceId.value) {
                    _peerOnline.value = event.online
                    if (event.deviceName.isNotBlank()) _peerDeviceName.value = event.deviceName
                    log(
                        if (event.online) "${event.deviceName.ifBlank { "Peer" }} is online"
                        else "${event.deviceName.ifBlank { "Peer" }} is offline",
                    )
                }
            }
            is SyncEvent.Error -> log("Pairing error: ${event.message}")
            SyncEvent.Connected -> {
                log("Connected")
                if (_pairId.value.isNotEmpty()) client?.pullSnapshot()
            }
            SyncEvent.Disconnected -> {
                _peerOnline.value = false
                log("Disconnected")
            }
            else -> Unit
        }
    }

    private suspend fun handleSnapshot(event: SyncEvent.SnapshotReceived) {
        val me = _identity.value
        val snapshot = event.snapshot
        if (event.fromDeviceId == me.deviceId || snapshot.deviceId == me.deviceId) return
        suppressPushUntil = System.currentTimeMillis() + ECHO_SUPPRESS_MS
        if (snapshot.deviceName.isNotBlank() && snapshot.deviceName != _peerDeviceName.value) {
            _peerDeviceName.value = snapshot.deviceName
            _peerOnline.value = true
        }
        if (!snapshot.settings.isNullOrEmpty() && snapshot.settings != lastRemoteSettings) {
            applyRemoteSettings(snapshot.settings)
        }
        snapshot.library?.let { library ->
            if (library != lastRemoteLibrary) {
                lastRemoteLibrary = library
                applyRemoteLibrary(library)
            }
        }
        snapshot.playback?.let { playback ->
            if (playback.trackTitle != lastRemoteTrackTitle) {
                lastRemoteTrackTitle = playback.trackTitle
                log("Received playback: ${playback.trackTitle ?: "no track"}")
            }
            _incomingPlayback.tryEmit(playback)
        }
    }

    private fun desktopSettingsMap(): Map<String, String> {
        val prefs = Settings.shared
        return mapOf(
            "darkMode" to if (prefs.getCurrentThemeIsDark()) "ON" else "OFF",
            "dynamicTheme" to prefs.dynamicTheme.toString(),
            "syncVolumeOverlay" to prefs.deviceSyncVolumeOverlay.toString(),
            "crossfadeEnabled" to prefs.crossfadeEnabled.toString(),
            "crossfadeDuration" to prefs.crossfadeDuration.toInt().toString(),
            "audioQuality" to prefs.audioQuality.uppercase(Locale.ROOT),
        )
    }

    private fun applyRemoteSettings(remote: Map<String, String>) {
        lastRemoteSettings = remote
        applyingRemote = true
        try {
            val prefs = Settings.shared
            remote["darkMode"]?.let { mode ->
                when (mode) {
                    "ON" -> if (prefs.themeMode != ThemeMode.DARK) prefs.themeMode = ThemeMode.DARK
                    "OFF" -> if (prefs.themeMode != ThemeMode.LIGHT) prefs.themeMode = ThemeMode.LIGHT
                }
            }
            remote["dynamicTheme"]?.toBooleanStrictOrNull()?.let {
                if (prefs.dynamicTheme != it) prefs.dynamicTheme = it
            }
            remote["syncVolumeOverlay"]?.toBooleanStrictOrNull()?.let {
                if (prefs.deviceSyncVolumeOverlay != it) prefs.deviceSyncVolumeOverlay = it
            }
            remote["crossfadeEnabled"]?.toBooleanStrictOrNull()?.let {
                if (prefs.crossfadeEnabled != it) prefs.crossfadeEnabled = it
            }
            remote["crossfadeDuration"]?.toIntOrNull()?.let { seconds ->
                val value = seconds.coerceIn(0, 12).toFloat()
                if (prefs.crossfadeDuration != value) prefs.crossfadeDuration = value
            }
            remote["audioQuality"]?.uppercase(Locale.ROOT)?.takeIf { name ->
                AudioQuality.entries.any { it.name == name }
            }?.let { if (prefs.audioQuality != it) prefs.audioQuality = it }
        } finally {
            applyingRemote = false
        }
    }

    private fun observeLibrary() {
        val db = database ?: return
        scope.launch {
            combine(
                SongLikeState.likedSongsFlow,
                db.dao().editablePlaylistsByCreateDateAsc(),
            ) { liked, playlists -> liked to playlists }
                .collect { (liked, playlists) ->
                    if (applyingRemote) return@collect
                    val snapshot = libraryMutex.withLock { buildLibrarySnapshot(db, liked, playlists) }
                    lastLibrary = snapshot
                    pushSnapshot()
                }
        }
    }

    private suspend fun buildLibrarySnapshot(
        db: MusicDatabase,
        liked: List<SongItem>,
        playlists: List<Playlist>,
    ): LibrarySnapshot {
        val dao = db.dao()
        val currentIds = liked.mapTo(LinkedHashSet()) { it.id }
        for (id in lastLikedIds - currentIds) likeTombstones.putIfAbsent(id, System.currentTimeMillis())
        for (id in currentIds - lastLikedIds) likeTombstones.remove(id)
        lastLikedIds = currentIds

        val localPlaylists = playlists.map { it.playlist }.filter { entity ->
            (entity.isLocal || entity.browseId == null) && entity.id !in BUILT_IN_PLAYLIST_IDS
        }
        val syncedPlaylists = localPlaylists.map { entity ->
            val songs = dao.playlistSongs(entity.id).first().map { it.song.toSyncedSong() }
            SyncedPlaylist(
                id = entity.id,
                name = entity.name,
                songs = songs,
                updatedAt = entity.lastUpdateTime?.toInstant(TimeZone.UTC)?.toEpochMilliseconds() ?: 0L,
            )
        }
        val likedEntries = liked.map {
            SyncedSong(
                id = it.id,
                title = it.title,
                artist = it.artists.joinToString(", ") { artist -> artist.name },
                thumbnail = it.thumbnail,
            )
        } + likeTombstones.map { (id, at) -> SyncedSong(id = id, updatedAt = at, deleted = true) }
        return LibrarySnapshot(
            songIds = liked.map { it.id },
            likedSongs = likedEntries,
            playlistIds = localPlaylists.map { it.id },
            playlists = syncedPlaylists,
        )
    }

    private suspend fun applyRemoteLibrary(library: LibrarySnapshot) {
        val db = database ?: return
        libraryMutex.withLock {
            applyingRemote = true
            try {
                library.playlists.forEach { applyRemotePlaylist(db, it) }
                applyRemoteLikedSongs(library)
                lastLibrary = buildLibrarySnapshot(
                    db,
                    SongLikeState.likedSongsFlow.value,
                    db.dao().editablePlaylistsByCreateDateAsc().first(),
                )
            } finally {
                applyingRemote = false
            }
        }
    }

    private suspend fun applyRemotePlaylist(db: MusicDatabase, remote: SyncedPlaylist) {
        if (remote.id in BUILT_IN_PLAYLIST_IDS) return
        if (remote.id.startsWith("yt-")) return
        val dao = db.dao()
        val existing = if (remote.id.isBlank()) null else dao.findPlaylistEntity(remote.id)
        val existingUpdatedAt =
            existing?.lastUpdateTime?.toInstant(TimeZone.UTC)?.toEpochMilliseconds() ?: 0L
        if (remote.deleted) {
            if (existing != null && remote.updatedAt > existingUpdatedAt) dao.deletePlaylistById(existing.id)
            return
        }
        if (existing != null && remote.updatedAt <= existingUpdatedAt) return
        if (remote.id.isBlank() && remote.name.isBlank()) return
        val targetId = existing?.id ?: remote.id.ifBlank { PlaylistEntity.generatePlaylistId() }
        val now = Clock.System.now().toLocalDateTime(TimeZone.UTC)
        val updatedAt = if (remote.updatedAt > 0L) {
            Instant.fromEpochMilliseconds(remote.updatedAt).toLocalDateTime(TimeZone.UTC)
        } else {
            now
        }
        val base = existing ?: PlaylistEntity(id = targetId, name = remote.name, isLocal = true)
        dao.upsert(
            base.copy(
                name = remote.name.trim().ifBlank { existing?.name ?: "Playlist" },
                isLocal = true,
                browseId = null,
                isEditable = true,
                lastUpdateTime = updatedAt,
                createdAt = existing?.createdAt ?: now,
                bookmarkedAt = existing?.bookmarkedAt ?: now,
            ),
        )
        dao.clearPlaylist(targetId)
        val seen = HashSet<String>()
        var position = 0
        for (remoteSong in remote.songs) {
            val songId = remoteSong.id
            if (songId.isBlank() || !seen.add(songId)) continue
            if (dao.songEntitiesByIds(listOf(songId)).isEmpty()) {
                dao.insert(
                    SongEntity(
                        id = songId,
                        title = remoteSong.title.ifBlank { "Unknown title" },
                        customArtist = remoteSong.artist.ifBlank { null },
                        thumbnailUrl = remoteSong.thumbnail,
                    ),
                )
            }
            dao.insert(PlaylistSongMap(playlistId = targetId, songId = songId, position = position++))
        }
    }

    private fun applyRemoteLikedSongs(library: LibrarySnapshot) {
        val entries = LinkedHashMap<String, SyncedSong>()
        library.likedSongs.forEach { if (it.id.isNotBlank()) entries[it.id] = it }
        library.songIds.forEach { id -> entries.putIfAbsent(id, SyncedSong(id = id)) }
        if (entries.isEmpty()) return
        for ((id, entry) in entries) {
            val liked = SongLikeState.isLiked(id)
            val tombstoneAt = likeTombstones[id] ?: 0L
            if (entry.deleted) {
                if (entry.updatedAt <= 0L || entry.updatedAt <= tombstoneAt) continue
                likeTombstones[id] = entry.updatedAt
                if (liked) SongLikeState.removeLike(id)
                lastLikedIds = lastLikedIds - id
                continue
            }
            if (liked) continue
            if (entry.updatedAt <= 0L && tombstoneAt > 0L) continue
            if (entry.updatedAt > 0L && entry.updatedAt <= tombstoneAt) continue
            likeTombstones.remove(id)
            SongLikeState.appendLikes(
                listOf(
                    SongItem(
                        id = id,
                        title = entry.title.ifBlank { "Unknown title" },
                        thumbnail = entry.thumbnail,
                        album = null,
                        artists = entry.artist.takeIf { it.isNotBlank() }
                            ?.let { listOf(ArtistTiny(id = null, name = it)) }.orEmpty(),
                    ),
                ),
                Settings.shared.likedSongsOrderAccount,
            )
            lastLikedIds = lastLikedIds + id
        }
    }

    private fun Song.toSyncedSong(): SyncedSong = SyncedSong(
        id = id,
        title = song.title,
        artist = orderedArtists.joinToString(", ") { it.name }.ifBlank { song.customArtist.orEmpty() },
        thumbnail = thumbnailUrl,
    )

    private fun log(text: String) {
        val line = SyncLogLine(System.currentTimeMillis(), text)
        _logs.update { (it + line).takeLast(MAX_LOG_LINES) }
    }

    private fun normalizeRelayUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return SyncServer.DEFAULT_URL
        return when {
            trimmed.startsWith("ws://", true) || trimmed.startsWith("wss://", true) -> trimmed
            trimmed.startsWith("http://", true) -> "ws://" + trimmed.removePrefix("http://")
            trimmed.startsWith("https://", true) -> "wss://" + trimmed.removePrefix("https://")
            else -> "wss://$trimmed"
        }
    }

    companion object {
        private const val ECHO_SUPPRESS_MS = 3_000L
        private const val MAX_LOG_LINES = 400
        private const val AUTO_RESYNC_INTERVAL_MS = 5_000L
        private const val PLAYBACK_DRIFT_MS = 2_500L
        private val BUILT_IN_PLAYLIST_IDS = setOf(
            PlaylistEntity.LIKED_PLAYLIST_ID,
            PlaylistEntity.DOWNLOADED_PLAYLIST_ID,
            PlaylistEntity.WEEKLY_MOST_PLAYLIST_ID,
            PlaylistEntity.MONTHLY_MOST_PLAYLIST_ID,
        )
    }
}
