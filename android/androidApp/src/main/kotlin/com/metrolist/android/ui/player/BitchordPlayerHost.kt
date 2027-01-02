package com.metrolist.android.ui.player

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.metrolist.android.playback.PlayerConnection
import com.metrolist.android.ui.components.AnimatedCoverVideo
import com.metrolist.shared.api.artwork.CanvasContentSource
import com.metrolist.shared.playback.LocalPlayerSession
import com.metrolist.shared.ui.components.PlayerMenuAction
import com.metrolist.shared.ui.components.PopupVisibility
import com.metrolist.shared.ui.player.LocalPlayerPlatform
import com.metrolist.shared.settings.Settings as AppSettings
import com.metrolist.shared.viewmodels.PlayerViewModel
import com.music.bitchord.data.canvas.CanvasArtwork
import com.music.bitchord.data.canvas.CanvasSource
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.lyrics.LyricsSource
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.AudioQuality
import com.music.bitchord.data.settings.LastPlayerScreen
import com.music.bitchord.data.settings.LibrarySort
import com.music.bitchord.data.settings.MixBlend
import com.music.bitchord.data.settings.MixTransitionView
import com.music.bitchord.data.settings.PlayerTheme
import com.music.bitchord.data.settings.QualityBadgeStyle
import com.music.bitchord.data.settings.SmartAnalysis
import com.music.bitchord.data.settings.TransitionWindow
import com.music.bitchord.playback.PlaybackPosition
import com.music.bitchord.ui.AppUi
import com.music.bitchord.ui.AppUiHost
import com.music.bitchord.ui.player.AudioOutputDevice
import com.music.bitchord.ui.player.AudioOutputKind
import com.music.bitchord.ui.player.AutoMixArtworkPreferences
import com.music.bitchord.ui.player.BluetoothForm
import com.music.bitchord.ui.player.CanvasVideoSpec
import com.music.bitchord.ui.player.LyricsRomanizationResult
import com.music.bitchord.ui.player.LyricsTranslationResult
import com.music.bitchord.ui.player.NowPlayingScreen
import com.music.bitchord.ui.player.OutputFormatUi
import com.music.bitchord.ui.player.PartyUi
import com.music.bitchord.ui.player.PlayerHost
import com.music.bitchord.ui.player.PlayerPlatform
import com.music.bitchord.ui.player.PlayerSettingsSource
import com.music.bitchord.ui.player.SystemVolume
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.mp.KoinPlatform
import kotlin.math.roundToInt

/**
 * BitChord's player, drawn by this app.
 *
 * The imported module (see `android/bitchordPlayer`) is the reference's own
 * player code; what it needs from the app it is drawn in is a [PlayerHost], and
 * this is the adapter: the track, its artwork, its lyrics, the real queue, the
 * canvas and the routes the phone reports. Surfaces this app does not have —
 * cast, the watch, the music video, the party — keep the interface's own
 * defaults, so they stay away instead of being drawn inert.
 */
object BitchordPlayerBridge {
    private var installed = false

    /** The application context, for the audio routes the picker lists. */
    var appContext: Context? = null
        private set

    fun install(context: Context) {
        appContext = context.applicationContext
        install()
    }

    fun install() {
        if (installed) return
        PlayerPlatform.install(BitchordHost)
        AppUi.install(BitchordAppUi)
        installed = true
    }
}

/**
 * The clip this app has already resolved for the track on screen.
 *
 * BitChord's player asks its host for a canvas instead of searching the
 * providers itself, and this app already has one: `PlayerViewModel` fetches
 * Spotify Canvas, Apple's motion artwork and the music video's own loop for the
 * track it is playing. [BitchordNowPlaying] writes the current answer here
 * before the player composes, and [BitchordHost] hands it back per song.
 */
private object BitchordCanvas {
    /**
     * The clip this app has resolved for the track on screen, as it lands.
     *
     * A flow rather than one value: the providers answer a moment after the
     * track does, and the player asks once, when it opens. [BitchordHost.canvasFor]
     * waits on this, so a clip that arrives two seconds later still reaches the
     * banner instead of being missed for the whole track.
     */
    val clips = MutableStateFlow<PlayerViewModel.CanvasClip?>(null)
}

/** How long the player waits for a clip its providers have not answered yet. */
private const val CANVAS_RESOLVE_WAIT_MS = 5_000L

/**
 * The clip's own bottom edge, dissolved into the backdrop under it.
 *
 * The player asks for this with [CanvasVideoSpec.bottomFade] — the share of the
 * clip's height given to the dissolve — and the still cover already gets the
 * same treatment inside the player. A clip drawn without it ended on a straight
 * line across the screen, which is the one place the player did not look like
 * the reference it follows.
 *
 * The mask is a `DstIn` over the clip alone, so the layer needs a buffer of its
 * own; blended into the player's canvas it would erase the backdrop as well.
 */
