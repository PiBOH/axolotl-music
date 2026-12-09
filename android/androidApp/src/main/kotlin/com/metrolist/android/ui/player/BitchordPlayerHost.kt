package com.metrolist.android.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.metrolist.shared.viewmodels.PlayerViewModel
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.lyrics.LyricsSource
import com.music.bitchord.data.settings.AudioQuality
import com.music.bitchord.ui.player.AutoMixArtworkPreferences
import com.music.bitchord.data.settings.TransitionWindow
import com.music.bitchord.data.settings.MixBlend
import com.music.bitchord.data.settings.MixTransitionView
import com.music.bitchord.data.settings.LastPlayerScreen
import com.music.bitchord.data.settings.PlayerTheme
import com.music.bitchord.data.settings.SmartAnalysis
import com.music.bitchord.playback.PlaybackPosition
import com.music.bitchord.ui.player.AudioOutputDevice
import com.music.bitchord.ui.player.CanvasVideoSpec
import com.music.bitchord.ui.player.LyricsRomanizationResult
import com.music.bitchord.ui.player.LyricsTranslationResult
import com.music.bitchord.ui.player.MusicVideoQualityUi
import com.music.bitchord.ui.player.NowPlayingScreen
import com.music.bitchord.ui.player.OutputFormatUi
import com.music.bitchord.ui.player.PartyUi
import com.music.bitchord.ui.player.PlayerHost
import com.music.bitchord.ui.AppUi
import com.music.bitchord.ui.AppUiHost
import com.music.bitchord.data.settings.LibrarySort
import com.music.bitchord.ui.player.PlayerPlatform
import com.music.bitchord.ui.player.PlayerSettingsSource
import com.music.bitchord.data.canvas.CanvasArtwork
import com.music.bitchord.playback.AutoMixVisualState
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * BitChord's player, drawn by this app.
 *
 * The imported module (see `android/bitchordPlayer`) is the reference's own
 * player code; what it needs from the app it is drawn in is a [PlayerHost], and
 * this is the narrowest one that lets the whole screen stand up: the track that
 * is playing, its artwork and its lyrics, an empty queue and the transport the
 * user is already pressing. The rest — a real output picker, the party, cast,
 * canvas, video — keeps the interface's own defaults, so those surfaces stay
 * out of the way instead of being drawn inert.
 */
object BitchordPlayerBridge {
    private var installed = false

    fun install() {
        if (installed) return
        PlayerPlatform.install(BitchordHost)
        AppUi.install(BitchordAppUi)
        installed = true
    }
}

private object BitchordHost : PlayerHost {
    override val settings: PlayerSettingsSource = BitchordSettings

    override fun cachedCanvas(song: Song): CanvasArtwork? = null

    override suspend fun canvasFor(song: Song): CanvasArtwork? = null

    @Composable
    override fun CanvasVideo(spec: CanvasVideoSpec, modifier: Modifier) = Unit

    @Composable
    override fun rememberRemoteArtworkUrl(song: Song?): String? = song?.thumbnailUrl

    override val volume: com.music.bitchord.ui.player.SystemVolume = object : com.music.bitchord.ui.player.SystemVolume {
        override val level: StateFlow<Float> = MutableStateFlow(0f)

        override fun set(level: Float) = Unit

        override fun refresh() = Unit
    }

    @Composable
    override fun rememberAudioOutputs(): List<AudioOutputDevice> = emptyList()

    @Composable
    override fun rememberOutputPicker(onOpen: () -> Unit): () -> Unit = onOpen

    override fun selectAudioOutput(id: Int?) = Unit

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
private object BitchordSettings : PlayerSettingsSource {
    override val animatedCanvas: StateFlow<Boolean> = MutableStateFlow(false)
    override val audioQualityCellular: StateFlow<AudioQuality> = MutableStateFlow(AudioQuality.entries.first())
    override val audioQualityWifi: StateFlow<AudioQuality> = MutableStateFlow(AudioQuality.entries.first())
    override val canvasOverCellular: StateFlow<Boolean> = MutableStateFlow(false)
    override val fullBleedArtwork: StateFlow<Boolean> = MutableStateFlow(true)
    override val showTotalDuration: StateFlow<Boolean> = MutableStateFlow(false)
    override val hideSongStatus: StateFlow<Boolean> = MutableStateFlow(false)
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

/**
 * What BitChord's pages ask the app around them. The player reads none of it
 * on its own — the swipe preference and the library ordering belong to the
 * pages this app does not draw — but the object is installed because their
 * queue and history read it while the player is up.
 */
private object BitchordAppUi : AppUiHost {
    override val swipeToPlayNext: StateFlow<Boolean> = MutableStateFlow(false)
    override val pinnedPlaylists: StateFlow<List<String>> = MutableStateFlow(emptyList())
    override val librarySort: StateFlow<LibrarySort> = MutableStateFlow(LibrarySort.entries.first())

    @Composable
    override fun downloadedIds(): Set<String> = emptySet()
}

/** BitChord's `Song` for one of this app's tracks. */
private fun com.metrolist.shared.viewmodels.PlayerViewModel.SongUiModel.toBitchordSong(): Song =
    Song(
        videoId = id,
        title = title,
        artist = artists.joinToString(", ") { it.name },
        thumbnailUrl = thumbnail,
        artistId = artists.firstOrNull()?.id,
        albumId = null,
        albumName = album,
    )

/**
 * The whole player, drawn by `NowPlayingScreen`.
 *
 * The queue is empty on purpose in this pass: the screen, its transport, its
 * artwork, its lyrics and its action row are what is being looked at, and a
 * queue entry would need this app's queue entries mapped before it means
 * anything.
 */
@Composable
fun BitchordNowPlaying(
    viewModel: PlayerViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BitchordPlayerBridge.install()
    val uiState by viewModel.uiState.collectAsState()
    val session = com.metrolist.shared.playback.LocalPlayerSession.current
    val song = uiState.currentSong ?: return
    val mapped = remember(song) { song.toBitchordSong() }
    val lines = remember(uiState.lyrics) { uiState.lyrics.map { LyricLine(timeMs = it.time, text = it.text) } }
    val positionState by viewModel.currentPosition.collectAsState()
    val position = remember { PlaybackPosition() }
    position.report(positionState, isPlaying = uiState.isPlaying)
    val configuration = LocalConfiguration.current

    NowPlayingScreen(
        song = mapped,
        isPlaying = uiState.isPlaying,
        isLoading = false,
        position = position,
        durationMs = song.duration ?: 0L,
        audioVersionSwitching = false,
        qualityUpgraded = false,
        queue = emptyList(),
        queueIndex = 0,
        hasPrevious = true,
        hasNext = true,
        repeatMode = uiState.repeatMode,
        shuffleEnabled = uiState.isShuffleOn,
        autoplayEnabled = false,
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
            val duration = song.duration ?: 0L
            if (duration > 0L) viewModel.seekToPosition((duration * fraction).toLong())
        },
        onToggleShuffle = viewModel::toggleShuffle,
        onCycleRepeat = viewModel::toggleRepeat,
        onToggleAutoplay = {},
        onJumpTo = {},
        onRemoveFromQueue = {},
        onMoveInQueue = { _, _ -> },
        onClearQueue = {},
        onOpenMenu = {},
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
}