private fun Modifier.canvasBottomDissolve(
    fraction: Float,
    endPx: Float?,
): Modifier =
    if (fraction <= 0f) {
        this
    } else {
        graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val end = (endPx ?: size.height).coerceIn(0f, size.height)
                val fade = (fraction * end).coerceAtLeast(0f)
                if (fade > 0f) {
                    drawRect(
                        brush =
                            Brush.verticalGradient(
                                0f to Color.Black,
                                1f to Color.Transparent,
                                startY = end - fade,
                                endY = end,
                            ),
                        blendMode = BlendMode.DstIn,
                    )
                }
            }
    }

/** How long the clip takes to arrive over the still, and the curve it arrives on. */
private const val CANVAS_DISSOLVE_MS = 800
private val CanvasDissolveEasing = CubicBezierEasing(0.37f, 0f, 0.22f, 1f)

/**
 * The phone's media outputs, kept current.
 *
 * Android announces a route change by adding or removing a device, so the list
 * is rebuilt whenever that happens. Read once and kept, a headset connected
 * after the player was opened left the output glyph showing the phone for the
 * rest of the session.
 */
private object BitchordAudioOutputs {
    private val _devices = MutableStateFlow<List<AudioOutputDevice>>(emptyList())
    val devices: StateFlow<List<AudioOutputDevice>> = _devices.asStateFlow()

    private var installed = false

    /** The output the listener picked in the drawer, null for the system default. */
    private var selectedId: Int? = null

    fun select(context: Context, id: Int?) {
        selectedId = id
        val listed = BitchordHost.readAudioOutputs(context)
        _devices.value = if (id != null) listed.map { it.copy(isActive = it.id == id) } else listed
        val connection = runCatching { KoinPlatform.getKoinOrNull()?.getOrNull<PlayerConnection>() }.getOrNull()
        connection?.selectAudioDevice(id)
    }

    fun install(context: Context) {
        if (installed) return
        val manager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        installed = true
        manager.registerAudioDeviceCallback(
            object : AudioDeviceCallback() {
                override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = refresh(context)

                override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = refresh(context)
            },
            Handler(Looper.getMainLooper()),
        )
        refresh(context)
    }

    fun refresh(context: Context) {
        val listed = BitchordHost.readAudioOutputs(context)
        val selected = selectedId
        if (selected != null && listed.none { it.id == selected }) {
            selectedId = null
            _devices.value = listed
        } else {
            _devices.value = if (selected != null) listed.map { it.copy(isActive = it.id == selected) } else listed
        }
    }
}

private object BitchordHost : PlayerHost {
    override val settings: PlayerSettingsSource = BitchordSettings

    override fun cachedCanvas(song: Song): CanvasArtwork? =
        BitchordCanvas.clips.value?.takeIf { it.songId == song.videoId }?.toCanvasArtwork(song)

    override suspend fun canvasFor(song: Song): CanvasArtwork? {
        val clip =
            BitchordCanvas.clips.value?.takeIf { it.songId == song.videoId }
                ?: withTimeoutOrNull(CANVAS_RESOLVE_WAIT_MS) {
                    BitchordCanvas.clips.filterNotNull().first { it.songId == song.videoId }
                }
        return clip?.toCanvasArtwork(song)
    }

    /**
     * The app's own decoder: the same ExoPlayer surface the Metrolist player
     * draws its canvas with, so a clip that plays there plays here.
     */
    @Composable
    override fun CanvasVideo(spec: CanvasVideoSpec, modifier: Modifier) {
        // A YouTube canvas arrives as a stream — `sabr-video://` — and its decoder
        // needs the resource it was resolved from, not only the URL. The clip
        // handed over for this song carries all of it.
        val clip = BitchordCanvas.clips.value?.takeIf { it.url == spec.canvas.url }
        // The canvas stays on screen for the whole track, as the Apple player
        // shows it: it dissolves in once over the still cover and never gives
        // the sleeve back. It stands down with the sound, and the backdrop keeps
        // reading the cover, so nothing under the sleeve moves while it plays.
        // The clip is mounted for as long as the track has one. A paused decoder
        // keeps where it was: the clip carries on from the frame it stopped on
        // instead of restarting.
        var clipReady by remember(spec.canvas.url) { mutableStateOf(false) }
        // Set by the picture itself, once it is on the screen: the ramp below is
        // timed from there, not from the decoder's readiness, or most of its
        // 800 ms would run before anything can be seen.
        var clipPainted by remember(spec.canvas.url) { mutableStateOf(false) }
        // The dissolve is carried by the clip's own view.
        //
        // A TextureView composites in a hardware layer of its own: a Compose
        // alpha around it, and the still's alpha over it, both end up invisible
        // on this phone. What does move it is its own `View.alpha`, so that is
        // what ramps — over the same 800 ms, while the still stays whole behind
        // it and is let go only once the clip covers it. One curve, not two.
        var reveal by remember(spec.canvas.url) { mutableFloatStateOf(0f) }
        // A paused player reports no new first frame, so the sleeve would never
        // learn the clip is there. It is: the texture still holds the frame the
        // clip stopped on, and the dissolve runs over it. "Rendered" is claimed
        // once the decoder is ready, which is the frame the sleeve may go —
        // before it, the still is the picture.
        LaunchedEffect(clipReady) {
            if (!clipReady) {
                reveal = 0f
                clipPainted = false
                spec.onRenderedChanged(false)
            } else {
                // The sleeve may go at once: the clip is the picture now.
                spec.onRenderedChanged(true)
            }
        }
        // The one visible curve: the clip's own alpha, timed from the frame the
        // picture actually draws. The still stays whole behind it until then.
        LaunchedEffect(clipReady, clipPainted) {
            if (!clipReady || !clipPainted) {
                reveal = 0f
                return@LaunchedEffect
            }
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(CANVAS_DISSOLVE_MS, easing = CanvasDissolveEasing),
            ) { value, _ -> reveal = value }
        }
        AnimatedCoverVideo(
            url = spec.canvas.url,
            modifier = modifier.canvasBottomDissolve(spec.bottomFade, spec.bottomFadeEndPx),
            headers = clip?.resource?.headers.orEmpty(),
            playbackResource = clip?.resource,
            cacheKey = clip?.cacheKey,
            clips = clip?.clips.orEmpty(),
            playing = spec.isPlaying,
            pictureAlpha = reveal,
            onFirstFrame = { clipPainted = true },
            onReadyChanged = { ready -> clipReady = ready },
            onError = {
                clipReady = false
                spec.onRenderedChanged(false)
            },
        )
        // A clip this app resolves is square or 3:4, and the player only needs to
        // know it has one: a square slot keeps the sleeve's own shape.
        LaunchedEffect(spec.canvas.url) { spec.onAspectRatioChanged(1f) }
    }

    @Composable
    override fun rememberRemoteArtworkUrl(song: Song?): String? = song?.thumbnailUrl

    override val volume: SystemVolume = DeviceSystemVolume()

    /**
     * The routes the phone reports for media, kept current.
     *
     * Read once and kept, a headset connected after the player was opened left
     * the output glyph showing the phone for the rest of the session. Android
     * announces a route change by adding or removing a device, so the list is
     * rebuilt whenever that happens — see [BitchordAudioOutputs].
     */
    @Composable
    override fun rememberAudioOutputs(): List<AudioOutputDevice> {
        val context = LocalContext.current
        LaunchedEffect(context) { BitchordAudioOutputs.install(context) }
        val devices by BitchordAudioOutputs.devices.collectAsState()
        return devices
    }

    /**
     * The routes the phone reports for media: the speaker, the jack, a USB DAC
     * and every paired headset or car the system is willing to speak through.
     * The active one is not knowable from here — Android does not expose the
     * current media route to an app that is not the one that opened it — so the
     * two flags every player of this kind uses stand in: a connected A2DP sink
     * or a plugged jack is the route, and the speaker is the route when neither
     * is.
     */
    fun readAudioOutputs(context: Context): List<AudioOutputDevice> = run {
            val manager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return@run emptyList()
            @Suppress("DEPRECATION")
            val bluetoothOn = manager.isBluetoothA2dpOn
            @Suppress("DEPRECATION")
            val wiredOn = manager.isWiredHeadsetOn
            manager
                .getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                .filter { it.isSink }
                .filter { device ->
                    device.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER ||
                        device.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                        device.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        device.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                        device.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                        device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                        device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                }.map { device ->
                    AudioOutputDevice(
                        id = device.id,
                        // The built-in speaker and the jack report the phone's
                        // own model as their product name, which is not the
                        // output's name. Left blank, the player calls them
                        // "This Phone" and "Wired headphones"; a Bluetooth or
                        // USB device keeps the name it carries.
                        name =
                            when (device.type) {
                                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                                AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                                AudioDeviceInfo.TYPE_USB_HEADSET,
                                AudioDeviceInfo.TYPE_USB_DEVICE,
                                -> device.productName?.toString()?.takeIf { it.isNotBlank() }.orEmpty()
                                else -> ""
                            },
                        kind =
                            when (device.type) {
                                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> AudioOutputKind.PHONE
                                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                                -> AudioOutputKind.WIRED
                                AudioDeviceInfo.TYPE_USB_HEADSET,
                                AudioDeviceInfo.TYPE_USB_DEVICE,
                                -> AudioOutputKind.USB
                                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                                AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                                -> AudioOutputKind.BLUETOOTH
                                else -> AudioOutputKind.OTHER
                            },
                        // Android does not hand an app the current media route,
                        // but the two flags every player of this kind uses do:
                        // a connected A2DP sink or a plugged jack is the route,
                        // and the speaker is the route when neither is.
                        isActive =
                            when (device.type) {
                                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                                AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                                -> bluetoothOn
                                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                                -> wiredOn
                                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> !bluetoothOn && !wiredOn
                                else -> false
                            },
                        form =
                            if (device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                                device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                            ) {
                                if (isBuds(device.productName?.toString())) BluetoothForm.BUDS else BluetoothForm.HEADPHONES
                            } else {
                                BluetoothForm.UNKNOWN
                            },
                    )
                }
        }.let(::distinctAudioOutputs)

    @Composable
    override fun rememberOutputPicker(onOpen: () -> Unit): () -> Unit = onOpen

    /**
     * The route is the system's: an app can only express a preference through
     * the player that owns the audio, and this host does not hold it. The picker
     * therefore names the routes and leaves the choice where Android keeps it.
     */
    override fun selectAudioOutput(id: Int?) {
        val context = BitchordPlayerBridge.appContext ?: return
        BitchordAudioOutputs.select(context, id)
    }

    override val outputFormat: StateFlow<OutputFormatUi> = MutableStateFlow(OutputFormatUi())

    override val party: StateFlow<PartyUi> = MutableStateFlow(PartyUi())

    override suspend fun translateLyrics(
        trackId: String,
        lines: List<LyricLine>,
        targetLanguageTag: String,
    ): LyricsTranslationResult = LyricsTranslationResult.Unavailable

    override suspend fun romanizeLyrics(
        trackId: String,
        lines: List<LyricLine>,
        targetLanguageTag: String,
    ): LyricsRomanizationResult = LyricsRomanizationResult.Unavailable

    override fun showMessage(message: String) = Unit

    @Composable
    override fun AudioPipelineDialog(hazeState: HazeState, isPlaying: Boolean, onDismiss: () -> Unit) = Unit
}

/**
 * The settings the player reads, at their defaults where this app has no
 * counterpart yet: the screen draws itself the way a fresh install would, and a
 * setting is wired to `Settings.shared` as it is used.
 */
/**
 * Collects the settings the player reads as flows, for as long as the app lives.
 *
 * `Default`, not `Main`: this file's top-level values load in JVM unit tests
 * that have no Android main looper, and a scope built on `Dispatchers.Main`
 * failed the whole class as soon as one of them was touched.
 */
private val playerSettingsScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

private object BitchordSettings : PlayerSettingsSource {
    /**
     * The app's own canvas setting, followed rather than copied.
     *
     * `isCanvasEnabled` is snapshot state, so `snapshotFlow` reports a change
     * the frame the appearance page — or the output sheet's quick switch —
     * writes it, and the clip stops or returns without the player reopening.
     * The clip is also only handed over while the setting is on.
     */
    override val animatedCanvas: StateFlow<Boolean> =
        snapshotFlow { AppSettings.shared.isCanvasEnabled }
            .stateIn(
                playerSettingsScope,
                SharingStarted.Eagerly,
                AppSettings.shared.isCanvasEnabled,
            )
    override val audioQualityCellular: StateFlow<AudioQuality> = MutableStateFlow(AudioQuality.entries.first())
    override val audioQualityWifi: StateFlow<AudioQuality> = MutableStateFlow(AudioQuality.entries.first())
    override val canvasOverCellular: StateFlow<Boolean> =
        snapshotFlow { !AppSettings.shared.canvasLoadOnlyWifi }
            .stateIn(
                playerSettingsScope,
                SharingStarted.Eagerly,
                !AppSettings.shared.canvasLoadOnlyWifi,
            )
    // The reference player's front screen is the full-bleed banner: the cover
    // runs edge to edge under the status bar, with the credits over its lower
    // edge, as in Apple Music.
    override val fullBleedArtwork: StateFlow<Boolean> = MutableStateFlow(true)
    override val cropAlbumArt: StateFlow<Boolean> =
        snapshotFlow { AppSettings.shared.cropAlbumArt }
            .stateIn(
                playerSettingsScope,
                SharingStarted.Eagerly,
                AppSettings.shared.cropAlbumArt,
            )
    override val showTotalDuration: StateFlow<Boolean> = MutableStateFlow(false)
    // The reference has no "Playing from …" line above the sleeve.
    override val hideSongStatus: StateFlow<Boolean> = MutableStateFlow(true)
    override val hideLyricsPreview: StateFlow<Boolean> = MutableStateFlow(false)
    override val showQueueHistory: StateFlow<Boolean> = MutableStateFlow(false)
    override val hideVolumeBar: StateFlow<Boolean> = MutableStateFlow(false)
    override val hideStatusBar: StateFlow<Boolean> = MutableStateFlow(false)
    override val lastPlayerScreen: StateFlow<LastPlayerScreen> = MutableStateFlow(LastPlayerScreen.MAIN)
    override val playerTheme: StateFlow<PlayerTheme> = MutableStateFlow(PlayerTheme.DEFAULT)
    override val lyricsBlur: StateFlow<Boolean> = MutableStateFlow(false)
    override val lyricsOffsetMs: StateFlow<Int> = MutableStateFlow(0)
    override val lyricsSourceOrder: StateFlow<List<LyricsSource>> = MutableStateFlow(emptyList())
    override val meteredConnection: StateFlow<Boolean?> = MutableStateFlow(null)
    override val streamCeilingOverride: StateFlow<AudioQuality?> = MutableStateFlow(null)
    override val preferUsbDac: StateFlow<Boolean> = MutableStateFlow(false)
    override val disableSpotifyCanvas: StateFlow<Boolean> = MutableStateFlow(false)
    override val prioritizeSpotifyCanvas: StateFlow<Boolean> = MutableStateFlow(false)
    override val reduceAnimation: StateFlow<Boolean> = MutableStateFlow(false)
    override val reduceDynamicBlur: StateFlow<Boolean> = MutableStateFlow(false)
    override val disableBlendEffects: StateFlow<Boolean> = MutableStateFlow(false)
    override val showNerdStats: StateFlow<Boolean> = MutableStateFlow(false)
    override val showQualityBadge: StateFlow<Boolean> =
        snapshotFlow { AppSettings.shared.showQualityBadge }
            .stateIn(
                playerSettingsScope,
                SharingStarted.Eagerly,
                AppSettings.shared.showQualityBadge,
            )
    override val qualityBadgeStyle: StateFlow<QualityBadgeStyle> =
        snapshotFlow { AppSettings.shared.qualityBadgeStyle.name }
            .map { name -> QualityBadgeStyle.entries.firstOrNull { it.name == name } ?: QualityBadgeStyle.TIER }
            .stateIn(
                playerSettingsScope,
                SharingStarted.Eagerly,
                QualityBadgeStyle.entries.firstOrNull { it.name == AppSettings.shared.qualityBadgeStyle.name }
                    ?: QualityBadgeStyle.TIER,
            )
    override val autoQuality: StateFlow<Boolean> =
        snapshotFlow { AppSettings.shared.audioQuality.equals("AUTO", ignoreCase = true) }
            .stateIn(
                playerSettingsScope,
                SharingStarted.Eagerly,
                AppSettings.shared.audioQuality.equals("AUTO", ignoreCase = true),
            )
    override val showBestPart: StateFlow<Boolean> = MutableStateFlow(false)
    override val showListenTogetherButton: StateFlow<Boolean> = MutableStateFlow(false)
    override val smartAnalysis: StateFlow<SmartAnalysis> = MutableStateFlow(SmartAnalysis())
    override val automixDetail: StateFlow<String?> = MutableStateFlow(null)
    override val smartFadeEnabled: StateFlow<Boolean> = MutableStateFlow(false)
    override val autoMixArtwork: StateFlow<AutoMixArtworkPreferences> = MutableStateFlow(AutoMixArtworkPreferences())
    override val smartMixInProgress: StateFlow<Boolean> = MutableStateFlow(false)
    override val smartMixBlend: StateFlow<MixBlend?> = MutableStateFlow(null)
    override val smartMixView: StateFlow<MixTransitionView?> = MutableStateFlow(null)
    override val smartMixProgress: StateFlow<Float> = MutableStateFlow(0f)
    override val smartMixPreview: StateFlow<MixTransitionView?> = MutableStateFlow(null)
    override val smartTransitionWindow: StateFlow<TransitionWindow?> = MutableStateFlow(null)
    override val spotifyCanvasAutoHide: StateFlow<Boolean> = MutableStateFlow(false)
    override val syncedLyrics: StateFlow<Boolean> = MutableStateFlow(true)
    override val translationLanguage: StateFlow<String> = MutableStateFlow("")
    override val versionAlignmentInProgress: StateFlow<Boolean> = MutableStateFlow(false)

    override fun setLastPlayerScreen(value: LastPlayerScreen) = Unit

    override fun setLyricsOffsetMs(value: Int) = Unit

    override fun setMixViewOpen(open: Boolean) = Unit
}

/** What BitChord's shared pages ask the app around them. */
private object BitchordAppUi : AppUiHost {
    override val swipeToPlayNext: StateFlow<Boolean> = MutableStateFlow(false)
    override val pinnedPlaylists: StateFlow<List<String>> = MutableStateFlow(emptyList())
    override val librarySort: StateFlow<LibrarySort> = MutableStateFlow(LibrarySort.entries.first())

    @Composable
    override fun downloadedIds(): Set<String> = emptySet()
}

/** This app's resolved clip, in the shape BitChord's player draws it. */
private fun PlayerViewModel.CanvasClip.toCanvasArtwork(song: Song): CanvasArtwork =
    CanvasArtwork(
        url = url,
        title = song.title,
        artist = song.artist,
        album = song.albumName,
        source =
            when (source) {
                CanvasContentSource.SPOTIFY_CANVAS -> CanvasSource.SPOTIFY
                CanvasContentSource.APPLE_MUSIC -> CanvasSource.APPLE
                else -> CanvasSource.OTHER
            },
    )

/** BitChord's `Song` for one of this app's tracks. */
internal fun PlayerViewModel.SongUiModel.toBitchordSong(): Song =
    Song(
        videoId = id,
        title = title,
        artist = artists.joinToString(", ") { it.name },
        thumbnailUrl = thumbnail,
        durationText = duration?.let(::durationText),
        artistId = artists.firstOrNull()?.id,
        albumId = null,
        albumName = album,
    )

/** BitChord's `Song` for a queue row. */
private fun PlayerViewModel.QueueItemUiModel.toBitchordSong(): Song =
    Song(
        videoId = id,
        title = title,
        artist = artists,
        thumbnailUrl = thumbnail,
        durationText = duration?.let(::durationText),
    )

/**
 * Whether a Bluetooth name is a pair of earbuds rather than over-ears.
 *
 * The same word list the reference player reads, so a "WF-C510" is drawn as
 * buds and an "WH-1000XM4" as headphones: the name is all Android gives an app
 * about the shape of the thing on the other end.
 */
private fun isBuds(name: String?): Boolean {
    val lower = name?.lowercase() ?: return false
    // Sony names its earbuds WF-… and its over-ears WH-…, and neither word
    // appears in the name, so the prefix is the only thing to read.
    if (lower.startsWith("wf-") || lower.startsWith("wf ")) return true
    if (lower.startsWith("wh-") || lower.startsWith("wh ")) return false
    return lower.contains("buds") ||
        lower.contains("airpods") ||
        lower.contains("earpods") ||
        lower.contains("earphone") ||
        lower.contains("freebuds") ||
        lower.contains("pods")
}

private fun durationText(ms: Long): String {
    val total = ms / 1000
    val minutes = total / 60
    val seconds = total % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}
/**
 * The whole player, drawn by `NowPlayingScreen`, driving this app's session:
 * the transport, the seek, likes, shuffle and repeat, and the queue it shows
 * are the ones the rest of the app already uses, so a row tapped here is the
 * row that starts playing there.
 */
@Composable
fun BitchordNowPlaying(
    viewModel: PlayerViewModel,
    onClose: () -> Unit,
    onNavigateToAlbum: (String) -> Unit = {},
    onNavigateToArtist: (String) -> Unit = {},
    onNavigateToListenTogether: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    BitchordPlayerBridge.install(context)
    val platform = LocalPlayerPlatform.current
    val uiState by viewModel.uiState.collectAsState()
    val session = LocalPlayerSession.current
    val song = uiState.currentSong ?: return
    val mapped = remember(song) { song.toBitchordSong() }
    val queue = remember(uiState.queueItems) { uiState.queueItems.map { it.toBitchordSong() } }
    val keys = uiState.queueEntryKeys
    val lines = remember(uiState.lyrics) { uiState.lyrics.map { LyricLine(timeMs = it.time, text = it.text) } }
    // The words this player draws are the app's own, and the app loads them for
    // whichever player surface is open. This one used to read `uiState.lyrics`
    // and never ask for them, so the sleeve showed lyrics only after the lyrics
    // page had been opened somewhere else. Ask on the track, as the other players do.
    LaunchedEffect(song.id) { viewModel.loadLyrics(song) }
    val positionState by viewModel.currentPosition.collectAsState()
    // The transport follows the intent to play, not only the renderer: a stream
    // that is buffering has `isPlaying == false` while the player is still
    // asking to play, and drawing a play glyph there made a tap on it pause the
    // track the user was waiting for.
    val wantsPlayback by viewModel.wantsPlaybackState.collectAsState()
    val position = remember { PlaybackPosition() }
    position.report(positionState, isPlaying = uiState.isPlaying)
    val configuration = LocalConfiguration.current
    var menuOpen by remember { mutableStateOf(false) }
    var songDetailsOpen by remember { mutableStateOf(false) }
    // The view model resolves a canvas only while a player surface says it can
    // draw one — the Metrolist player announces that from its own screen. This
    // player is a player surface too, so it announces the same thing for as long
    // as it is on screen, and the clip is handed over before the player composes
    // because it asks its host for one rather than searching the providers.
    //
    // No music video: this banner draws a clip that is a file, and asking for the
    // streamed video canvas prepares a music video for playback to swap its
    // stream with — if that video then fails, the audio dies with it.
    DisposableEffect(viewModel) {
        viewModel.setCanvasVisible(true, withMusicVideo = false)
        onDispose { viewModel.setCanvasVisible(false) }
    }
    // The clip is a function of the track and the clips the view model has
    // resolved for it, not of every frame the player recomposes. It lands a
    // moment after the track does, and again whenever the canvas switch goes
    // back on, so the hand-over follows both: a clip resolved late — or one the
    // switch had stopped the player from drawing — reaches the player without
    // waiting for the next track.
    val canvasEnabled = AppSettings.shared.isCanvasEnabled
    val resolvedCanvasKey =
        uiState.currentSong?.let {
            listOf(
                it.spotifyAnimatedCoverUrl,
                it.appleMusicAnimatedCoverUrl,
                it.appleMusicTallAnimatedCoverUrl,
                it.viviMusicAnimatedCoverUrl,
                it.tidalAnimatedCoverUrl,
                it.convxAnimatedCoverUrl,
                it.musicVideoCanvas?.url,
            )
        }
    LaunchedEffect(song.id, canvasEnabled, resolvedCanvasKey) {
        if (!canvasEnabled) return@LaunchedEffect
        BitchordCanvas.clips.value = viewModel.currentCanvasClip()
        // Nothing resolved for this track yet, now that a surface that draws
        // clips wants one: ask again rather than leave the sleeve bare.
        if (BitchordCanvas.clips.value == null) viewModel.refreshCanvasForCurrentSong()
    }
    // The infinity segment is the queue's autoplay, and this app already has
    // that: `autoLoadMore` is the setting that lets the queue fetch similar
    // tracks when it runs out. Read in composition, not latched at open: the
    // preference is snapshot state, so a change from the settings page moves
    // this highlight as well.
    val autoplay = AppSettings.shared.autoLoadMore

    NowPlayingScreen(
        song = mapped,
        isPlaying = uiState.isPlaying || wantsPlayback,
        isLoading = false,
        position = position,
        durationMs = song.duration ?: 0L,
        audioVersionSwitching = false,
        qualityUpgraded = false,
        queue = queue,
        queueIndex = uiState.currentQueueIndex.coerceAtLeast(0),
        hasPrevious = uiState.currentQueueIndex > 0,
        hasNext = uiState.currentQueueIndex in 0 until queue.lastIndex,
        repeatMode = uiState.repeatMode,
        shuffleEnabled = uiState.isShuffleOn,
        autoplayEnabled = autoplay,
        signedIn = true,
        accountName = null,
        likeStatus = if (uiState.isLiked) LikeStatus.LIKE else LikeStatus.INDIFFERENT,
        onToggleLike = viewModel::toggleLike,
        onPlayPause = { session?.togglePlayPause() },
        onNext = { session?.skipToNext() },
        onPrevious = { session?.skipToPrevious() },
        previousRestarts = { false },
        currentPlaybackSong = { mapped },
        onBlockedControl = {},
        onSeek = viewModel::seekToPosition,
        onSeekFraction = { fraction ->
            val total = song.duration ?: 0L
            if (total > 0L) viewModel.seekToPosition((total * fraction).toLong())
        },
        onToggleShuffle = viewModel::toggleShuffle,
        onCycleRepeat = viewModel::toggleRepeat,
        onToggleAutoplay = {
            AppSettings.shared.autoLoadMore = !AppSettings.shared.autoLoadMore
        },
        onToggleCanvas = {
            AppSettings.shared.playerCanvasEnabled = !AppSettings.shared.isCanvasEnabled
        },
        canvasOnCellular = !AppSettings.shared.canvasLoadOnlyWifi,
        onToggleCanvasCellular = {
            AppSettings.shared.canvasLoadOnlyWifi = !AppSettings.shared.canvasLoadOnlyWifi
        },
        onJumpTo = { index -> keys.getOrNull(index)?.let(viewModel::playQueueEntry) },
        onRemoveFromQueue = { index -> keys.getOrNull(index)?.let(viewModel::removeQueueEntry) },
        onMoveInQueue = { from, to ->
            val fromKey = keys.getOrNull(from)
            val toKey = keys.getOrNull(to)
            if (fromKey != null && toKey != null && from != to) {
                val reordered = keys.toMutableList()
                reordered.removeAt(from)
                reordered.add(to, fromKey)
                viewModel.reorderQueueEntries(reordered)
            }
        },
        onClearQueue = {},
        onOpenMenu = { menuOpen = true },
        onOpenAlbum = {},
        onOpenArtist = { _, _ -> },
        onOpenPlaybackSource = {},
        onListenTogether = {},
        lyrics = lines.ifEmpty { null },
        lyricsSource = null,
        lyricsProviderStates = emptyMap(),
        onSelectLyricsProvider = {},
        lyricsUnavailable = lines.isEmpty(),
        lyricsOffsetOpen = false,
        onDismissLyricsOffset = {},
        windowWidth = configuration.screenWidthDp.dp,
        windowHeight = configuration.screenHeightDp.dp,
        modifier = modifier,
    )
    if (menuOpen) {
        PopupVisibility(visible = menuOpen) {
            platform.PlayerMenu(
                viewModel = viewModel,
                onDismiss = { menuOpen = false },
                onNavigateToAlbum = onNavigateToAlbum,
                onNavigateToArtist = onNavigateToArtist,
                onNavigateToListenTogether = onNavigateToListenTogether,
                onShowSongDetails = {
                    menuOpen = false
                    songDetailsOpen = true
                },
                extraActions = emptyList<PlayerMenuAction>(),
            )
        }
    }
    if (songDetailsOpen) {
        PopupVisibility(visible = songDetailsOpen) {
            platform.SongDetailsSheet(
                viewModel = viewModel,
                onDismiss = { songDetailsOpen = false },
            )
        }
    }
}

/**
 * The phone's media stream: the level the player's volume bar shows and writes.
 *
 * Android keeps one media index per output and swaps which one is in force on a
 * route change without announcing it, so the level is read again when the
 * player asks for a refresh, not only when the stream changes. The hardware
 * keys and the system panel move the same stream, so the bar follows them.
 */
private class DeviceSystemVolume : SystemVolume {
    private val audioManager: AudioManager?
        get() = BitchordPlayerBridge.appContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _level = MutableStateFlow(readLevel())

    override val level: StateFlow<Float>
        get() {
            watch()
            return _level.asStateFlow()
        }

    private var observing = false

    private val observer =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(
                selfChange: Boolean,
                uri: Uri?,
            ) {
                _level.value = readLevel()
            }
        }

    override fun set(level: Float) {
        watch()
        val manager = audioManager ?: return
        val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (max <= 0) return
        val step = (level.coerceIn(0f, 1f) * max).roundToInt().coerceIn(0, max)
        manager.setStreamVolume(AudioManager.STREAM_MUSIC, step, 0)
        _level.value = readLevel()
    }

    override fun refresh() {
        watch()
        _level.value = readLevel()
    }

    private fun readLevel(): Float {
        val manager = audioManager ?: return 0f
        val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (max <= 0) return 0f
        return (manager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max).coerceIn(0f, 1f)
    }

    /** Follows the hardware keys and the system panel, once a context is there. */
    private fun watch() {
        if (observing) return
        val resolver = BitchordPlayerBridge.appContext?.contentResolver ?: return
        observing = true
        resolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        _level.value = readLevel()
    }
}

/**
 * One row per physical output. Android lists a Bluetooth headset twice — once
 * as A2DP and once as SCO — and both entries are the same pair of headphones.
 * The key carries the device's own name, so two different headsets, and the
 * phone beside them, stay separate rows.
 */
internal fun distinctAudioOutputs(devices: List<AudioOutputDevice>): List<AudioOutputDevice> =
    devices.distinctBy { device ->
        val name = device.name.trim().lowercase().ifEmpty { "id:${device.id}" }
        "$name|${device.kind}"
    }
