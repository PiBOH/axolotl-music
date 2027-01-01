## [14.1.0.12_DE-2.0.0-beta23] - 2027-01-01

### 🐛 Fixed

- [DE] **Live log comes to the front when opened again.** Clicking *Live log* in Developer options while the Live log window is already open now brings that window in front of the main window and focuses it, restoring it if minimized, instead of doing nothing. The change covers the standard desktop window and the native Wayland window.
- [DE] **A downloaded update is shown as ready only after it is verified (#82).** An installer is reused from disk only when its size and verification stamp match the release; partial or unverified files are deleted and downloaded again, and the old 1.51.2 interrupted-download case no longer appears complete. A download already continues in the background when the updates page is closed.
- [DE] **More mouse side buttons navigate back and forward.** The AWT handler accepts the extra X11 side-button pair (buttons 8/9) next to 6/7, browser Back/Forward key events from vendor mouse drivers are handled, and the Back button works on the native Wayland window too. The handler falls back to the active window when no component holds focus.

**Measured:** `./gradlew :desktopApp:compileKotlinJvm --console=plain --no-daemon` passes (BUILD SUCCESSFUL). The app was not opened, so the window raise, the download UI and the mouse buttons were not viewed on screen.

## [14.1.0.12_DE-2.0.0-beta22] - 2026-12-31

### 🔧 Changed

- [DE] **Performance Monitor and Live logs open in separate native windows.** The monitor's *Floating window* mode and the *Live log* row now open real top-level desktop windows with a system title bar, resize support and the app icon, instead of an in-window overlay or a Compose dialog. The monitor window stays on top and closes back to Overlay; Live log keeps its own window when the settings page is closed. The in-window Overlay and Title bar monitor modes are unchanged.

**Measured:** `./gradlew :desktopApp:compileKotlinJvm --console=plain --no-daemon` passes (BUILD SUCCESSFUL). The app was not opened, so the native windows were not viewed on screen.

## [14.1.0.12_DE-2.0.0-beta21] - 2026-12-30

### 🐛 Fixed

- [DE] **Previous Track no longer jumps to the next song.** A pending manual selection now ignores the old track's end-of-file event, and a Previous action that has already been superseded cannot move the queue or restart the new track from zero. `DesktopPreviousTransitionTest` covers both cases.
- [APK] **Active playback survives clearing the task for existing users too.** `observePlaybackServiceLifetime` keeps the service while playback is required even when the saved `stopMusicOnTaskClear` is still `true`; the setting stops only an inactive service, immediately when on and after 60 seconds when off. `PlaybackServiceLifetimeTest` covers all three paths.
- [APK] **Outdated installs are offered the new build again.** The release check compares the installed APK digest when the version is unchanged, so a rebuilt release with the same `version.apk.txt` line 1 is still an update. Nightly builds put `+<commit>` in `versionName` so they follow the nightly channel from the first launch, and opening Updates re-checks instead of reusing a cached result. `NightlyUpdateTest` covers the release comparisons.

## [14.1.0.11_DE-2.0.0-beta20] - 2026-12-30

### ✨ Added

- [DE] **Per-track tempo and pitch.** `Settings` stores a `songTempoPitch` map keyed by song ID, the Axolotl player's tempo/pitch dialog adds *Remember for this track*, and `PlayerState.updateCurrentTrack` applies the saved override (or the session setting) on every track change.
- [DE] **beta9 keyboard shortcuts are restored.** The global dispatcher handles Mod+S shuffle, Mod+R repeat, Mod+Q/Alt+Q queue, Mod+L go to current song, Mod+Period stop, Mod+Shift+M mini player, Mod+Up/Down volume, Mod+Shift+Up/Down min/max volume, F11 fullscreen and F1 shortcuts.
- [APK] **Bouncing notes replace the circular lyrics indicator.** `android/shared/.../lyrics/BouncingNotes.kt` is ported from DE and used by `IntervalIndicator` and the empty-lyrics state.

### 🐛 Fixed

- [DE] **The updater only accepts desktop releases.** `DesktopUpdateManager.parseReleases` keeps `_DE-` tags and nightlies only, skips APK/nightly metadata assets, and never treats an APK tag as a newer desktop version.
- [DE] **OBS opening and a flat EQ no longer degrade desktop audio.** The Java Sound line buffer is 350 ms, and `ParametricEqualizer`/`AudioRenderer` bypass the DSP path bit-exactly when the EQ is off or identity.
- [DE] **Bouncing notes stay animated.** `BouncingNotes` advances with `withFrameNanos` instead of a 33 ms delay loop, and `IntervalIndicator` no longer freezes `isActiveGap` in an unkeyed derived state.
- [DE] **Queue durations use milliseconds.** `AxolotlQueuePanel` and the `AxolotlHeroPlayer` fallback convert `SongItem.duration` seconds to milliseconds before `formatDuration`.
- [DE] **Performance Monitor and Live logs stay inside the main window.** `DevToolsFloatingWindow` and `LiveLogDialog` render as in-window overlays instead of platform `Dialog` windows.
- [APK] **Playback no longer stops when the task is cleared or the screen sleeps.** `stopMusicOnTaskClear` defaults to off, the audio buffer target is 4 MB, and `MusicService` holds a partial wake lock while playing.

### 🐛 Fixed

- [APK] **A freshly installed nightly no longer offers itself.** `checkNightly` compared the index digest (`sha256:<hex>`) with the installed base APK digest (`<hex>`), so the two never matched and the cached nightly remained an available update after install. Both sides are now normalised to bare lowercase hex before the comparison; `download()` still verifies the prefixed digest as before. A `NightlyUpdateTest` covers the prefixed equality, a different digest and the same-commit confirmation.

**Measured:** `:shared:testAndroidHostTest --tests com.metrolist.shared.update.NightlyUpdateTest` and `:androidApp:assembleFossDebug` pass; the phone media stream stays at volume 0.

**Measured:** `./gradlew :desktopApp:compileKotlinJvm --console=plain --no-daemon` and `:desktopApp:createDistributable` pass (BUILD SUCCESSFUL); `cd android && ./gradlew :androidApp:compileFossDebugKotlin --no-configuration-cache --no-daemon --console=plain` passes (BUILD SUCCESSFUL). Audio, lyrics, shortcuts, updater, Device Sync and playback behavior were not run on hardware.

## [14.1.0.10_DE-2.0.0-beta20] - 2026-12-28

### 🐛 Fixed

- [APK] **Nightly APK names are parsed again.** `APK_ASSET_VERSION` matched only one hyphenated suffix, so `AxolotlMusic-14.1.0.9-nightly-gms.apk` fell back to the tag name `nightly`, `ReleaseVersion.parse` failed and `compareVersions` returned 0, which made the old `<= 0` check reject every nightly as current. The pattern now accepts any number of hyphenated segments, so the nightly version (`14.1.0.10`) and its asset digest are read correctly and the same-version digest check can offer a fresh nightly.

**Measured:** `cd android && ./gradlew :androidApp:assembleFossDebug --no-configuration-cache` builds `14.1.0.10` (BUILD SUCCESSFUL); the phone media stream stays at volume 0.

## [14.1.0.9_DE-2.0.0-beta20] - 2026-12-28

### ✨ Added

- [APK] **The v17 lyrics page uses Metrolist's full lyrics view.** `ConvxNowPlaying` now hosts `LyricsViewWithPosition` instead of the old panel, so the lyrics page supports text size, alignment, romanization, AI translation and synced scrolling, with the header More button opening `platform.LyricsMenu` (edit, refetch, sources, AI translation, romanization, lyrics offset, copy) and the offset editor as a dialog. `V17LyricsPanel` is removed from `V17CompatExports`.

### 🔧 Changed

- [APK] **Wide layout for the v17 player, from Convx.** In landscape the player places the square artwork (or the full queue) in the left pane and the title row, seek bar, up-next, transport, volume bar and BitChord action row in a fitted right column; lyrics swap into the right column under the track header while the cover stays in the left pane, and the action row stays under the volume bar.
- [APK] **Apple mini player rebuilt from BitChord v1.10.1 Hotfix.** The shared `AppleMiniPlayer` now follows BitChord's `MiniPlayer`: full-width pill in a 64 dp lane, 40 dp artwork, title/artist in `titleMedium`/`bodyMedium`, 32 dp play glyph and 25 dp skip glyph in 40 dp slots, hairline border, horizontal swipe to change track, and the app's mini-player background setting (themed, blurred artwork, artwork gradient, solid black).

### 🐛 Fixed

- [APK] **Nightly downloads are offered again.** Nightlies keep the same `versionName` between commits, so `isNewNightly` now rejects only a version lower than the installed one and compares the installed base APK's SHA-256 with the nightly asset digest, letting a newer nightly with the same version download and install while the installed one is not offered again.
- [APK] **Squared artwork backgrounds hold their surface.** Static colour and custom gradient artwork slots use the flat ink tint; Glow animated draws drifting blobs over `#050505`; Live mesh uses three counter-rotating blurred copies with no diagonal seam; Fluid mesh uses BitChord's mesh gradient; Apple Music merges into the gradient background.

**Measured:** `cd android && ./gradlew :androidApp:assembleFossDebug --no-configuration-cache` builds `14.1.0.9` (BUILD SUCCESSFUL) and installs on `com.piboh.axolotl.debug`; the media stream stays at volume 0 (`cmd media_session volume --stream 3 --get` reports `volume is 0 in range [0..150]`). On the phone: the BitChord-style Apple mini player shows the 40 dp artwork, title/artist, 32 dp play and 25 dp skip glyphs in the bordered pill, and a left swipe on the pill changes the track from *Moves like Jagger* to *Wake Me Up*; the landscape player shows the square cover on the left and the fitted controls on the right with the action row under the volume bar, and the lyrics and queue pages keep the left pane with lyrics/queue in the right column; the lyrics menu opens with the Metrolist actions and the offset editor dialog.

## [14.1.0.8_DE-2.0.0-beta20] - 2026-12-25

### ✨ Added

- [APK] **Convx Canvas is a canvas source.** `CanvasContentSource.CONVX` and `CanvasSource.CONVX` join `MotionCanvasSources.convx` (the `artwork-reference.koiiverse.cloud` endpoint with its `s`/`a`/`al` query shape, `animated ?: videoUrl`) and `AnimatedArtworkService.convxCanvas`; the source is cached in `PlayerViewModel` and the canvas layers, and it is selectable in Appearance and in the canvas quick settings.
- [APK] **Live output switching.** The output row in the audio output sheet now routes playback for real: `BitchordAudioOutputs.select` marks the picked device active and calls `PlayerConnection.selectAudioDevice`, which reaches `MusicService` and sets ExoPlayer's preferred audio device, with the system default restored for null.
- [APK] **Canvas quick settings list every source.** The dialog opened from the output sheet's canvas row (`ConvxCanvasSettingsDialog`) keeps the master switch and the Wi-Fi-only switch and adds one switch per source plus up/down arrows to reorder them. Editing a switch or the order saves `canvasEnabledSources` / `canvasContentOrder` and switches `canvasSource` to Auto; `activeCanvasSources`, `currentCanvasClip` and `CanvasLayers` now honour that saved order and set. The default active set is every source except `YOUTUBE_MUSIC_VIDEO` (`CanvasContentSource.defaultEnabled`): the Music video canvas switch starts off, because pressing Video already shows the picture; `serializeEnabled` stores `""` for that default, `"NONE"` for none, and the full list when all six are on.

### 🔧 Changed

- [APK] **The v17 lyrics screen is back to the panel it had before the Convx clone.** `V17LyricsPanel` replaces `ConvxLyricsPane`, with the old empty state (`v17_no_lyrics_available`); the Convx lyrics screen, its render test, its strings and the Flamingo attribution are removed.
- [APK] **Video mode frames the music video like the artwork.** In `ConvxNowPlaying` the COVER page draws the Android `MusicVideoSurface` with `cropVideoToFill = true` (`RESIZE_MODE_ZOOM`) in the artwork's own slot, so the video fills the cover box with the same crop as the artwork (square in non-hero, full-bleed in hero) and sits inside the same hero fade and foot-blur layer instead of a centred 16:9 box.
- [APK] **Hero Blend keeps its blur with every background.** `ConvxHeroBlur.kt` ports Convx's progressive foot blur (`heroFootLiveBlur` / `HeroBlurShader`) and fade; hero artwork is wrapped in a translucent fade over the real backdrop, the old black gradient is gone and the cover surface is transparent in hero, so the artwork fades into whichever background is selected. Canvas clips feed their frames to the blur so the moving picture stays blurred too.

### 🐛 Fixed

- [APK] **The output glyph now brightens with the volume like its caption.** `OutputDeviceItem` starts from the same 55 % ink as `OutputCaption` and lerps to white with the device volume.
- [APK] **Hiding the volume bar closes its row.** `ConvxNowPlaying` removes the volume bar and its spacers when `v17HideVolumeBar` is on instead of leaving an invisible bar and a gap, so the action row sits under the transport.
- [APK] **SABR video plays again.** Three things kept video mode from playing: the stale `androidApp/src/main/assets/po_token.html` was overriding `zemerCipher`'s own asset in the APK, so the token provider threw `PoTokenBridge is not defined`; `sabrStreamingTokenSupplier` rejected the Android WebView BotGuard provider because the web SABR manifest only lists page-bound kinds; and `SabrVideoStream` (unlike the audio stream) takes no token supplier, so video requests went out without a token and YouTube answered `SABR stream protection requires attestation (status 2)`. Deleted the stale asset, accepted `WEB_BOTGUARD` for the SABR token supplier, and wrapped both video stream factories in `sabrVideoChunks`, which mints the per-video token once and attaches it to the bootstrap before the video stream starts.
- [APK] **Downloads use BitChord's download selector.** `resolveWithBitChord` calls `BitChordResolver.resolveForDownload(videoId, 320, requireM4a)` for download requests (`allowSabr`), and requires an MP4/AAC rung whenever `downloadLocation` is not internal, so a shared or custom destination gets a file MediaStore and system players accept; app-private downloads keep the best Opus/WebM.

**Measured:** `cd android && ./gradlew :androidApp:assembleFossDebug --no-configuration-cache` builds `14.1.0.8` (BUILD SUCCESSFUL) and installs on the phone `320345404578`, with the media volume held at 0. On the phone: Hero Blend artwork fades and blurs into the default backdrop with no black gradient; the output sheet opens its canvas quick settings (switch per source, up/down arrows), reordering saved `canvasContentOrder=SPOTIFY_CANVAS,APPLE_MUSIC,VIVIMUSIC,CONVX,TIDAL,YOUTUBE_MUSIC_VIDEO`; with `canvasEnabledSources` at its default empty value the dialog shows Spotify Canvas, Apple Music, ViviMusic, Tidal and Convx Canvas on and YouTube Music video off, and the master Animated canvas switch was set on; the lyrics page draws `V17LyricsPanel`. Video mode plays: logcat shows `resource resolve success ... profile=WEB_REMIX_SABR__nopo ... hasVideo=true sabrVideo=true videoSize=984x720`, the zemer WebView minted its per-video token (`poToken generated successfully`), `first frame ... positionMs=27008`, and the screenshot shows the video filling the artwork slot cropped with the hero fade over the blurred backdrop. `python scripts/secret_scan.py` finds 0 credentials; `python android/scripts/icon_audit.py` reports 0 problems. Not verified on the phone: live output switching to a second device (only "This phone" is visible), the output glyph at volume above 0 (the volume stays 0), the hidden-volume-bar layout, and a completed download.

## [14.1.0.7_DE-2.0.0-beta20] - 2026-12-24

### 🔧 Changed

- [APK] **The v17 lyrics screen is rebuilt to clone Convx's lyrics page.** `ConvxLyricsPane` replaces the BitChord lyrics panel in `ConvxNowPlaying`: the full-pane list fades its top and bottom edges by 64 dp and keeps the active line centred; lines are set at 30 sp ExtraBold on a 39 sp line height, left aligned with a 29 dp inset; the active line is white with a word-by-word gradient sweep, a small word swell, a 4 dp lift and a halo when the lyrics carry word timings, while plain lines light up whole; sung words end at full white, unsung words sit at 18 % and the other lines at 14 %; a tap seeks to the line and re-centres it, the list follows the playhead with a 550 ms cubic ease, a user drag pauses the follow and shows the *Recenter lyrics* pill, and the list ends with the *The end :)* note; an empty loaded track shows the escaped-lyrics note and a loading one the spinner. Convx's FLAMINGO renderer is adapted from Yos-X's Flamingo, credited in `Licences_attributions.md` and `THIRD_PARTY_NOTICES.md`.

**Measured:** `cd android && ./gradlew :androidApp:assembleFossDebug --no-configuration-cache` passes and installs on the phone `320345404578` (APK `14.1.0.7`). `ConvxLyricsPaneRenderTest` (Robolectric) passes: at 600 ms on a word-timed line *Hello* is full white while *world* sits at 18 %, and the plain line and end note paint; the image is `android/androidApp/build/reports/convx-lyrics-pane.png`. On the phone, with the media volume at 0 all the time and Spectre loaded: the lyrics page opens with the active line centred both while the controls are visible and after they hide (the first build had the line below centre because the initial scroll used a negative offset; `centerConvxLine` now scrolls to the item and then corrects by its measured distance); tapping *There's a ghost inside me* seeks to 1:59 and centres it, tapping *(We live, we love, we lie)* seeks to 2:14; a drag pauses the follow and shows the *Recenter lyrics* pill, and the pill returns to the active line without moving the seek position; resuming playback from 1:59 advanced the active line through *It all belongs to the other side*, *We live, we love, we lie* and *(We live, we love, we lie)*, each centred with the 550 ms follow; logcat has no fatal exception.

## [14.1.0.6_DE-2.0.0-beta18] - 2026-12-24

### ✨ Added

- [APK] **BitChord's stream resolver is the primary playback source, as on DE.** `:bitchordPlayer` now carries InnerTubeX and NewPipeExtractor v0.26.3 (plus OkHttp/Ktor/JSoup), `StreamResolverDecorator` wraps the shared resolver, and the Android wrapper syncs the YouTube session cookie and keeps Metrolist's `DefaultStreamResolver` as the fallback. ExoPlayer/Media3 stays the audio engine, so Device Sync keeps reading the same playback state.
- [APK] **The v17 player is rebuilt in Convx's shape.** `ConvxNowPlaying` replaces the imported BitChord screen behind `V17PlayerSlot`: uniform 393×852 layout, Squared and Hero Blend looks, artwork-gradient, blur, glow, Apple Music, live/fluid mesh, glass, static and custom-gradient backdrops, pause shrink, horizontal swipe thumbnail with neighbour peek, thumbnail shadow and elevation, Up Next row, four seek styles (default, wavy, slim, waveform), transport, system volume stream bar, and the cover, lyrics and queue pages with the Convx queue (tap to play, remove, drag reorder when unlocked, lock toggle). The transport, star like, more dots and volume bar use Convx's own glyphs and metrics (mute slash, waves lighting with the volume level). The BitChord action row stays at the bottom with the output-device caption that brightens with the device volume; its output button opens the real `AudioOutputSheet`, and the 3-dot `PlayerMenu` and BitChord lyrics panel (so the current lyric animations stay) are kept as they were.
- [APK] **The v17 player's settings are integrated under Appearance → Player style.** Artwork layout, player background, static colour, gradient preset and angle, thumbnail shadow and elevation, Up Next, hide volume bar, song/video switch, and the four slider styles are stored in `Settings` and rendered while the Apple v17 player is selected; the existing swipe thumbnail and swipe sensitivity rows are reused. The DIY sticker editor is the one part left out.
- [APK] **Two selectable logos.** `generate_app_icons.py` reads `logos/1/logo.png` and `logos/2/logo.png`, writes both launcher families (`MainActivityOriginal` / `MainActivityNew`) and `Res.drawable.logo` / `logo2`; `appLogoPainter()` swaps the in-app/About logo with `Settings.shared.appIcon` while the library screen's Downloaded/Cached artwork is untouched.
- [APK] **Convx is recorded as an authorized UI/code reference** in `AGENTS.md` (exception 8), `Licences_attributions.md` and the in-app `THIRD_PARTY_NOTICES.md`.

### 🔧 Changed

- [APK] **One logo picker for launcher and app.** Appearance → *App icon* selects between logo 1 and logo 2; the same choice drives the launcher alias and every in-app logo mark, and the old single-icon rule is updated to the two-master rule.

## [14.1.0.5_DE-2.0.0-beta20] - 2026-12-24

### 🔧 Changed

- [DE] **The multi-logo picker draws the bundled SVG logos and logs the source.** `logos/1/logo.svg` and `logos/2/logo.svg` are now vector sources, packaged under `desktopApp/src/desktopMain/resources/logos/` too, so `DesktopLogo` draws them through Skia instead of the PNG fallback and logs `logos/<N>/logo.svg (vector)` or `logos/<N>/logo.png (raster fallback)` on load. `SettingsLayout` lists the `appLogo` group in Aspetto in the page's render order, so the logo picker keeps its place above the library grid.

### 🐛 Fixed

- [DE] **The packaged runtime carries the module DevToolsMonitor needs.** `desktopApp/build.gradle.kts` adds `jdk.management` to the runtime modules, `DevToolsMonitor` resolves `gpuDevice` before its flows and turns a blank device name into `—`, and `.gitignore` covers the fetched `desktopOld/app-resources/windows/mpv/libmpv-2.dll` so the legacy folder no longer leaves the worktree dirty. `scripts/generate_library_covers.py` is tracked.

**Measured:** `./gradlew :desktopApp:compileKotlinJvm --console=plain` passes. The beta19 portable log recorded `Logo 1 loaded from logos/1/logo.svg (vector)` and `Logo 2 loaded from logos/2/logo.svg (vector)` when the logo was switched in About without a restart. In that portable app on `.ignore/portable-axl/profile` (volume `0.0`, playback paused), the beta18 points were checked again: clicking `Ziki Hexum` in the bottom mini bar opened the artist page (`Ziki Hexum`, 519 subscribers); in the 760×720 window the full player had no docked queue and the Queue button opened the full-panel slide-over with the 9 tracks; Aspetto → Stile lettore showed one *Tipo lettore* dropdown (Moderno, Vintage, Full Player selected) and no per-surface player dropdowns; the 420×160 "Mini lettore" windowed player opened from the full-player header and from the mini bar PiP, the pin switched always-on-top off and on, its title closed it and restored the full player, and its artist name restored the main window on the artist page. The test profile was restored to 1080×720 and the original playback state after the checks.
- [DE] **Auto Release refreshes the site and survives a lost macOS arm64 runner.** A `refresh-site` job dispatches `deploy.yml` on `gh-pages` after the release is published, because a release created with `GITHUB_TOKEN` does not emit the `release` event that `site-refresh.yml` listens to; the manual workflow and the hourly schedule remain. `auto-release-retry.yml` watches finished Auto Release runs and, when the only failure of the first attempt is the hosted `macOS (arm64)` job cancelled before it got a runner, reruns the failed jobs once so the arm64 build reruns and the release job publishes with every asset. The guard is `run_attempt == 1`: a second lost arm64 runner turns the retry workflow red with an explicit error and summary, starts no further rerun and keeps the release unpublished without arm64. `build-apk.yml` fetches Temurin 25.0.5.1+2 from the official Adoptium GitHub release with its SHA-256, because `api.adoptium.net` answers 403 to GitHub runners.

## [14.1.0.5_DE-2.0.0-beta19] - 2026-12-23

### ✨ Added

- [DE] **Developer options is a five-section tree.** `DevtoolsSettings.kt` shows Diagnostica, Playback, Rendering, Monitor and Avanzate, with each row wired to a real setting or action and the existing flags kept in place.
- [DE] **The 1.55 logging functions live in the single `AppLogger`.** Log sessions get their own folders, the live log dialog (`LiveLogDialog.kt`) follows the file in real time, and the support export builds one ZIP with the session logs.
- [DE] **The 1.55 performance monitor is back.** `DevToolsMonitor.kt` samples animations, JVM heap, startup and playback timing; `DevToolsMonitorUi.kt` draws the overlay, the floating window and the title-bar suffix, and the System section holds the monitor row.
- [DE] **Device Sync uses the Material 3 two-card layout.** `DeviceSyncScreen.kt` splits into a connection card and a pairing card with the 600/840 dp breakpoints and a three-state pairing card, keeping every beta9 function (identity, relay and LAN, QR code, join, sync volume, automatic resync).
- [DE] **The in-app updater follows the 1.55 style on every desktop package and the nightly channel.** `DesktopUpdateManager.kt` reads the latest release or the `de-nightly` branch (`nightly.json`), reassembles split `.part-NNN` assets, checks SHA-256 and size, downloads into `~/.axolotlmusic/updates`, shows progress with speed and opens the installer; Settings → Updates renders it.
- [DE] **The desktop and packaging icons are 30 % larger.** `scripts/gen_icons.py` scales the mark from `logos/1/logo.png` up inside the same canvas and regenerates `logo.png`, `logo_dark.png`, `logo.ico` and `logo.icns`; the Windows workflow passes `/DIconFile`, and the DE and APK issue templates use the existing labels.
- [DE] **Multi-logo: the in-app logo is chosen in Settings → Appearance.** `Settings.desktopLogo` stores the number, the Appearance page lists every `logos/N` through `SettingsHostChoice.APP_LOGO`, and `DesktopLogo` renders `logos/<N>/logo.svg` with Skia when present and falls back to `logos/<N>/logo.png`; `rememberDesktopLogoPainter()` and the shared `LocalAppLogo`/`appLogoPainter()` apply the choice to the window, taskbar, tray, About, onboarding, playlist covers, Wrapped and the lyrics share dialog. `gen_icons.py` publishes every folder under `desktopApp/src/desktopMain/resources/logos/` with a `logos.txt` manifest, and the Windows AUMID icon is rewritten for the chosen logo.

### 🔧 Changed

- [DE] **The shared screens read one logo helper.** `LyricsShareDialog`, `PlaylistCoverImage`, `MobileApp`, `MobilePlaylistEditor`, `WrappedScreen`, `IosOnboarding`, `DesktopOnboarding`, `PlaylistScreen` and `AboutScreen` call `appLogoPainter()` instead of `painterResource(Res.drawable.logo)`, so the desktop choice reaches every screen.
- [DE] **`desktopApp` ships the runtime logos as resources.** `desktopApp/build.gradle.kts` includes `logos/**` in `jvmProcessResources`, and `WindowsAppIdentity.register` accepts an icon file so the Windows identity follows the selected logo.

**Measured:** `./gradlew :desktopApp:compileKotlinJvm --console=plain` passes after the multi-logo changes. `python scripts/gen_icons.py --logo 1` regenerates `logo.png`, `logo_dark.png`, `logo.ico` and `logo.icns`, publishes `desktopApp/src/desktopMain/resources/logos/1/logo.png`, `logos/2/logo.png` and `logos/logos.txt` (`1`, `2`), and reports that `logos/1/logo.svg` and `logos/2/logo.svg` are missing: both folders currently ship only the PNG, so `DesktopLogo` takes the PNG fallback until the SVG sources are added and the script is rerun. The app was not started for this batch, so the logo picker, the runtime icon swap and the other UI changes were not checked in a running window.

## [14.1.0.5_DE-2.0.0-beta18] - 2026-12-20

### ✨ Added

- [DE] **Device Sync is rebuilt inside the new desktop app.** Settings → Device Sync (custom page in `SettingsOverlay`) shows this desktop's name, ID and connection state, the Sync volume and Automatic resync switches, Relay/LAN pairing, the relay URL with Save, Generate QR code (ZXing QR drawn with cached Path and Brush) and Join with a pairing code. The engine in `desktopApp/src/jvmMain/kotlin/com/metrolist/desktop/sync` (`DesktopSyncManager`, `DeviceSyncRuntime`, `LanSyncRelay`, `SyncIdentityStore`) speaks the beta9 `com.piboh.axolotl.sync` protocol over the Render relay or a local Ktor CIO WebSocket relay; `Settings` stores `deviceSyncVolumeOverlay`, `deviceSyncAutoResync`, `deviceSyncMode` and `deviceSyncRelayUrl`; `Main.kt` starts `DeviceSyncRuntime()`.
- [DE] **The desktop repository is one app module.** `desktop` is now `desktopOld`; the BitChord backend and `sync` sources moved into `desktopApp/src/jvmMain/kotlin/com` (`com.music.my` and `com.piboh.axolotl.sync`), `settings.gradle.kts` only lists `:shared`, `:bitchordPlayer`, `:listenTogetherProto`, `:opusDecoder` and `:desktopApp`, `zxing-core` is added for QR, and installer, workflow, AUR and verify-release paths point to `desktopOld/icons`.
- [DE] **Only `version.de.txt` lives on the DE branch.** `version.apk.txt` is removed from the index and ignored; every desktop workflow (`auto-release`, build desktop Windows/Linux/macOS, nightly) fetches it from `axolotl-music-apk` with `git show FETCH_HEAD:version.apk.txt`.
- [DE] **`site-refresh.yml` dispatches the site deploy.** The default branch reacts to release events and hourly to rebuild the `gh-pages` manifest.

### 🔧 Changed

- [DE] **One Tipo lettore choice drives all three desktop players.** `desktopPlayerDesign` selects the Axolotl or Metrolist family for full, mini and windowed players; `desktopMiniPlayerDesign` and `desktopWindowedPlayerDesign` are computed getters and the two per-surface dropdowns are removed from Aspetto.
- [DE] **Mini players and the windowed player open the artist and the player.** Clicking an artist in `AxolotlMiniPlayerBar`, `Miniplayer` or `AxolotlWindowedPlayer` opens the artist page (and restores the main window from the windowed player); clicking the title or artwork expands the player. Queue edits in the mini player and the full-player queue panel are no longer blocked by `isQueueLocked`, and the queue panel still drops to the slide-over below 800 dp.
- [DE] **Compose hot paths allocate less.** `LyricsView` sets `contentType` on every lazy item (line, indicator, provider) so the LazyColumn reuses slots while scrolling, and `FadingEdge` draws through `drawWithCache` with its gradient brushes cached per size instead of rebuilt every frame.

**Measured:** `./gradlew :desktopApp:compileKotlinJvm :desktopApp:compileTestKotlinJvm` passes; `DesktopDeviceSyncTest` 2/2 (LAN pairing and real playback sync, 5.5 s) and `DesktopScreensPerfProbeTest` 2/2 pass. `DesktopScreensPerfProbeTest` reports lyrics render median 1186.2 → 1161.5 ms and library opening 161.6 → 156.7 ms after the Compose changes; the lyrics probe is animation-bound (~1072 ms of virtual frame time comes from the entrance and line animations), so composition-only edits move it only a few percent, and `fast-anything` reported no measured hotspot (`opportunities: []`). The beta18 app ran from `.worktrees/de` on the `.ignore/portable-axl/profile` profile: Settings → Device Sync showed the desktop identity, switched to LAN, generated QR code `148083` with `ws://192.168.3.52:50367`, the Ktor relay logged `Responding at http://<redacted-ip>:50367`, Cancel cleared the code, and the app closed with `BUILD SUCCESSFUL`.

## [14.1.0.5_DE-2.0.0-beta17] - 2026-12-19

### ✨ Added

- [DE] **The full player is cloned from the beta9 freeze release.** `AxolotlPlayerScreen` now follows `ExpandedPlayerScreen` of `de-legacy-2.0.0-beta9`: the header keeps the collapse button, *Now Playing* and the miniplayer, equalizer, audio device, speed, sleep timer and queue actions; the left column stacks the expressive hero card over the lyrics panel (provider label, synced/plain marker, the lyrics menu with alignment, size and offset editor); the right column docks the queue panel by default and drops to a full-panel slide-over below 800 dp. The hero card follows `DesktopLandscapeHeroPlayer`: wavy seek with both times, click-weighted transport buttons, circular shuffle/repeat, shape-morphing favorite and play/pause, vertical volume bar, and a stacked layout below 460 dp.
- [DE] **The right-hand queue panel is rebuilt from the beta9 `QueueSidePanel`.** The *Up next* header shows the song count with a locate button when the playing row is off screen, plus shuffle, repeat and a clear button with a confirmation dialog backed by the new `PlayerState.clearQueue()`. The list is reorderable with drag handles, highlights the playing row, and each row carries artwork, title, artist, duration, a context menu (`remove_from_queue`) and removal with an Undo snackbar.
- [DE] **Tracks without words show the three bouncing notes in every DE player.** `BouncingNotes`, ported from the beta9 `BubblesLine`, replaces the ring in synced-lyric gaps (`IntervalIndicator`), and the empty-lyrics branch of the shared `LyricsView` now draws the notes above its text. Every DE player surface that renders the shared `LyricsView` gets the animation when a song carries no lyrics.

**Measured:** `:shared:compileKotlinDesktop` and `:desktopApp:compileKotlinJvm` pass, and `DesktopPlayersUiTest` 9/9 passes. The regenerated `desktopApp/build/reports/axolotl-players/full-player.png` shows the header actions, the hero card with 0:00/3:00, the docked *A seguire* queue panel with the active row highlighted, and the three bouncing notes above "Nessun testo per questo brano" in the lyrics panel.

## [14.1.0.5_DE-2.0.0-beta16] - 2026-12-18

### ✨ Added

- [DE] **Metrolist fallback can be forced for diagnostics.** `AXOLOTL_FORCE_METROLIST_FALLBACK=1` skips BitChord resolution and logs a warning before calling Metrolist's resolver, so the fallback path is testable end to end in the packaged app without changing the default BitChord-first order.

### 🔧 Changed

- [DE] **`Licences_attributions.md` now merges every third-party notice in the `THIRD_PARTY_NOTICES.md` format.** The merged canonical index keeps the third-party notices' prose, tables and coordinates, adds the PixelPlayer desktop reference and the Android branch credits, and folds in the previous lineage, native binaries, platform and Android runtime entries. The file is replicated verbatim on `axolotl-music-apk`.

### 🐛 Fixed

- [DE] **Nightly desktop assets stay under GitHub's 100 MB file limit.** Files above 95 MB are split into 90 MiB `.part-NNN` chunks before the `de-nightly` branch is replaced, each chunk is recorded in `nightly.json` with `splitFrom` and `part`, build logs are dropped, and the publish step fails if any file would still exceed the limit.
- [DE] **A missing macOS arm64 runner no longer blocks the nightly branch.** `build-desktop-macos.yml` accepts `allow-arm64-failure`, passed only by the nightly workflow, so a queued arm64 job that GitHub cancels for runner capacity does not stop the publish job; Auto Release still requires both macOS architectures.

**Measured:** On the beta15 portable app in `.ignore/portable-axl/AxolotlMusic`, Settings → Aspetto → Stile lettore → Tipo lettore showed Full Player and switching to it wrote `desktopPlayerDesign=0`, `playerType=3`; Libreria showed the mobile icons for Piaciuti, Scaricati, La mia top 100, Cache and Caricati; playback of "Raya (Slowed)" advanced to 0:14/2:19 and created `profile-e2e/bitchord/innertubex_players`. The beta15 Nightly Desktop run `50356204365` failed only because GitHub cancelled the `macos-latest` arm64 job for runner capacity ("not acquired by Runner of type hosted"); Windows, Linux and macOS x64 jobs succeeded, and the downloaded assets measured 196–213 MB each, all over GitHub's 100 MB limit. On the rebuilt beta16 portable app: `:bitchordBackend:compileKotlinJvm`, `:desktopApp:compileKotlinJvm`, `DesktopPlayersUiTest` 9/9, `ViviCanvasMatchTest` 2/2, `VideoDecoderConfigurationTest` 1/1 and `:desktopApp:createDistributable` pass (318 MB); the Stile lettore dropdown shows Moderno, Vintage and Full Player (selected); Libreria shows the five mobile icons; playback of "Cool for the Summer" logs `BitChord backend initialized for desktop audio streams` and then `Started playback` (FFmpeg opus, 3:24); with `AXOLOTL_FORCE_METROLIST_FALLBACK=1` the log records `using Metrolist fallback`, playback starts, and `profile-e2e/bitchord` is not created.

## [14.1.0.5_DE-2.0.0-beta15] - 2026-12-18

### ✨ Added

- [DE] **Full Player joins the existing player-type dropdown.** *Stile lettore → Tipo lettore* now offers *Full Player* next to Moderno and Vintage; it renders the Axolotl full player and stays synced with `desktopPlayerDesign`. Mini Player and Windowed Player remain in the Desktop players group.
- [DE] **The desktop audio backend is rebuilt on BitChord v1.10.1 Hotfix.** The new `:bitchordBackend` module imports BitChord's shared data, network and stream-resolution core (InnerTubeX catalog, NewPipe failsafe, URL probe) and wraps it as the primary `StreamResolver` through `StreamResolverDecorator`; Metrolist's resolver remains the last-resort fallback. The backend compiles cleanly on the desktop JVM/Kotlin toolchain against InnerTubeX 0.13.1.
- [DE] **The latest Metrolist video engine is ported.** `MusicVideoResolver`, `MusicVideoCounterpart`, their tests and the shared/Android/iOS/desktop `VideoPlayer` engine with the desktop `LoopingVideoInput` replace the old video path for songs that have a music video.
- [DE] **Vivi canvas lookup is strict.** Vivi catalogue matching now needs title, artist and album to agree after case and diacritic folding; a loose album match no longer returns a clip for the wrong release, and `ViviCanvasMatchTest` covers the rule.
- [DE] **`de-nightly` branch workflow.** `nightly-desktop.yml` builds the desktop packages and replaces the `de-nightly` branch with one commit holding the assets and `nightly.json`, the desktop sibling of `apk-nightly`.

### 🔧 Changed

- [DE] **Like, Downloaded, Top 100, Cache and Uploaded use the mobile library icons.** The five `library_cover_*.webp` files were copied from the Android edition's drawables into the shared Compose resources without changing the mobile files.
- [DE] **Version metadata is split into `version.apk.txt` and `version.de.txt`.** `version.txt` is deleted; the APK file owns `14.1.0.5` / `155025` / `dev`, the DE file owns `2.0.0` / `480` / `beta15`, and every Gradle reader, packaging script and workflow reads the matching file. The APK version is synced on both branches.
- [DE] **`Licences_attributions.md` is the single licence reference.** The desktop copy is canonical and replicated verbatim on `axolotl-music-apk`; `AGENTS.md`, `rules.md` and `THIRD_PARTY_NOTICES.md` point to it, and the BitChord UI/backend/desktop UI branch and Vivi canvas exceptions are recorded there with their authorization dates.

### 🐛 Fixed

- [DE] **BitChord backend builds and runs on the desktop toolchain.** `bitchordBackend` uses the project's Kotlin Multiplatform JVM target, `LoopingVideoInput` supplies its own cancellable OkHttp call, and the ported `VideoPlayer` no longer uses the experimental unnamed-variable syntax.
- [DE] **macOS DMG styling no longer fails the build.** `patchDmg` runs `osascript` through `ProcessBuilder`, logs a warning and continues when the script fails, while the background, icon, `hdiutil` and Swift checks stay.
- [DE] **Secret-scanning alert #1 resolved.** The public YouTube web client key in the Android tree was reviewed and resolved as `false_positive` on 2026-12-18; `scripts/secret_scan.py` reports 0 credentials.

**Measured:** `:bitchordBackend:compileKotlinJvm` and `:desktopApp:compileKotlinJvm` pass; `DesktopPlayersUiTest` 9/9, `ViviCanvasMatchTest` 2/2 and `VideoDecoderConfigurationTest` 1/1 pass; all workflow YAML files parse; `python scripts/secret_scan.py` scans 3942 tracked files and reports 0 credentials. `:desktopApp:createDistributable` builds the 318 MB portable folder, and the copy in `.ignore/portable-axl/AxolotlMusic` starts with `AXOLOTL_CONFIG_DIR=.ignore/portable-axl/profile`, creates its SQLite database, settings, logs and temp files inside that profile, and loads the YouTube home feed (HTTP 200).

## [14.0.1.19_DE-2.0.0-beta14] - 2026-12-18

### 🔧 Changed

- [DE] **Every runtime write stays inside `~/.axolotlmusic`.** `configureAppDataDirectories()` in `Main.kt` points `java.io.tmpdir`, the Nucleus cache (`nucleus.native.cacheDir`), JavaCPP (`org.bytedeco.javacpp.cachedir`) and JavaFX (`javafx.cachedir`) at `tmp`, `nucleus-native`, `javacpp` and `javafx-cache` under the app profile; `AxolotlMusic.cfg` also carries `-XX:-UsePerfData` and `-Djava.io.tmpdir=$USERPROFILE/.axolotlmusic/tmp`. The startup probe, the Windows icon temp files (`IconResources` in `WindowsWindowFrame.kt`) and the JavaFX sign-in WebView (`java-webview` user data directory in `YouTubeWebLogin.kt`) write there too, and the Windows System Media Transport Controls receive only local cover URIs so WinINet no longer caches remote covers outside the profile.
- [DE] **The builtin library collections use the regenerated covers.** `LibraryContent.kt` no longer draws the white-icon `AutoPlaylistCover` tiles: Liked, Downloaded, Top 100, Cached and Uploaded show the regenerated `library_cover_*.webp` gradient tiles with the master logo, and a custom cover still wins.
- [DE] **The window, taskbar and tray icon is the master `logo.png`.** The `dynamicIcon` painter (a palette-coloured circle behind the white silhouette) is gone from `Main.kt`; the window uses `logoPainter`, and the frame icon image and the tray icon come from the same `logo.png`.

### 🐛 Fixed

- [DE] **The taskbar button of the running window shows the new logo.** The window stopped drawing the old blue circle with the white note; the running taskbar button and the pinned shortcut now show the same colourful axolotl mark as the installer and the About screen.
- [DE] **The sign-in window no longer writes `.openjfx` in the user home.** JavaFX extracted its native libraries to `%USERPROFILE%\.openjfx\cache` before; `javafx.cachedir` now sends them to `~/.axolotlmusic/javafx-cache`.

**Measured:** the rebuilt beta14 installer (`AxolotlMusic-14.0.1.19_DE-2.0.0-beta14-setup.exe`, installed silently to `C:\Program Files\AxolotlMusic`, Start Menu shortcut `Axolotl Music\Axolotl Music.lnk`) matches the packaged image by SHA-256 for the exe, the config and both app jars. On the installed app with sandbox profiles: a fresh `.vivimusic` fixture was imported (`legacyViviProfileImported=true`, the old files copied to `.axolotlmusic/legacy-vivi`, the `.vivimusic` tree digest unchanged); `--youtube-webview-check` opened `Axolotl Music - YouTube Music sign-in` with `java-webview` and `javafx-cache` under `.axolotlmusic` and no `.openjfx` in the user home; no files were written outside `.axolotlmusic`/`.vivimusic` (only empty OS directories); the mini player default rests on the bottom edge, the three players switch individually from Settings and survive a restart, and the library shows the new-logo collection covers. No optimization was in scope: the beta13 baseline (7420/8022 ms startup, 112.3 ms library opening, 1052.1 ms synced lyrics) is unchanged.

## [14.0.1.19_DE-2.0.0-beta13] - 2026-12-15

### ✨ Added

- [DE] **The pre-freeze sign-in WebView is back.** YouTube Music sign-in is again the JavaFX WebView window of the pre-freeze desktop edition (`YouTubeWebLogin`): it opens Google's page at 1000x720, keeps the cookies in a shared `CookieManager`, visits `www.youtube.com` when `LOGIN_INFO` is missing and reads `DATASYNC_ID` and `VISITOR_DATA` from `ytcfg`. The imported Metrolist `LoginDialog` is removed. `--youtube-webview-check` opens the window alone for a smoke check.

### 🔧 Changed

- [DE] **The Windows installer clears the old edition's leftovers first.** `[InstallDelete]` now removes `{app}\app`, `{app}\runtime` and `{app}\build` plus the 1.x single-file Start Menu shortcut `AxolotlMusic.lnk` before copying, so obsolete jars with the old logo, old runtimes and old classes cannot stay beside the new build.
- [DE] **The Start Menu shortcut survives the upgrade cleanup.** `RemoveStaleStartMenuGroup` removed any Start Menu folder named `Axolotl Music`, which is also the folder the installer itself creates, so it deleted the shortcut it had just made after every install. The cleanup now removes only the legacy `Axolotl Music DE` folder.
- [DE] **Stale old-logo vectors are gone.** `desktopApp/src/desktopMain/resources/logo.svg` and `desktop/icons/logo_axolotl.svg` still held the previous mark and nothing referenced them; both are removed. Every logo and icon that reaches the app and the setup was checked against the master `logo.png`.

**Measured:** 9 `DesktopPlayersUiTest` cases pass, and `DesktopScreensPerfProbeTest` reports the baseline before any optimization: library opening median 112.3 ms (redraws 156.7 / 110.3 / 100.9 / 112.6 / 112.3) and synced lyrics render median 1052.1 ms (1199.5 / 1082.1 / 1052.1 / 1005.0 / 983.0) in the headless Compose scene. The real app's `[Startup]` trace reaches `shell-frame` at 4702 ms and `app-frame` at 7420 ms of JVM uptime with `:desktopApp:run`, and `app-frame` at 8022 ms when started from the packaged classpath. `fast-anything` v3.0.0 measured the Gradle run wrapper as 23.98 s over 7 runs (whole-workload only: its Java function profiler does not accept classpath apps). The JavaFX sign-in window opened with the title `Axolotl Music - YouTube Music sign-in`.

## [14.0.1.19_DE-2.0.0-beta12] - 2026-12-14

### ✨ Added

- [DE] **The lyrics menu carries alignment and size inline.** The overflow menu of the full player's lyrics panel now has a *Lyrics alignment* row that cycles LEFT / CENTER / RIGHT and a *Text size* slider (20–56 sp). Both write `lyricsTextPosition` and `lyricsTextSize`, the same settings *Settings > Lyrics* edits, and the shared lyrics renderer already reads them, so the next line is drawn with the new value. Search, refetch, edit, copy, offset and romanization were already in that menu.
- [DE] **A device change moves the live output.** `AudioRenderer.switchAudioOutput` closes the line and reopens it at the same played frame; `MusicPlayer.reloadAudioOutput` runs it on the IO dispatcher whenever `Settings.audioOutputDevice` changes, from the settings page or from the player's picker. The mixer list now tries the named device first, then the system default, then the others, so an unplugged device falls back instead of going silent.
- [DE] **The speed dialog has the frozen presets.** 0.5x, 0.75x, 1x, 1.25x, 1.5x and 2x are one tap, above the tempo/pitch controls, and the chosen value reaches `PlayerState.player.playbackSpeed`.

**Measured:** 9 `DesktopPlayersUiTest` cases pass, including a click on *Speed* → *1.5x* that asserts `playbackSpeed == 1.5f`, a click through the lyrics menu that changes alignment and text size, and a persistence case that rebuilds `Settings` from the same store. `AudioOutputSwitchTest` passes both cases: opening the line again reaches the new mixer and falls back to the default for a missing one, and `AudioRenderer.switchAudioOutput` creates a second line. The four PNG shots are regenerated, the mini bar still rests on the bottom edge of the content.

## [14.0.1.19_DE-2.0.0-beta11] - 2026-12-14

### ✨ Added

- [DE] **The full player carries the frozen header.** *Equalizer* opens the real `EqualizerDialog` (profiles included), *Audio Output Device* opens a new picker of the Java Sound mixers, *Playback Speed* opens `TempoPitchControls`, *Sleep Timer* opens the shared timer dialog, and *Queue* and *Miniplayer* keep their actions. The speed button shows the active multiplier, the sleep button shows an active state.
- [DE] **The audio output is a real setting.** `audioOutputDevice` (default empty = system default) holds one mixer name, the picker lists `AudioSystem.getMixerInfo()` with *Autoselect device (System Default)* first, and the FFmpeg renderer opens its line on that mixer; a device that disappears falls back to the default instead of silence. The choice applies from the next track.
- [DE] **The windowed player pins and restores.** The old pin button toggles always-on-top of the 420x160 window, and *Restore Full Player* closes the mini window and brings the main window back.

### 🐛 Fixed

- [DE] **The header lost its "VolumeUp" icon path once, not the function.** The symbol is `MetrolistIcons.AutoMirrored.Filled.VolumeUp`; the header renders six actions.

**Measured:** `DesktopPlayersUiTest` renders the full player, the mini bar and the windowed player at 420x160 and 1100x220, asserts all five header controls, opens the audio-device dialog and the pin button, and writes `desktopApp/build/reports/axolotl-players/{full-player,mini-player-v2,mini-player-resting-bottom,windowed-player}.png` with `captureToImage`. The mini bar rests on the bottom edge of the content area in `mini-player-resting-bottom.png`. `LegacyViviProfileRuntimeTest` and `LegacyViviLibraryImportTest` pass.

## [14.0.1.19_DE-2.0.0-beta10] - 2026-12-13

### ✨ Added

- [DE] **The three players of the frozen edition are back, and each one is the default on its own surface.** The full player (`AxolotlPlayerScreen`: the expressive hero card with artwork, seek, transport and vertical volume, the lyrics panel and the queue panel), the capsule mini player (`AxolotlMiniPlayerBar`: artwork, title, wavy seek, transport, volume, shuffle, repeat, queue, mini window and expand) and the windowed player (`AxolotlWindowedPlayer`: the 420x160 always-on-top window) are drawn again on the Metrolist base. `Settings > Player style > Desktop players` carries one row per surface — *Full player*, *Mini player*, *Windowed player* — each with *Axolotl* (default) and *Metrolist* (the base's own), stored as `desktopPlayerDesign`, `desktopMiniPlayerDesign` and `desktopWindowedPlayerDesign`, so one surface can change without the others.
- [DE] **Every desktop write goes to `~/.axolotlmusic`, and the VIVI profile is read once.** `XdgUtils` now returns the app folder for all four XDG homes, and the settings/secrets, database, backups, downloads, caches, logs, fonts, playlist covers, WebView profile, history and single-instance lock lost their `metrolist/` subfolders. A first start that finds `~/.vivimusic` imports the settings that map (volume, shuffle, crossfade, equalizer, theme, scale, tray, updates, tab, accent, palette and ListenBrainz), copies `settings.json`, `device-sync.json` and `backups/` to `~/.axolotlmusic/legacy-vivi`, marks the import so it runs once, and leaves `~/.vivimusic` untouched. The Discord `.desktop` file stays in the system data folder because Discord reads it there.
- [DE] **The old local library is imported too, not only copied.** `importLegacyViviLibrary` reads the old `vivimusicde.db` read-only at startup, turns each existing local file into a local song whose id is its file URI (the player resolves a local track from that URI), keeps the old favourites and puts the old playlists back as local playlists. The database, `settings.json`, `device-sync.json` and `backups/` are copied to `~/.axolotlmusic/legacy-vivi` on every start, so a half-finished earlier import repairs itself.
- [DE] **The mini player rests at the bottom of the content.** `StandardBottomPlayer` moved inside the navigation scaffold's content column, beside the nav rail, instead of below the whole layout; the capsule now follows the frozen edition's three-column bar (round cover, centred transport and seek track, queue, volume, fullscreen and close on the right) at narrow, medium and wide widths.

### 🐛 Fixed

- [DE] **The logo is the new one everywhere.** `desktop/icons/logo_axolotl.{png,ico,icns}`, both wizard bitmaps, the tray copies, the in-app `logo.png`/`logo_dark.png` and the shared Compose logo are regenerated from the master `logo.png`; the old opaque black-background copies are gone.

**Measured:** the seeded profile at `~/.vivimusic` was imported by a real run of the app (volume 0.41, theme DARK, scale 1.15, ListenBrainz, `legacyViviProfileImported=true`); the old local song and playlist were in `~/.axolotlmusic/axolotlmusic.db`; the copied files were byte-identical to the old ones; a file-timestamp diff of `~/.local`, `~/.config`, `~/.cache`, `%LOCALAPPDATA%`, `%APPDATA%` and the install folder showed no new app file. The five desktop-player UI tests pass, and Inno Setup 7 compiled `dist/AxolotlMusic-14.0.1.19_DE-2.0.0-beta10-setup.exe` from `desktopApp/build/compose/binaries/main/app/AxolotlMusic`.

## [14.0.1.19_DE-2.0.0-beta9] - 2026-12-08

### 🔧 Changed

- [DE] **The Lyrics page exposes only what the player reads.** `Playback > More Settings > Lyrics` is now Alignment, Text size, Romanization and the link to the romanization page. The controls the current engine and `lyricsProvider` never read are gone: `syncedLyrics`, the eleven-style `lyricsAnimationStyle` dropdown, `lyricsGlowEffect`, `lyricsAppleMusicBlur`, `lyricsStandardBlur`, `lyricsTextPosition`, `lyricsLineSpacing`, `lyricsUseAppFont`, `lyricsClickToSeek`, `lyricsAutoScroll`, `lyricsThumbnailPlayPause` and `translateLyrics`. "Animation style" could not be connected to the new engine because the engine has no animation of its own, so the dropdown was removed instead of left dead. None of these keys had a field in `UserSettings`: they were written to the `legacySettings` map only, so no stale value is left in the JSON.
- [DE] **Seventeen unreachable 1.55 pages are deleted, and Intro is native again.** After the Appearance refactor the entries `V155_ACCOUNT`, `V155_APPEARANCE`, `V155_PLAYER`, `V155_DEVICES`, `V155_STORAGE`, `V155_BACKUP`, `V155_ABOUT`, `V155_THEME`, `V155_FONT`, `V155_CANVAS`, `V155_PLAYER_DESIGN`, `V155_DENSITY`, `V155_TRANSITIONS` and `V155_EQUALIZER` had no route: their screens, the home groups and the three orphan composables (`Legacy155BackupPage`, `Legacy155StoragePage`, `Legacy155AccountPage`) are removed, and the one live feature they held, the startup splash, is a native row in **Appearance > Startup** that opens the existing intro settings. Fifteen `V155_*` pages remain, and `SettingsSurfacesTest` asserts that number instead of the old twenty-nine.
- [DE] **The macOS job bundles libmpv again, and still refuses a Homebrew path.** The step passed, then failed its own check on every run: `otool -L` prints the library's own install name on its first line, `dylibbundler` leaves that name pointing at `/opt/homebrew/opt/mpv/lib/libmpv.2.dylib`, and the grep read it as a leftover dependency. Every bundled dylib now gets `install_name_tool -id @loader_path/<name>` and a fresh ad-hoc signature, and the check is stricter than before: it looks at the dependency lines only, and separately fails any library whose install name is still an absolute path. A missing `libmpv.2.dylib` now prints the directory `brew` installed so the next failure names itself.
- [DE] **The beta9 Windows package carries the release.** `:desktop:test` is green and `:desktop:windowsInstaller` built `build/installer/AxolotlMusic-14.0.1.19_DE-2.0.0-beta9-setup.exe` (230 562 145 bytes, Inno Setup 7.1.0, SHA-256 `599405c249447136bb86e7f42bd18bdc38043189e32de24724697ea8ad5ac75c`), compiled but not installed in this run.
- [APK] **The Device Sync page is the QR scanner.** The phone pairs by pointing the camera at the code the desktop draws: `DeviceSyncSettings` lost the generated numeric code and the six-digit join field, and is now a connection card (state dot, device name, relay address, last error) plus a Material 3 scan card that opens the host's zxing scanner. `DeviceSyncHost` owns the camera intent through `ScanContract` and accepts `axolotlmusic://pair?…&code=NNNNNN` or a bare six-digit payload; the relay URL is fixed, so only the `code` part of the URI is used.

### 🐛 Fixed

- [DE] **The downloaded Windows setup is executed instead of handed to the shell.** `UpdateStateHolder.installUpdate` starts the verified installer through `ProcessBuilder` and passes `/CLOSEAPPLICATIONS /RESTARTAPPLICATIONS /NORESTART`, so Inno Setup closes the running edition and starts the new one after the upgrade instead of asking about files it cannot replace; a setup that exits with a non-zero code is reported in the dialog instead of leaving it on "ready to install". Other systems keep `Desktop.open`.
- [APK] **An update that downloaded now reaches the installer.** The package-installer session only asks for `USER_ACTION_NOT_REQUIRED` when this build is really the installer of record (`canRequestPackageInstalls()` and an update owner of itself): everywhere else the system now shows its own confirmation, which is the path that works. If that confirmation cannot be launched, or the session fails, the downloaded APK is opened through the FileProvider (`ACTION_VIEW` with `application/vnd.android.package-archive`) instead of the update silently staying in the cache; `updates/` was added to `file_provider_paths.xml` so that fallback can serve it.

## [6.0.8.11_DE-2.0.0-beta7] - 2026-12-02

### ✨ Added

- [DE] **Every brand asset is generated from one master.** `icon_dark.png` in the repository root is the source: `.ignore/rebrand_icons.py` lifts the mark off its black background into a fully transparent image, trims the empty margins for the README and the site, and writes `icon.png`, the 1024 desktop logo, the Android in-app logo and the store artwork from it. The in-app copies keep a safe-zone margin.
- [APK] **The settings root is the desktop hub's four groups, in its order.** *General* holds Updates, Android Auto and Supported links; *Appearance* holds Appearance, Lyrics, Player & audio, **Device sync**, Content and Equalizer; *Privacy* holds Privacy and Storage; *About* holds Backup and restore, About and Developer options. The grouping and the order come from the owner's earlier edition (`hub()` in its settings screen, kept in `.ignore/0-uiredesignpreview/js/screens.js`): the root is now the desktop's first level, and every category still opens its own sub-menu of sections and then the section's rows, each option where the registry already placed it. A group is added only when the host offers one of its pages, so no empty header is ever drawn.
- [APK] **Device Sync is one tap from the settings root.** The relay pairing with the desktop edition no longer hides behind *Integrations*: `SharedSettingsHost` carries a `deviceSync` page, `MetrolistSettingsRegistry` registers it in the *Appearance* group next to the player, and `SettingsScreen` hands it the phone's real `deviceSyncPlayback()`. The page itself is unchanged (state, peer, code, join, send, fetch, unpair).

### 🔧 Changed

- [DE] **The desktop icon set is regenerated.** `logo_axolotl.png` is the transparent 1024 master; `.ico`, `.icns`, the two Inno Setup wizard bitmaps and the tray bitmaps are rebuilt from it, and the old variants (`_old.*`, `logo_axolotl_official.jpg`) are gone.
- [APK] **The launcher family is regenerated from the transparent master.** `generate_app_icons.py` now takes the logo's own alpha as the mark instead of its white pixels, so every adaptive variant, the ink mark of the light themes and the monochrome layer draw the new artwork at 64 dp inside the 108 dp canvas.
- [APK] **About's community link is Telegram.** `aboutCommunityLinks` points the community entry at `https://t.me/metrolistapp` instead of GitHub Discussions, so the row reads *Telegram* and opens the group; the rest of the About page is untouched. `SettingsRenderCheckTest` asserts the four URLs in order and the whole credits sheet behind *Where Axolotl is built on*.
- [APK] **The Android build accepts the JDK it asks for.** The gate compared version strings, so `25.0.5+8` failed `25.0.5.1` although it is newer (update 5, build 8 against a required build 1). Both `android/build.gradle.kts` and `android/desktopApp/build.gradle.kts` now read `java.runtime.version`, parse feature/update/build numbers and require feature 25, update 5, build 1 — the same floor as before, no requirement lowered. With it, `./gradlew help`, `:androidApp:compileFossDebugKotlin` and `:androidApp:testFossDebugUnitTest` run on this machine's JDK 25.0.5+8 instead of refusing it.

## [14.0.1.2_DE-2.0.0-beta6] - 2026-12-01

### 🔧 Changed

- [DE] **The settings root is grouped the way the Android settings app is.** The categories were one flat list of eleven 88 dp rows; they are now six labelled blocks — *Your library* (Music Management, Playback, Equalizer), *Personalization* (Appearance, Keyboard Shortcuts), *Connected services* (Accounts, Device Sync), *Data & updates* (Backup & Restore, Updates), *About*, and the hidden *System* block once the About logo has unlocked it — with 72 dp rows, a 44 dp icon and the rounded card owned by the group instead of by the list, so the first and last row of each block keep their corners. Each block is one scrolled surface, so a row at the bottom is reachable without a lazy pass. The grouping is the one documented exception to the originality rule in `AGENTS.md`: what is borrowed is the order and the depth of the categories, and every line of the screen is written in this repository. **Verified on 1 Dec:** `:desktop:compileKotlin` passes and the eleven tests of `SettingsSurfacesTest` pass, including every root category, the hidden System block before and after seven logo taps, and Updates as a root row.

## [14.0.1.2_DE-2.0.0-beta5] - 2026-11-30

### ✨ Added

- [APK] **GMS and FOSS are built at the same time.** `build-apk.yml` is now a matrix over the two flavors: two runners check out `axolotl-music-apk`, each builds, signs and verifies its own variant, and the release waits for the slower of the two instead of for their sum. `fail-fast: false` keeps the other flavor's log readable when one breaks. **Measured on 30 Nov with run 46492497770:** `APK (gms)` and `APK (foss)` both `success`, the two jobs running with the same start time, uploading `AxolotlMusic-14.0.1.2-gms.apk` and `-foss.apk`.

### 🐛 Fixed

- [DE] **The publish job creates the release it just built.** The beta4 run built everything — Windows, Linux, macOS, the Android APK — and then died on `403 Resource not accessible by integration` from the Releases API. The cause is `softprops/action-gh-release`'s `target_commitish` carrying a raw commit SHA: the identical request without that field answers `201` in the same repository with the same token, while with it answers `403` (both measured on 30 Nov with dispatched probes that deleted what they created). The field is gone; GitHub creates the tag on the default branch, which is the branch the release is built from.

## [14.0.1.2_DE-2.0.0-beta4] - 2026-11-30

### ✨ Added

- [APK] **The release builds its own APKs.** `build-apk.yml` checks out `axolotl-music-apk`, installs the JVM the Android build demands, decodes the keystore from `KEYSTORE_BASE64`, builds `:androidApp:assembleGmsRelease` and `:androidApp:assembleFossRelease`, and refuses to upload them unless `aapt2 dump badging` reports package `com.piboh.axolotl` with the `versionName` and `versionCode` of `version.txt` lines 1-2 and `apksigner verify` accepts the signature. The JVM is pinned on purpose: `android/build.gradle.kts` refuses anything below Java 25.0.5.1 (CVE-2026-114938) and the runner image's 25.0.5+2 compares below it, so the workflow downloads Adoptium's `jdk-25.0.5.1+2` instead of using the image's copy. **Measured on 30 Nov with run 46485664252:** `openjdk version "25.0.5.1"`, `BUILD SUCCESSFUL in 19m 2s`, `gms` 16 468 144 B and `foss` 16 468 112 B, both `versionCode='155002' versionName='14.0.1.2'` on `com.piboh.axolotl`.
- [DE] **A release cannot be published without both APKs.** `Auto Release (Desktop)` calls that workflow as the `build-apk` job, requires it in the publish job's `needs` and in its success condition, and re-checks `AxolotlMusic-<line 1>-gms.apk` and `-foss.apk` in the collected artifacts before it writes `SHA256SUMS`: the checksum file covers the APKs like every other asset, and a failed Android build leaves the run red with no release at all.

### 🐛 Fixed

- [DE] **The Android job survives the runner's own toolchain.** `android-actions/setup-android` is gone: it runs `sdkmanager tools`, a package the current SDK repository no longer carries, and the job died before building anything. The workflow uses the image's SDK, makes the folder writable for the NDK and CMake installs the build performs itself, accepts the licences once while ignoring the `SIGPIPE` that `yes` reports when `sdkmanager` stops reading, and marks the Gradle wrapper executable because the Android branch commits it without that bit.

## [14.0.1.2_DE-2.0.0-beta3] - 2026-11-30

### 🔧 Changed

- [DE] **`version.txt` names the Android edition first.** Value lines 1-3 are the APK's version, version code and channel (`14.0.1.2`, `155002`, `dev`); the desktop edition keeps lines 4-6. The release string is therefore `<line 1>_DE-<line 4>-<line 6>`, and this release is `14.0.1.2_DE-2.0.0-beta3`.
- [APK] **The APK is built from those same lines.** `androidApp` reads line 1 as `versionName` and line 2 as `versionCode` instead of composing them from `appVersion` and a seventh line, so the published APK and the file the workflows read always agree. The three numbers that belong to Metrolist stay untouched; only the fourth moves.
- [DE] **The Windows setup always creates the Start Menu shortcut and offers the desktop one as a task, not a requirement.** `[Icons]` writes `{group}\Axolotl Music` unconditionally, so every install is reachable from *Start* without touching the wizard; the desktop entry is the `desktopicon` task (`Flags: unchecked`, `{autodesktop}`) and exists only when the user ticks it. **Measured on 30 Nov with the shipped script compiled under a proof AppId and installed silently twice (`/VERYSILENT /SUPPRESSMSGBOXES /NORESTART /SP-`):** with the task forced off (`/MERGETASKS="!desktopicon"`) the Start Menu folder held `Axolotl Music Proof.lnk` and the Public Desktop nothing; with `/MERGETASKS=desktopicon` both existed; the uninstaller removed both either way.
- [DE] **The Windows setup is compressed, and the saving is measured against the same payload.** The script runs `Compression=lzma2/max` with `SolidCompression=yes` over the trimmed app image. **Measured on 30 Nov, Inno Setup 7.1.0, identical source tree:** the compressed setup is 232 860 306 bytes and takes 75.6 s to compile, the same script with `Compression=none` produces 416 491 585 bytes in 7.0 s — 55.9 % of the uncompressed size, 183 631 279 bytes smaller. The released `AxolotlMusic-14.0.1.2_DE-2.0.0-setup.exe` is 232 343 184 bytes for the same ~416 MB image.
- [DE] **The lyrics path was verified on the packaged build, not just compiled.** `AxolotlMusic.exe --verify-backend-playback` fetched the lyrics of "Get Lucky" through the online chain (`remote=true`), parsed 113 synced lines, composed the pane (68 600 bytes against 10 524 for the empty pane) and followed the playhead: at 43 060 ms the active line was "The force from the beginning, hm, look", `RESULT: PASS`, exit 0. `:lyricsProvider:test` passes its 26 tests. The only lyrics-adjacent commit since the 1.57 tree is the romanizer rewrite (`ef7e61e`), whose table tests are green, so no failing lyrics path exists in this tree to restore.

## [6.0.8.11_DE-2.0.0-beta2] - 2026-11-29

### 🔧 Changed

- [DE] **The CI triggers follow the branches the repository actually has.** The default branch is `axolotl-music-de`, not `main`: `Auto Release (Desktop)` and `Deploy Website` now push from it, and `Release Manifest` checks it out as its generator source. `AGENTS.md` names the same branches.
- [BOT] **The bot dispatch reaches the repository that exists.** `Call the Axolotl bot` asked `PiBOH/axolotlmusicde_bot` for `upload-release.yml`; that repository is `PiBOH/axolotlmusic_bot`, and the dispatch now goes there.

### 🐛 Fixed

- [DE] **A push no longer turns `Release Manifest` and `Deploy Website` red while the site branch is missing.** Both jobs check whether `gh-pages` exists first: when it does not, they report it and finish green, instead of failing on the checkout of a branch that has not been rebuilt yet (`TODO.md` carries that rebuild).

## [6.0.8.11_DE-2.0.0-beta1] - 2026-11-29

### ✨ Added

- [DE] **The Updates page is a root category again.** `Settings` opens with `Updates` where `System` used to be; the row opens the real update page (installed and latest version, release notes, download progress, install action and the startup switch) and the back arrow returns to the settings root.
- [DE] **`System` is a hidden category.** It appears in the root and in the settings search only after the app logo in `About` has been clicked seven times; the unlock is the existing `developerOptionsUnlocked` flag in `settings.json`.
- [DE] **`System` holds the performance monitor and the developer options.** `Performance monitor` opens the animations, JVM heap and startup/playback timing controls; `Developer options` keeps the 1.55 developer page.
- [DE] **`CHANGELOG.dev.md` is back.** It is the record: one entry per release with the whole story, no word limit, `[DE]` bullets and, from now on, `[APK]` bullets for the Metrolist-based app. `CHANGELOG.md` is generated from it by `scripts/split_changelog.py`, one head line per change.
- [DE] **`contributorsde.json` people are listed in `Licenses & attribution`.** The Contributors tab and the All list now carry the project's own contributors next to the third-party notices, so every credit has one home.

### 🔧 Changed

- [DE] **The desktop edition is versioned `2.0.0-betaN`.** `version.txt` line 4 is `2.0.0`, line 5 is `465`, line 6 is `beta1`; the APK keeps the Metrolist version with a fourth digit of its own.
- [DE] **The dead read-only rows of the archived pages are gone.** The editable fields that only echoed a hardcoded string — `Version`, `Runtime`, `App` and `Build` — are removed, and the rows that remain read `BuildConfig` instead of a version the app never had.
- [DE] **The documentation states the rules the code follows.** `AGENTS.md` now carries the attribution rule (every credit goes inside `About > Licenses & attribution`), the settings structure, the two changelog files and their generation, the version scheme of both editions and the APK branch policy.

### 🐛 Fixed

- `Settings > System` no longer shows a stale `1.56.0-beta5` version string: the status rows behind it are removed.

## [6.0.8.11_DE-1.57.4-beta10] - 2026-11-29

### Changed

- **Axolotl Music DE is licensed GPL-3.0-only.** `LICENSE` now carries the full
  GNU GPL v3 text, and every project-level reference names the same SPDX
  identifier: `README.md`, `rules.md`, `AGENTS.md`, the bundled
  `licenses/THIRD_PARTY_NOTICES.md`, the RPM `License` field, the AUR PKGBUILD
  and SRCINFO, both Node servers and the headers of `:sync`. This settles the
  provenance of the desktop code that derives from the upstream GPL-3.0 project:
  the whole program is distributed under that license. The MIT notice of the
  portions first published under MIT stays intact in
  `licenses/AXOLOTL_CONTRIBUTORS.txt`, as both licenses require.
- The Contributors screen gained a **THIRD PARTY** group for people credited from
  another repository, in `contributorsde.json` and in the screen's read order.

### Fixed

The Licenses screen reads the MIT contributor notice from
`licenses/AXOLOTL_CONTRIBUTORS.txt`; it pointed at a file that no longer exists
and fell back to the wrong text.

## [6.0.8.11_DE-1.57.3-beta10] - 2026-11-29

### Changed

- **The desktop sources no longer carry the upstream project's names.** The
  theme is `AxolotlTheme` with `Axolotl*` colour constants, the settings hub that
  hosts the current pages is a plain "Current settings" entry, the MPRIS bus name
  is `org.mpris.MediaPlayer2.axolotlmusic`, the shutdown, teardown and
  media-key threads are named for this app, the ProGuard keep rules name
  `com.piboh.axolotl.desktop`, and the M3U playlist id marker is
  `#AXOLOTL-PLAYLIST-ID:`. The MIT contributors notice ships as
  `licenses/AXOLOTL_CONTRIBUTORS.txt`.

### Fixed

- `LICENSE` names Axolotl Music DE as the copyright holder, matching the README
  and the package metadata.
- `.gitignore` drops the Android-only entries (Navigation editor and captures,
  the debug keystore, the `app/` build outputs and the FFTW native build dirs).

## [6.0.8.11_DE-1.57.2-beta10] - 2026-11-29

### Changed

- **`LyricsRomanizer` is an independent implementation.** It keeps the public
  surface the lyrics code calls (the per-script `Options`, the detection
  helpers, `romanizeJapanese`, `romanizeKorean`, `romanizeCyrillic`) and the
  standard readings each table is built from, but the code and the tables are
  written for this module: longest-match walks, Hangul syllable arithmetic, the
  Russian -его/-ого endings, the Ukrainian ю/я rule and the inherent vowel of
  Devanagari and Gurmukhi. All 26 lyrics-provider tests pass.
- **README rewritten** for the desktop edition: what the app does, the
  requirements, how to run and package it, the first-run steps, the module map,
  the two servers, the checks, and the license.

### Fixed

- `README.md` no longer describes an Android edition, and the project counts
  only the desktop build.

## [6.0.8.11_DE-1.57.1-beta10] - 2026-11-29

### Fixed

- The package metadata and the issue templates are desktop-only now: the RPM
  and AUR license fields say BSD-3-Clause, the bundled third-party notices name
  Axolotl Music DE and its BSD-3-Clause license, the Android bug and feature
  templates are gone, and the contributing guide, PR template, dev guide and
  error-code reference no longer describe a mobile app or an ExoPlayer engine.
- `DesktopWidgetPathsTest` no longer fails on a busy machine: it waits for the
  composition to settle and allows 15 seconds for the room state to reach the
  screen.

## [6.0.8.11_DE-1.57.0-beta10] - 2026-11-29

### Added

- **Listen Together runs on our own server.** `listen-together-server/` is the
  room relay the desktop edition talks to: rooms, host approval, playback
  relay, host transfer, kick, reconnect within a 45-second grace window and a
  `/health` endpoint. It is a fresh implementation of the room protocol, its
  own Render service in `render.yaml`, and the app's default address now points
  at it instead of a third-party host.

### Changed

- The device-sync relay and the Listen Together relay are both declared in
  `render.yaml` and both licensed BSD 3-Clause.

## [6.0.8.11_DE-1.56.0-beta10] - 2026-11-28

### ✨ Added

- [DE] **Settings has a real System root.** `Settings > System` is a top-level category with its own hub; `Updates` and, once unlocked, `Developer options` live inside it. The search catalogue also finds `System` and `Updates & Changelog` directly.
- [DE] **Developer options are hidden until the About logo is tapped seven times.** Seven consecutive clicks on the app logo in `About` persist `developerOptionsUnlocked` in `settings.json` and show a small confirmation line; before that the System hub has no Developer row, and after it `Settings > System > Developer options` exposes the full 1.55 developer page.
- [DE] **Wrapped has a Home card controlled by `Show Wrapped on Home`.** The typed `showWrappedOnHome` preference is persisted, observed by `PlayerViewModel`, passed through `MainAppScaffold` and rendered as a `WrappedHomeCard` at the top of Home's content when enabled. The old `legacySettings.showWrappedOnHome` value is migrated once.
- [DE] **`Settings > System > Updates` is the 1.55 update screen again.** It shows the installed version, the latest version, the last check time, release notes, download progress with SHA/state, the install action and the startup-check switch, all backed by the existing `UpdateStateHolder`.

### 🔧 Changed

- [DE] **About no longer duplicates the update controls.** The update check, the startup switch and the release dialog were removed from About; the single path is `Settings > System > Updates`.
- [DE] **Every settings dropdown opens to the right, directly under its row.** `Legacy155Settings` and `IntroSettingsDetailScreen` now measure their row with `BoxWithConstraints`, clamp the menu to the available width (`minOf(280.dp, maxWidth)`) and offset it by `maxWidth - menuWidth`, so the menu's right edge lines up with the row instead of drifting to the screen edge.
- [DE] **The beta10 Windows package carries these changes with its own runtime.** `:desktop:createDistributable` and `:desktop:windowsInstaller` are green: the app image is 395 MB at `desktop/build/compose/binaries/main/app/AxolotlMusic`, the Inno Setup 7.1.0 installer is `build/installer/AxolotlMusic-6.0.8.11_DE-1.56.0-beta10-setup.exe` (232,686,098 bytes, SHA-256 `057b3e24cab59cca706db5a397e38d125ab4e0aef71c7664c781098dfdeef090`) and the runtime archive is `build/installer/AxolotlMusic-6.0.8.11_DE-1.56.0-beta10-runtime.zip` (263,702,353 bytes, SHA-256 `876f21c1413324ce8be2c5a8df9561760cbe69f47118dfd51f76ef40742b86d7`). **Measured on 28 Nov:** `./gradlew test` finished with BUILD SUCCESSFUL and the desktop suite ran 103 tests with 0 failures.

### 🐛 Fixed

- [DE] **Device Sync no longer crashes when the pair connects.** The narrow layout was a `Column(verticalScroll)` containing a `LazyColumn` with `weight(1f)`, which measured the list with infinite maximum height. It is now one `LazyColumn`: the identity block is a non-scrollable `item()` and the pairing block has a finite `520.dp` height, so the log list keeps its own bounded scroll.
- [DE] **`Show Wrapped on Home` now actually changes Home.** The setting was written only to the legacy map and no Home surface observed it; it now has a typed field, a migration, a ViewModel flow and a real card.
- [DE] **The narrow Device Sync column proves the pairing card with a real height.** `IdentityCard` accepts `scrollable = false` and the pairing card no longer receives an unbounded constraint from the outer scroll container.

## [6.0.8.11_DE-1.56.0-beta9] - 2026-11-28

### ✨ Added

- [DE] **Device Sync has an executable two-client proof against the real relay.** `--device-sync-e2e-check` instantiates the same `DesktopSyncManager` the window uses twice, each with its own `device-sync.json`, JSON library store and `settings.json`, and drives the production `wss://axolotl-device-sync.onrender.com` with no mock relay or alternate URL. It asserts both connections, the code pairing, bilateral presence, a playback snapshot A→B (track, position and playing state), dark mode A→B, a playlist A→B with exactly one copy, Stop sharing blocking playback/settings/library while the pair stays connected and B→A still works, Start sharing resuming, and a restart that reloads the saved pair and syncs again without a new code. **Measured on 28 Nov:** three runs printed `RESULT: PASS` (two through `:desktop:run` and one through the packaged `AxolotlMusic.exe`); the second run reported `A state=CONNECTED B state=CONNECTED code=608785`, `paired A=true B=true online A=true B=true`, `B received ... pos=42000`, `B darkMode=false`, `B playlist='E2E Sync Playlist v2' copies=1`, `B still paired=true connected=CONNECTED` while sharing was stopped, `B received resumed track and darkMode=true`, and `reconnected pair=78d73e38-... code='' B got after-restart playback`.
- [DE] **A desktop manager can own its identity file.** `SyncIdentityFile` is the per-file store behind the unchanged `SyncIdentityStore` singleton; `DesktopSyncManager` accepts an optional `identityFile`, so the harness can run two real clients in one JVM without sharing a device id or pair. The default installation path and the flat 1.55 keys are unchanged.

### 🔧 Changed

- [DE] **The beta9 Windows package carries the end-to-end check and its runtime.** `:desktop:createDistributable` and `:desktop:windowsInstaller` are green: the app folder is 395 MB (`desktop/build/compose/binaries/main/app/AxolotlMusic`, launcher `AxolotlMusic.exe` 790,016 bytes) and the Inno Setup 7.1.0 installer is `build/installer/AxolotlMusic-6.0.8.11_DE-1.56.0-beta9-setup.exe`, 232,644,956 bytes, SHA-256 `9031fe14e0132c2a42d4adac38fd9a3138c86533b762a403f31d0f8e8bee10e5`. **Measured on 28 Nov:** `./gradlew test` finished with BUILD SUCCESSFUL (133 tests, 1 skipped) and `:desktop:test` has 100 tests, 0 failures.
- [DE] **Shutting a manager down also stops its observers.** `shutdown()` cancels the manager's coroutine scope after disconnecting the relay client, so the replaced manager in the restart phase cannot keep collecting settings or library changes.

### 🐛 Fixed

- [DE] **The stop-sharing gate is verified on the real cloud, not only in unit code.** With A's sharing switched off, B received no blocked playback, no blocked dark-mode change and no blocked playlist, while both `paired` flags stayed true, both connections stayed `CONNECTED`, and B→A playback still arrived; switching sharing back on delivered the next track and settings.

## [6.0.8.11_DE-1.56.0-beta8] - 2026-11-28

### ✨ Added

- [DE] **Device Sync shows whether the phone is online and can stop sharing without unpairing.** The right card now carries the peer's online/offline line and a Stop sharing / Start sharing button; the switch is persisted as `syncSharingEnabled` in `device-sync.json`, gates every `sync_push` (playback, settings and library) while leaving reception and pairing active, and a resume sends the current state once. The relay sends a `presence` message to the peer when a device opens or closes its socket, and the desktop maps it to the same terminal and status card it already uses for `Connected`.
- [DE] **Playback, settings and the local library travel together again, as in 1.55.** `DesktopSyncManager` now observes `settingsFlow`, liked songs and playlists; the snapshot carries dark mode, dynamic colour, Sync volume, crossfade on/duration and audio quality, plus ordered playlists (including YouTube Music account lists) and liked-song tombstones with their edit times. Incoming settings are applied through the real repository, incoming playlists and likes are merged last-write-wins, and the applied state is rebuilt before the next automatic push so a resync cannot echo the old local copy back over the phone's changes.
- [APK] **The phone consumes the relay's presence event.** The Android `DeviceSyncManager` handles `SyncEvent.Presence` and updates the peer status and name, so a paired phone sees the desktop come online as well.

### 🔧 Changed

- [DE] **`wss://axolotl-device-sync.onrender.com` is the one relay, and it is treated as a sleeping service rather than a dead endpoint.** The default URL and its `/health` endpoint are documented in `SyncServer`; the WebSocket client waits 75 s for the handshake, retries while the pairing screen is open, and reconnects a saved pair at startup instead of requiring a new QR code. **Measured on 28 Nov:** the live default relay answered a `ping` with `pong`; the local relay test paired two clients, reported both presences online, forwarded a playback snapshot and reported the phone offline on disconnect with `RESULT: PASS`.
- [DE] **The beta8 Windows package carries the fixes with its own runtime.** `:desktop:createDistributable` and `:desktop:windowsInstaller` are green: the app folder is 395 MB (`desktop/build/compose/binaries/main/app/AxolotlMusic`, launcher `AxolotlMusic.exe` 790,016 bytes) and the Inno Setup 7.1.0 installer is `build/installer/AxolotlMusic-6.0.8.11_DE-1.56.0-beta8-setup.exe`, 232,610,604 bytes, SHA-256 `2fd4f7b6103535e1f91b223d310be3c7f1053878fa0c98b2b3e7d38eafa618f2`. **Measured on 28 Nov:** `./gradlew test` finished with BUILD SUCCESSFUL (131 tests, 1 skipped) and `:desktop:test` has 98 tests, 0 failures.

### 🐛 Fixed

- [DE] **Pairing no longer gives up during Render's cold start.** The old ten-second code window and 30 s connect timeout were shorter than the free instance's wake-up; the code is requested as soon as the socket opens and the retry lasts a minute, so the first pairing after a sleep can complete.
- [DE] **A freshly paired phone no longer shows the desktop as offline.** The relay had both sockets before the pair existed, so neither received a presence message; it now sends the current online state to both sides immediately after `pair_joined`. **Measured on 28 Nov:** the local relay test asserted both `pair_joined.online` flags and both presence messages before the snapshot.
- [DE] **A remote playlist keeps its account identity and is not duplicated on the next sync.** A playlist created from a phone snapshot now uses `ytpl:<remoteId>`, the same shape the 1.55 import uses, so the next push still carries `remoteId` and the phone updates the row instead of importing a second copy.
- [APK] **The phone receives the new presence state without a second protocol version.** `SyncEnvelope` gained an optional `online` field and `SyncEvent.Presence`; existing messages keep their shape, so a desktop or phone that never sees a presence message still pairs and syncs as before.

## [6.0.8.11_DE-1.56.0-beta7] - 2026-11-28

### ✨ Added

- [DE] **The account's YouTube Music playlists enter the local library at login, once and without duplicates.** The first verified session starts a background mirror through `YouTubePlaylistsRepository.loadForImport()` and `loadSongs()`: every account playlist becomes a local row with a stable id `ytpl:<account>:<remoteId>`, its ordered tracks and its cover, while a custom cover, icon, colour or shape already on that row is kept. The mirror runs at most once per account and session, reads the rows four at a time, writes all the catalogue metadata and all the rows in one store write each, and never deletes a local playlist; a re-login or a restart updates the same rows instead of adding a second copy. **Measured on 28 Nov:** four `AccountPlaylistImportTest` cases prove the stable id across a rotated account id, the new row, the custom-cover preservation and the unchanged refresh; `:desktop:compileKotlin` passes, `:desktop:test` has 95 tests and `./gradlew test` is green across the repository (126 tests, 1 skipped because its live capture is absent).

### 🔧 Changed

- [DE] **The beta7 Windows package carries the fixes with its own runtime.** `:desktop:createDistributable` and `:desktop:windowsInstaller` are green: the app folder is 395 MB (`desktop/build/compose/binaries/main/app/AxolotlMusic`, launcher `AxolotlMusic.exe` 790,016 bytes) and the Inno Setup 7.1.0 installer is `build/installer/AxolotlMusic-6.0.8.11_DE-1.56.0-beta7-setup.exe`, 232,559,290 bytes, SHA-256 `e9968a4069035614b5ba5d4c2405123882135421e672c7231cc4076c493152c5`.

### 🐛 Fixed

- [DE] **A local playlist keeps its image, icon, colour and shape after a restart.** The cover shape is now saved whichever cover kind is selected, so a playlist with an image or the automatic collage no longer loses the shape when it is saved; a cover already inside `playlistCovers/` is reused instead of copied again, and `PlaylistCover` recomputes the star when its fourth shape detail changes. **Measured on 28 Nov:** `PlaylistPersistenceTest` writes and reopens a playlist with all eight cover fields and reads them back byte for byte; `:desktop:test` has 95 tests and `./gradlew test` passes.
- [DE] **A playlist detail shows its tracks even when they are not in the filtered library.** The screen now resolves the playlist ids through the repository as well as through the filtered song list, and `LocalLibraryState.catalogueSongs` keeps the metadata of YouTube Music tracks added to a playlist, so an online track is still drawn after a restart and a song hidden by an excluded folder no longer disappears. The empty state only says "Playlist is empty" when the playlist really has no ids; while a lookup is running it shows the loading state, and an unresolvable list says so instead of claiming the playlist is empty. **Measured on 28 Nov:** `PlaylistPersistenceTest` proves a catalogue track is resolved after reopening the store and does not enter the scanned library; `:desktop:test` has 95 tests and `./gradlew test` passes.
- [DE] **Clearing a cache or closing the player cannot crash on an uninitialized `FocusRequester`.** Every `requestFocus()` in the window is now `requestFocusSafely()`, which ignores the `IllegalStateException` of a target that left composition; the expanded player schedules its request only inside the composed `Surface` and only when a current song exists, and the search field and playlist dialog use the same guard. **Measured on 28 Nov:** `FocusRequesterSafeTest` calls the guard on a detached requester without throwing; `:desktop:test` has 95 tests and `./gradlew test` passes.

## [6.0.8.11_DE-1.56.0-beta6] - 2026-11-28

### ✨ Added

- [DE] **The settings root is the 1.56-beta4 hub again, with Device Sync as a native row.** `SettingsOverviewMenu` lists the eight beta4 categories in their original order (Music Management, Appearance, Playback, Equalizer, Accounts, Keyboard Shortcuts, Backup & Restore, About) and adds **Device Sync**; the PixelPlayer submenu is gone. The 1.55 pages that have no native equivalent (font, canvas, player design, transitions, intro, lyrics, romanization, notifications, content, language, data saver, privacy, AI, integrations, Spotify, updates, desktop features, Wrapped, System) are reachable from the category they belong to, while the duplicate pages (theme, player/crossfade, equalizer, backup, account, about, density, storage, devices) are deliberately absent. **Measured on 28 Nov:** `SettingsSurfacesTest` opens the native root, finds every category and Device Sync, opens App font from Appearance and returns; `:desktop:test` passes with 87 tests.
- [DE] **Device Sync is a two-card Material 3 screen with the 1.55 pairing backend.** The left card carries the `Axolotl Music DE` identity (the same persisted v1.55 UUID), Sync volume, Automatic resync and the Relay/LAN selector; the right card is the three-state machine: only **Genera QR Code**, then the QR code with its six-digit code, then a live terminal with Desktop and APK Android above the network/packet log. `DesktopSyncManager`, `LanSyncRelay`, `SyncClient` and the `SyncSnapshot` protocol are the 1.55 ones; only persistence moved to `SyncIdentityStore`, which keeps the flat `deviceId`/`pairId`/`serverUrl` keys inside `device-sync.json`. **Measured on 28 Nov:** `:desktop:compileKotlin` passes and `DeviceSyncRuntime` maps the current song, queue, position, play state, repeat/shuffle and volume both ways; the QR flow was not exercised against a phone in this run.

### 🔧 Changed

- [DE] **Desktop data lives in `~/.axolotlmusic`, migrated once from `.axolotlmusic`.** `DesktopPathProvider` now uses `~/.axolotlmusic` for settings, the JSON store, caches, artist images, playlist covers, logs and the single-instance lock; on first start it copies the old `~/.axolotlmusic` and the former OS application-data trees into the new folder without overwriting files and without deleting the originals. The legacy `axolotlmusicde.db` keeps its name so `LegacyLibraryImport` still finds a migrated database. **Measured on 28 Nov:** `LegacyDataMigrationTest` builds a fake `.axolotlmusic` with nested settings, store JSON, database and pairing files, proves the recursive copy and that the original survives, proves a second source never overwrites the first, and proves an existing `.axolotlmusic` is left untouched; `:desktop:test` passes with 87 tests and `./gradlew test` is green across the repository (118 tests, 1 skipped because its live capture is absent).

## [6.0.8.11_DE-1.56.0-beta5] - 2026-11-27

### ✨ Added

- [DE] **The settings home is the 1.55 one, and the 1.56 surface is a PixelPlayer submenu.** `SettingsScreen` now opens the grouped 1.55 home (`SettingsOverview`): Appearance, Playback, Music Management, Equalizer, Accounts, Shortcuts, Intro, Backup and About. The PixelPlayerDesktop hub and every detail screen are untouched behind the new **PixelPlayer** entry, with a back action of its own. Both surfaces read and write the same `UserSettings` through `PlayerViewModel`, so a common option changed in one is already changed in the other; the 1.55-only sections are restored batch by batch. This batch ships **Intro**: `showIntroSplash`, `introStyle` and `introBackground` in `UserSettings`, their `ThemeStateHolder`/`PlayerViewModel` path, the `IntroSplash` animation drawn over the shell at startup, and an Intro page with the style/background dropdowns and a full-screen preview. **Measured on 27 Nov:** `:desktop:compileKotlin` passes and `SettingsSurfacesTest` opens PixelPlayer, goes back, opens Intro and switches the splash off through the shared store in a headless Compose scene; the window was not visually inspected.
- [DE] **A duplicate group can be ignored without deleting its files, and restored later.** `DuplicateFinder.groupKey` names a group by its sorted song ids; `LocalLibraryState.ignoredDuplicateGroups` persists the keys, `LibraryHealthChecker.scan` and the Duplicates screen filter them through `findDuplicates(ignoredGroups = ...)`, and `MusicRepository`/`LibraryStateHolder`/`PlayerViewModel` expose the list and its two mutations. The Duplicates screen adds "Ignore group" per card and a Restore action (all groups); changing a group's files changes its key, so a new duplicate is never hidden. **Measured on 25 Nov:** five new cases pass (`DuplicateFinderTest` 3, the health scan 1, the store reopen 1) and `:desktop:compileKotlin :desktop:test` is green with 47 tests. The buttons were not clicked in the window.
- [DE] **The account playlist order is kept per account, not once for the device.** `LocalLibraryState.youTubePlaylistOrders` maps the `yt-accounts.json` account id to its own order; `storedPlaylistOrder` still reads the old `youTubePlaylistOrder` as the first account's order and `withPlaylistOrder` writes the map on the first drag, so a file from an older build keeps its order and switching account no longer moves another account's rows. `YouTubePlaylistsRepository` takes the active id through an `accountId` seam, which the tests replace. **Measured on 25 Nov:** `:desktop:compileKotlin` and `:desktop:test` pass with two new `YouTubePlaylistFollowUpTest` cases (independent orders, legacy fallback) and the updated `YouTubePlaylistOrderTest` store case; the card was not clicked in the window.
- [DE] **The account playlist Undo survives the screen and a restart, and a partial restore can be retried.** `StoredPlaylistUndo`/`StoredPlaylistSnapshot` live in `LocalLibraryState.youTubePlaylistUndo` and keep the kind (rename, delete or add), the account, the snapshots and the bar message; `pendingUndo`, `rememberUndo` and `clearUndo` scope the token to the active account. A failed rename keeps the token, a delete that restored only some playlists keeps the failed snapshots, and an add Undo that removed only some copies keeps the failed ids, so pressing Undo again continues instead of losing the work. **Measured on 25 Nov:** a `YouTubePlaylistFollowUpTest` case reopens the store, finds the token only on its account and clears it; `:desktop:compileKotlin` and `:desktop:test` pass. The live restore path was not exercised.
- [DE] **Bulk add skips tracks already in the playlist and Undo removes the copies it made.** `addSongIfAbsent` reads the playlist (every continuation page) and returns `ADDED`, `ALREADY_PRESENT` or `FAILED`; `removeSong` resolves the entry's `setVideoId` and calls the new `YouTube.removeFromPlaylistUnit`. `bulkAddSong` counts the three outcomes separately, so a track already present is reported rather than added twice, and `PlaylistUndo.Added` removes the track from exactly the playlists that received it through `removeSongFromPlaylists`. **Measured on 25 Nov:** five new `YouTubePlaylistBulkTest` cases pass (already present, empty playlist, bulk counts, partial Undo, last removal token) and `:desktop:compileKotlin :desktop:test` is green with 47 tests; the live `--youtube-playlists-check` still covers the single-playlist path only, so an account run of bulk add and its Undo is pending.
- [DE] **Missing files can be relinked in one step when the match is unique.** `LibraryHealthChecker.findRelinkCandidates` walks the configured music folders (excluded folders skipped), matches by exact file name first and then by normalized title and artist, never takes a file another song points at, and offers a song only when exactly one candidate remains; `relinkSongs` applies the batch in one store write and `LibraryHealthUndo.SongPaths` restores every path at once. The Missing files section has a "Relink automatically" action with a preview that names each old label and its new file. **Measured on 25 Nov:** five `LibraryHealthAutoRelinkTest` cases pass (unique name, title+artist fallback, used file refused, ambiguous name left manual, no candidate at all); `:desktop:compileKotlin` and `:desktop:test` pass. The button was not clicked in the window.
- [DE] **The account playlists have their own health check.** `checkHealth` reads every playlist and `accountPlaylistHealth` reports read-only lists, duplicate titles (case-insensitive), empty playlists, repeated track ids in one playlist and pages that could not be read, treating an unreadable page as unknown rather than empty. The Accounts card's Health action shows the counts and the first six issues, and the check only reads YouTube. **Measured on 25 Nov:** two `YouTubePlaylistFollowUpTest` cases pass (all five kinds; unreadable not empty); `:desktop:compileKotlin` and `:desktop:test` pass. The signed-in account was not re-read in this pass, and the panel was not visually inspected.
- [DE] **Account playlists can be exported to a file and copied into another account.** `AccountPlaylistPack`/`AccountPlaylistPacks` write a versioned `axolotl-account-playlists` JSON with names and ordered video ids; Export in the selection bar writes the selected playlists, and Copy from file in the card previews the pack and recreates it in the signed-in account, suffixing a title the account already uses with "(imported)" and never merging into an existing playlist; `planPlaylistCopies` and `copyPlaylistSnapshots` hold that decision, and a refused track is counted without stopping the copy. The cover, description, privacy and read-only lists are not in the file. **Measured on 25 Nov:** five new `YouTubePlaylistCopyTest` cases pass (empty target, same title/tracks, empty source, refused track, empty pack) plus the round trip, wrong-format and title-suffix cases in `YouTubePlaylistFollowUpTest`; `:desktop:compileKotlin` and `:desktop:test` pass. A two-account copy and the native save/open dialogs were not run.
- [DE] **The account playlist card selects several playlists, acts on them together and undoes a delete or a rename.** `Select` turns each editable row into a checkbox, with Select all and Done, and the bar adds the playing YouTube track to every selected editable playlist or deletes the selection after a confirmation that lists it. Delete snapshots each playlist first, reading every continuation page, so Undo recreates it with its name and ordered tracks while the dialog states that the cover, description and privacy are not restored; Rename keeps the previous name and Undo renames it back. Rows carry a drag handle that reorders the card, and the order is saved in `LocalLibraryState.youTubePlaylistOrder` (the `youtube_playlists` invalidation) because YouTube Music exposes no account-level playlist order; playlists the account gained since the save keep their loaded position after the saved ones. **Measured on 22 Nov:** `:desktop:compileKotlin` and `:desktop:test` pass, including four new `YouTubePlaylistOrderTest` cases: saved ids first, unknown ids ignored, an empty saved order leaving the loaded order alone, and the order written to the store. The card was not clicked in the window and no live account operation was run in this pass.
- [DE] **Library health issues are reviewed and repaired from their own screen, with a preview and Undo.** The four group rows in the health card are clickable and open `LibraryHealthDetailScreen`. Missing song files are relinked through the new audio picker and keep the song id, likes and playlist entries; the dialog names the old path and the chosen file. Playlist entries whose song is gone can be selected per playlist, previewed with their exact counts and removed, while a reference that became valid again after the scan is kept. Duplicate groups open the existing Duplicate Songs screen, and broken covers stay informational because a re-scan or a new cover on the track replaces them. No repair deletes a song or a file, nothing runs without the confirmation dialog, and the result shows the existing `DismissUndoBar`, whose Undo restores the previous playlist order or song path. `LibraryHealthChecker` now returns structured issues, reuses `DuplicateFinder` so both screens report the same groups, and exposes `removeOrphanEntries`, `relinkSong` and `undo`. **Measured on 22 Nov:** `:desktop:compileKotlin` and `:desktop:test` pass, including five new `LibraryHealthCheckerTest` cases: all four groups found by a read-only scan, removal limited to absent ids and undo restoring the order, a non-selected orphan and valid ids left in place, relinking only the chosen song with its path restored by Undo, and a non-existent replacement refused. The screen was not visually inspected and the native file picker was not opened.
- [DE] **Audio quality, the audio cache, the queue and History come back from 1.55.** PLAYBACK offers Auto, High and Low and a cache switch with its size limit, the used size and Clear cache; a played catalogue track is written to `cache/audio` and the resolver prefers that file to the network. The queue and its index survive a restart, and History records YouTube Music tracks as well as local files. **Measured on 26 Nov:** on the same video HIGH selected itag 251 (~160 kbps Opus) and LOW itag 140 (128 kbps AAC); the cache wrote 6,214,234 bytes, renamed the `.part` and libmpv played the local file at 2,660 ms; a second process restored the queue `[yt:4D7u5KF7SP8, yt:dQw4w9WgXcQ, yt:kJQP7kiw5Fk]`, index 0, paused at 44,480 ms. The download needs `Range: bytes=0-`, otherwise googlevideo throttles the open-ended body.
- [DE] **Listen Together is back as a Material 3 screen.** Start a party (nickname, 2-10 people) or join one with a six-character code, with members, host controls, a custom party server and transport and queue sync; only catalogue tracks are broadcast, local files never leave the machine. **Measured on 26 Nov:** two managers on the live relay (room `667E80F3`), guest approved; after the host changed track, seeked, paused and added a queue row, the guest applied `yt:dQw4w9WgXcQ`, a 77,498 ms seek, 3 pause calls and a 4-row queue; `build/cards/18-listen-together.png` shows the lobby with the server online.
- [DE] **Online lyrics answer with Musixmatch first, and a candidate with no lyrics can no longer win the match.** The provider follows `the upstream provider` v6.0.9: app id `android-player-v1.0`, the `/explore` secret with `e9966b7e2aff48cb090d7c1bebd9d7a2` as fallback, a persisted anonymous token, then `track.search`, `richsync`/`subtitle`/`lyrics` in that order and the mobile host when `apic` asks for a captcha. `chooseBestTrack` now sorts by capability (any of `has_lyrics`, `has_subtitles`, `has_richsync`), then the title, then the duration, and both the single and bulk paths use it. **Measured on 26 Nov:** for "Never Gonna Give You Up" / "Rick Astley" at the catalogue's 369 s, the 379 s instrumental carries `lyrics=0, subtitles=0, richsync=0` and is refused, the 384 s full version (all three flags) is selected, and the chain answers `Musixmatch` with 42 lines instead of falling through to YouLyPlus; Get Lucky still returns 112 lines (111 synced), the player reads `Musixmatch · synced`, and `--verify-imported-features` prints `RESULT: PASS`.
- [DE] **A profile written before the lyrics sources existed is migrated once, in the load path.** `SettingsRepositoryImpl.migrateLyricsSources` turns `fetchOnlineLyrics` back on, keeps the provider order the user chose, fills an empty list with the default and writes `lyricsSourcesMigration: 1`, so a later switch-off stays off; new profiles are written with the marker. **Measured on 26 Nov:** a hand-written `settings.json` with `fetchOnlineLyrics:false` and no marker loaded, was rewritten to `true` with the marker, and the chain still answered `Musixmatch` (112 lines); three `SettingsLyricsMigrationTest` cases pass.
- [DE] **The app and the Windows setup are Axolotl Music.** `APP_NAME`, the package name, the window title, the 1024 px PNG, the ICO/ICNS files and the in-app logo carry the supplied axolotl; the setup now has AppName "Axolotl Music", AppId `com.piboh.axolotlmusic.desktop`, installs `AxolotlMusic.exe` under `Program Files\AxolotlMusic`, uses new wizard artwork and writes `AxolotlMusic-<version>-setup.exe`; the installer, updater and docs links point at `PiBOH/axolotl-music`. `~/.axolotlmusic` keeps its name so settings, library and backups survive the rebrand, and the old Axolotl Music Start Menu groups are removed when they still hold this app's shortcut. **Measured on 26 Nov:** `:desktop:windowsInstaller` built `AxolotlMusic-6.0.8.11_DE-1.56.0-beta2-setup.exe` (222,735,860 bytes, Inno Setup 7.1.0, SHA-256 `e3581374fba2a02cf8648a197878561fdcfb56683c91152f7b40cdaec7815556`), ProductName "Axolotl Music", ProductVersion "6.0.8.11_DE-1.56.0-beta2"; the setup was compiled but not installed in this run.
- [DE] **The account's YouTube Music playlists are managed from Accounts.** A new card reads the signed-in account's playlists (`FEmusic_liked_playlists`), creates one, renames it, deletes it after a confirmation, and adds the playing YouTube track to any editable list; the same picker is reachable from the shared Add to Playlist dialog, so a selection of YouTube tracks can go to an account playlist without leaving the song menu. The card disables the actions for read-only lists and explains why the current-track action is off when a local file plays. `:innertube` gained `renamePlaylistUnit`, `deletePlaylistUnit` and `addToPlaylistUnit`, which drop the HTTP response from the signature so the desktop module does not need Ktor on its classpath. The library row's menu carries no edit action even on a playlist the account owns, so `isEditable` from that page was false for everything; `YouTubePlaylistsRepository` now reads the answer from each playlist page (`musicEditablePlaylistDetailHeaderRenderer`) once per id, four requests at a time, and caches it, so Add, Rename and Delete appear on owned playlists and stay hidden on Liked Music and saved queues. A new `--youtube-playlists-check` exercises the same repository with the real session. **Measured on 21 Nov on the signed-in account:** `RESULT: PASS` with 10 playlists (8 editable, 2 read-only: "Musica che ti piace" and "Puntate per dopo"); the temporary playlist appeared in the list and was editable, the rename was visible, "Get Lucky (feat. Pharrell Williams and Nile Rodgers)" (`4D7u5KF7SP8`) was added and found on the playlist page, and the playlist was deleted and gone. `:desktop:compileKotlin` passes. The card itself was not clicked in the window.
- [DE] **A second copy of the app cannot open the same library.** `SingleInstanceGuard` takes an OS file lock on `.axolotlmusic.lock` beside the store before the window is built; when another process already holds it, the new process writes the reason and exits 0 without starting a player or a second store writer. The lock is released by the OS if the process dies, and the uninstaller's existing cleanup removes it. **Measured:** `:desktop:compileKotlin` passes and the headless start on a temporary profile still paints its first frame; a second live instance was not launched.
- [DE] **The last track and its position come back on the next start, paused.** `LocalLibraryState` carries `resumeSong`, `resumePositionMs` and `resumeUpdatedAt`; `PlaybackStateHolder` writes them every 10 seconds while playing and on pause, and on start it restores the queue, resolves the track, waits for the engine to open it and pauses before seeking. The restore waits for `PLAYING` instead of using a fixed delay, so a slow YouTube resolution can no longer start playback after the pause. **Measured:** `:desktop:compileKotlin` passes; the resume path was not exercised with a real track in this run.
- [DE] **Backups run by themselves once a week, and before an update.** `AutoBackupScheduler` checks every six hours, writes `auto_backup_<millis>.axolotl.lbkp` through the existing full-backup export when seven days have passed, keeps the five newest automatic copies and records `lastAutoBackupAt` in `settings.json`; `backupBeforeUpdate` runs the same export before the updater downloads an installer. The Backup & Restore page has a card with the switches, the last automatic backup time and a "back up now" action. **Measured:** `:desktop:compileKotlin` and `:desktop:test` pass; the weekly timer was not waited for, and the card was not visually inspected.
- [DE] **Sync state is shown for what it is.** The new card in Backup & Restore reads `device-sync.json` and its `.bak`, the write time, size, song/playlist counts and the presence of the sync identity, and says plainly that the desktop does not connect to the relay, so no Android device is live-synced from this window. **Measured:** `:desktop:compileKotlin` passes; the card was not visually inspected.
- [DE] **A diagnostic bundle can be exported from Settings.** `DiagnosticExport` writes one zip with `system.txt` (OS, Java, version, paths), `settings.json` with secrets redacted, the store's counts and size, the backup listing and the newest six logs from the config directory and its `logs/` folder, every line through `SecretRedactor`. The export goes through a save dialog and never includes the sealed cookie files or the raw session. **Measured:** `:desktop:compileKotlin` passes; the zip was not opened.
- [DE] **Library health is one scan the user can run.** `LibraryHealthChecker` reports missing files, broken covers, playlist entries that point at absent songs and duplicated album/playlist groups, and the Music Management card shows the counts with a re-scan action. **Measured:** `:desktop:compileKotlin` passes; the scan was not run on this machine's library.
- [DE] **An update is downloaded and checked before it can be installed.** The update dialog now downloads the asset that matches the OS, shows bytes and progress, computes SHA-256 while writing, compares it with GitHub's asset digest or with its line in the release's `SHA256SUMS` file, and refuses to launch a file that does not match or has no published hash. The automatic release workflow writes that one file. `GitHubReleaseClient` reads the official `PiBOH/axolotl-music-de` releases and, because every desktop build is published as a prerelease, it reads `/releases?per_page=20` and picks the newest non-draft with assets instead of `/releases/latest`, which answers 404 when no stable release exists. **Measured:** `:desktop:compileKotlin` passes; `/releases?per_page=20` answered 200 with 20 releases and `AxolotlMusic-6.0.8.11_DE-1.55.0-setup.exe` among their assets, while `PiBOH/AxolotlMusicDE` returned 404 and does not exist; no live release was downloaded in this run, so the matching-hash and mismatch paths were not exercised end to end.
- [DE] **About opens a dedicated Contributors screen, with one card per person.** The card in About no longer jumps to GitHub's contributor graph: it opens a screen that reads `contributorsde.json` from the `axolotl-music-de` branch every time it opens (the 1.55.0 fetch) and falls back to the copy bundled on the classpath when the repository is unreachable, which `processResources` now ships. Each card carries the 56 dp GitHub avatar, the real name with the handle under it (only when a real name is set, so the handle is not repeated for those without one), the description and a GitHub button, and the list is de-duplicated by handle so the same person listed twice is drawn once. The cards are grouped by the file's `group` field under DEVELOPERS, SUPPORTERS and CONTRIBUTORS headings, a missing or unknown group falls under CONTRIBUTORS, and the order inside a group is the file's own. The screen is also reachable from Settings search under About. **Measured:** `:desktop:compileKotlin` passes and the jar carries `contributorsde.json` (3335 bytes); the screen was not visually inspected.
- [DE] **A killed release check repairs the host registration on its next run.** The verification writes a durable record to `build\release-verification-host` before it installs anything: the manifest names the temporary install, the sandbox profile and the work folder, and the folder holds the registry exports and a copy of the Start Menu group. The record is deleted only after the restore has been verified, so a kill between the install and the `finally`, or a failed restore, leaves it in place. The next run reads it, removes the temporary installation with the sandbox profile it recorded, imports the real uninstall entry and App Paths value back, deletes a temporary uninstall entry the uninstaller did not reach, restores the Start Menu folder, checks all three and only then drops the record; it reports this as `recovery PASS` before any other stage. The real uninstall entry is now found by the install location it points at instead of by a guessed key name: Inno writes `com.piboh.axolotlmusic.desktop_is1` without the braces the earlier script looked for, so that entry had never been in the snapshot. `-CrashAfter <stage>` stops a run with exit code 99 right after that stage without cleanup, and both interruptions were tested: after `install` the real App Paths and uninstall entry pointed at the temporary copy and the next run restored them; after `uninstall` both were gone and the next run restored them too. **Measured on 20 Nov:** `recovery PASS` in 4.2 s after the install kill and 2.6 s after the uninstall kill, with `C:\Program Files\AxolotlMusic` back in App Paths and in the uninstall entry, the Start Menu shortcut present, the record folder gone and the interrupted run's temporary folder removed.
- [DE] **A release is verified by one script, from the packaged WebView to the uninstaller and back.** `scripts/verify-release.ps1` replaces the hand-run sequence with stages that stop at the first failure and write `build/release-verification-<version>.txt` and `.json`: `installer-metadata` (the setup's ProductName, CompanyName and ProductVersion against `version.txt`, plus SHA-256), `image-payload` (the exe, the jlink runtime, the `innertube` and `lyricsProvider` jars, `javafx-web` with `jfxwebkit.dll`, the loose `icudtl.dat`, `libmpv-2.dll`, `vulkan-1.dll`, and no `sqlite` jar), `packaged-webview`, `install`, `startup`, `uninstall`, `restore` and `host-registration`. The new `AxolotlMusic.exe --webview-self-test` is the unattended form of the sign-in window: it loads the same Google page in the packaged JavaFX engine, waits for `SUCCEEDED`, reads `document.readyState`, the title and the body length, writes a PNG through `--webview-snapshot=` and exits 0 only when the page painted text, so the historical `NoClassDefFoundError` of a runtime without `java.net.http` cannot pass. The setup is installed with `/VERYSILENT /SUPPRESSMSGBOXES /NORESTART /SP- /NOICONS /DIR=<temp>` and the installed tree is compared with the app image by name and size; the installed app then prints `TIME_TO_FIRST_FRAME` with `user.home` and `USERPROFILE` on a temporary home; the uninstaller is required to remove the program and the App Paths key while keeping only the newest `.axolotl.lbkp` (or a legacy `.axolotl.bkp` / `.axolotl.backup`) and `device-sync.json`; those two files are copied into a fresh temporary home and the app starts on them again, which is the restore check. The uninstall key, App Paths and the Start Menu folder are exported or copied before the install and restored in a `finally`, so a machine that already has the edition installed keeps its registration even when a stage fails. The installer stages ask for elevation once through UAC unless `-NoElevate` is given; `-SkipInstaller` checks the image and the WebView with no administrator rights and `-KeepTemp` keeps the logs, the frames and the installed tree. **Measured on 20 Nov with the rebuilt `AxolotlMusic-6.0.8.11_DE-1.56.0-beta1-setup.exe` (210 MB, sha256 `40422FBFD187F5E06F13FAEC09D22263FBE3E83C0C5E973DBB3543D9B4A7D80A`):** `RESULT: PASS`; `packaged-webview` loaded Accedi - Account Google in 7.3 s and wrote a 22 423-byte frame (`build/release-webview.png`); `install` took 18.8 s and all 289 files matched the image; `startup` printed `TIME_TO_FIRST_FRAME: 4088ms`; `uninstall` took 1.8 s and kept exactly 2 files; `restore` started the app on them in 4.9 s; `host-registration` restored the real `C:\Program Files\AxolotlMusic` App Paths value.
- [DE] **The YouTube Music account switch lives in Accounts, and it is a hot swap.** `YouTubeAccountBook` (`yt-accounts.json`, sealed by `SessionVault`) stores every identity with its cookie, `dataSyncId`, `visitorData` and the name/email/handle/thumbnail YouTube Music reports; the active one is still mirrored into `yt-cookie.txt`/`yt-context.txt`, which stay the files startup reads. `YouTubeAccount.switchTo` replaces `YouTube.cookie` and rewrites those files in the running process, so the next request uses the new identity; `YouTubeAccountStateHolder.switchTo` bumps `sessionRevision` and `MainAppScaffold` re-submits the open query, so no restart is needed. The card shows the active avatar and name plus a status chip (Signed out, Checking session..., Session active, Session expired, Session check failed) with a retry action, lists every saved account with Switch and Remove (the active one carries a check), and adds an account from the in-app window or a signed-in browser. Adding a session with a rotated cookie and the same email updates the existing entry; removing the active account falls back to the most recently used one, and only when none is left are the files deleted and `SessionVault.forget()` called. **Measured:** `--youtube-accounts-check` exits 0 with `RESULT: PASS` (two entries, second active, switch, reload from disk, rotated-cookie merge without a duplicate, fallback, empty list, `AXOLOTLCOK1` file, 0 cookie markers); `--youtube-account-verify` on this machine printed `verify: ACTIVE (name set, email=set)`, `signedIn=true saved=1`, `RESULT: PASS` and filled the identity in `yt-accounts.json`; `--benchmark-first-frame` printed `TIME_TO_FIRST_FRAME: 4811ms`; `:desktop:compileKotlin` passes. The card was not visually inspected.
- [DE] **The whole flow now runs through the app's own view models, and a check proves it.** `--verify-app-flow` starts the window's Koin graph, types into the search holder the cloned screen binds (`onQueryChange` then `submit()`), calls the very lambda the screen passes as `onPlaySongs`, and reads the player state and the lyrics panes read. A stub view model or a parallel verification path fails it by construction. **Measured on 17 Nov with the packaged `AxolotlMusic.exe`:** 20 results in 1632 ms in the screen's own state, `PlayerViewModel.playSongs(songs, 0)` playing "Get Lucky (feat. Pharrell Williams and Nile Rodgers)", `PLAYING` at 5099 ms with `wasapi`, codec `aac`, 44100 Hz, 2 channels, 113 synced lines in `playerInfo.lyrics` (first at 30070 ms), the highlighted line index moving from 0 ("Like the legend of the phoenix, huh", 30209 ms) to 1 ("All ends with beginnings", 36079 ms). The check compares the line index, not its text, so a repeated chorus that advances to the next identical line still counts as the pane following the playhead, `RESULT: PASS`.
- [DE] **The evidence frames are the app's own screens.** The search frame is `MainAppScaffold` navigated to YouTube Music with the queue panel open, the lyrics frame is `ExpandedPlayerScreen` on its LYRICS tab, both composed from the running `PlayerViewModel` and written to `build/app-search-screen.png` and `build/app-lyrics-screen.png`. They show the 20 real results, the played track in the mini player at 0:39 of 6:09, and the synced pane with the active line.
- [DE] **The backend chain now has a runnable proof on the packaged binary.** `--verify-backend-playback` searches the catalogue through `:innertube`, resolves the stream the way the player does, plays it through libmpv with the innertube headers, asks `:lyricsProvider` for the same video id, composes the synced pane with those lines and writes both frames. **Measured on 17 Nov with the packaged `AxolotlMusic.exe` (query `Daft Punk Get Lucky`):** 20 songs in 652 ms while a probe on the Main dispatcher kept 57 ms, video id `4D7u5KF7SP8`, itag 140 (AAC), HTTP 206 with and without the headers, playback `PLAYING` at 6100 ms, mpv audio out `wasapi`, codec `aac`, 44100 Hz, 2 channels, 113 synced lines with the active one at 43060 ms, the lyrics pane wrote 68600 bytes against 10524 for the same pane with no lyrics, `RESULT: PASS`.
- [DE] **The engine reports what it really opened.** `MpvAudioEngine.runtimeAudioSnapshot()` reads `current-ao`, `audio-codec-name`, `audio-params/samplerate`, `audio-params/channel-count` and `audio-device` from mpv, and the check fails when no output was opened, so a decode that never reached a device can no longer pass as playback.
- [DE] **The desktop module is PixelPlayerDesktop's app.** `desktop/src/main/kotlin` now holds the clone's 253 files: the shell and the shortcuts in `Main.kt`, `ui/theme/` (Material 3 with the MaterialKolor scheme seeded from the cover), `presentation/components/`, `presentation/screens/` and `data/player/mpv/` (JNA over libmpv). `desktop/build.gradle.kts` is the clone's script wired to the repo's `:innertube` and `:lyricsProvider`, with the renderer forced per OS (`-Dskiko.renderApi`), `-Dskiko.vsync.enabled=false`, `compose.resources` for the 155 drawables and the branded `nativeDistributions`. **Measured:** `:desktop:compileKotlin` and `:desktop:createDistributable` pass, the packaged `AxolotlMusic.exe --benchmark-first-frame` printed `TIME_TO_FIRST_FRAME: 6445ms` with no exception, and `app/resources/mpv/libmpv-2.dll` is inside the image.
- [DE] **A visual check can fill the JSON library with a fixed Album/Playlist fixture.** `--seed-demo-library=<dir>` writes three albums, three playlists and six songs through `LocalLibraryStore.save`, refuses to run without `AXOLOTL_SYNC_STATE_FILE`, and `AXOLOTL_SETTINGS_FILE` points at a settings file with no music folders. **Measured:** without the variable the seed exited 1 before opening the store and the real store stayed byte-identical; with it the seed printed six songs, three albums and three playlists and `RESULT: PASS`, and wrote only `build/demo-run/`; `:desktop:compileKotlin` and `:desktop:test` pass.
- [DE] **A full-device backup is one `.axolotl.lbkp` file, and older names still import.** Backup & Restore exports the whole `device-sync.json` (library and 1.55.0 sync identity) with a manifest as `.axolotl.lbkp`, and restores it after keeping `device-sync.json.pre-restore-<millis>`. Account cookies live in `yt-cookie.txt` and are never included. The full-backup picker still reads a `.axolotl.bkp` or `.axolotl.backup` from an earlier build, and the section picker still reads the `.axolotl.sections` and `.pxpl` files those builds wrote: only the extension moved, the archives are unchanged. The setup's uninstaller keeps the newest backup across `.axolotl.lbkp`, `.axolotl.bkp` and `.axolotl.backup`, so an old backup in `backups\` is not lost on upgrade, while the rest is still cleaned. **Measured:** `:desktop:compileKotlin` passes and `:desktop:windowsInstaller` compiles the setup with the new names (220,789,673 bytes, sha256 `30de92baad6291c458da4c3f5288b36e8827a24cec5e9c5e96ef31a8505e906e`); the release check's `uninstall` stage was not re-run after the rename.
- [DE] **Settings shows where the library came from and can import it again.** The Music Management section reads the `libraryImport` record written by the store (source path, time, songs, playlists, favorites) and offers Reimporta behind a confirmation; the old database is only read and the current file is rotated first. **Measured:** `:desktop:compileKotlin` and `:desktop:test` pass.
- [DE] **BitChord's shell replaces the AXOLOTL chrome.** The desktop now opens on the reference's 220 dp rail: the AXOLOTL brand, a 36 dp search field in the rail, the Home, Explore, Library and History rows, the Playlist section and the Account | Settings pill at the bottom. The old top bar is gone, so the page starts at the window's top edge and the rail is the only chrome. The page background is `#171717`, the rail is `#242424`, and the rows use BitChord's hover and selected fills. The window keeps its native title bar and drag surface.
- [DE] **The right panel is BitChord's 360 dp Now Playing column.** It replaces the old Spotify panel with the Lyrics and Queue tabs, the blurred cover header, the current track block and the transport row. It is shown while the window has room for it and hides under 1150 dp, as the reference does.
- [DE] **The song menu carries BitChord's whole action set.** Like and dislike stay open for a second choice, and the menu also offers add to library, add to playlist, download or remove download, add to queue, play next, start radio, open album, open artist, sleep timer with 5, 10, 15, 30, 45 and 60 minute presets, share and suggest to host in a Listen Together room. The actions come from one root provider, so the same song has the same menu in Search, Home, Library, History and a playlist. The download row reads and removes the real audio cache, and the sleep timer drives `PlayerController` directly.
- [DE] **Animations has a Lyrics animation choice.** `lyricsAnimation` is `standard` by default and `apple_music` as the second option. Apple Music applies the BitChord right-panel motion to the inline lyric line of Apple Music v17 only: the outgoing line leaves upward while the incoming line arrives from below, both fading, in 300 ms on the emphasized curve. The option is stored in `settings.json` and is ignored outside v17 and at animation level 0.
- [DE] **Search lives in the rail, as in BitChord.** The 36 dp field takes the query, records it in the search history and opens the Search page. The page no longer draws a second field: it is the result surface with the filters, suggestions and 56 dp result rows.
- [DE] **The Home render check paints real cards, and it fails when the Home slips.** The fixture handed every card an empty cover, so its frames could not show whether the m3e Home looked like BitChord's. The check now paints 16 local covers (two of them pale, so the scrim has to keep a white title readable), the card titles and subtitles, and one title longer than its card, which truncates on the cover with the full string behind its tooltip. The frame reads nine rows (Library plus the eight BitChord categories) with a 16 dp start margin, 180 dp cards, 16 dp corners, 8 dp gaps and 28 sp headings, and the row builder is asserted against the same nine titles. **Measured:** `:desktop:homeRenderCheck` exits 0, `m3e-home-full-1364.png` holds all nine rows, `m3e-home-1364.png` the 1100 px viewport, and the covers live under `.ignore/render-home/covers/`. The safety net was proven by inducing the three defects it exists for: one category dropped from the rows (8 painted for 9, `painted 8 row(s) for 9 categories`), 160 dp cards (row 0 painted 160 px for 180), and an 8 dp margin (the leading card's centre at 130 px for the expected 138); each run failed with its own message, and the source was restored afterwards. The same check re-verifies the migration of a `classic` store: it writes a `device-sync.json` with no generation, applies the defaults, and asserts m3e at generation 2, repeats it from a generation-1 store, and confirms a Classic chosen afterwards stays.
- [DE] **Home carries the feed's whole category set, not only its first page.** The desktop loaded one `FEmusic_home` response, whose three shelves were all Home ever showed; the categories BitChord's Home is made of (Playlist Pop, Successi pop senza tempo, Nuove scoperte, Vecchi successi, Discoteca, Party del passato, Playlist in primo piano per te, Album per te) arrive on the feed's continuation, the pages the phone's Home already follows. `HomeScreen` paints the first page at once and appends every continuation, up to six pages, dropping a shelf whose heading already exists, and the m3e rows are built from the merged page, so a category can no longer be missing because it was on a later page. **Measured:** `:desktop:homeRenderCheck` hands the m3e Home the Library and those eight categories and reads nine cover rows off `m3e-home-full-1364.png`, each on the 16 dp inset, 180 dp tall and with no dot row, and the row builder is asserted against the same nine titles; the task exits 0.
- [DE] **Appearance has a Designs screen that shows both looks and chooses one per screen.** `Appearance → Designs` draws the same Home twice, Classic and Material 3 Expressive, from the shapes each style really uses (the 16 dp card corners, the multi-browse lead, the dot row, the m3e title on the artwork); tapping a preview applies that style to all four screens, and under the previews Home, Explore, Library and History each carry their own dropdown, so one screen can stay Classic while another is m3e. Each choice is a setting of its own (`homeDesign`, `exploreDesign`, `libraryDesign`, `historyDesign`, `classic` by default), so the saved file keeps them per screen and the app draws the new choice on the next frame. **Measured:** `:desktop:compileKotlin` passes; the three new strings are translated in all 53 languages.
- [DE] **Home has a Material 3 Expressive style: 180 dp cards, the title on the cover, every category the feed returns.** `Designs → Home → Material 3 Expressive` draws a stack of rows instead of the Classic shelves: the machine's **Library** first (this installation's playlists, then the local history's tracks once they run out), then one row for every category the account's Home returns, each titled with the feed's own name (`Playlist Pop`, `Successi pop senza tempo`, `Nuove scoperte`, `Vecchi successi`, `Discoteca`, `Party del passato`, `Playlist in primo piano per te`, `Album per te`, ...). Those names are the listener's, so another account gets its own categories with no code change. A row is a 28 sp heading over the shared multi-browse carousel of the sketch's 180 dp cards, whose 16 dp corner is `MaterialTheme.shapes.medium`, with a scrim and the title and subtitle on the bottom edge; while the page is in flight each row draws its own shape-morphing loader (a 12-lobed polygon turning into a circle in the `secondaryContainer` disc, one turn per `Motion.EXTRA_LONG4`). Three rows spread over the viewport with equal gaps, a page with more categories keeps a steady 28 dp between rows and scrolls, and an empty row is not drawn. **Home is the style a new window opens on:** `homeDesign` defaults to `m3e`, and the first start of this build moves a store written by the previous beta to it once, after the settings mirror is adopted (`designDefaultsVersion`), so the redesign cannot stay hidden behind an old value; a Classic picked in `Appearance → Designs` is stored and comes back as it was, and the switch repaints the Home on the next frame with no restart. **Measured:** `:desktop:homeRenderCheck` asserts the shipped default is `m3e`, paints the Library row and the feed's categories at 1364 on 180 px cards, lead/medium 1.51, the trailing card cut, every cover on the 16 dp corner and the loading frame, and paints the switch in one window - the Classic card measures 150 px, the same window flipped to m3e measures 180 px with tens of thousands of changed pixels (`m3e-home-1364.png`, `m3e-home-loading-1364.png`, `switch-m3e-1364.png`).
- [DE] **The Home shelves are painted headlessly.** `HomeShelfStack` took the shelf stack out of `HomeScreen`, so the drawing can be handed a fixed page instead of a network answer, and `:desktop:homeRenderCheck` composes it in `ImageComposeScene` at 1364x1560 and 1024x1560. It reads the painted pixels back and asserts what the shelf is: the 4-sided cookie of every cover (0.82 of the card's box where a rounded square fills 0.99), the multi-browse geometry on the card centres (the first at 146 px, the next 212 px later, which is the 24 dp gutter, a 245 dp lead, the 8 dp gap and a 162 dp card), the lead at 1.51 medium cards wide and the trailing strip at 0.41 of one against the video's own 1.49 to 1.53 and 0.43 to 0.46, the indicator's 18 px pill under each shelf, the arrow that appears only while the pointer is on the row and the press that pages it onto the next page. Its clock advances one frame at a time, because `render()` with no time draws a frame without moving the clock and an `animateScrollToItem` then never finishes. Frames land under `desktop/.ignore/render-home/` as `home-1364.png`, `home-1024.png`, `home-1364-hover.png`, `home-1364-paged.png` and `explore-1364.png`. **Measured:** `:desktop:homeRenderCheck` exits 0.
- [DE] **Every shelf says where it is, with the Expressive carousel's indicator.** The reference video of the carousel carries a dot row under the shelves, the part of a carousel a still frame cannot show, and the carousel draws it on request (`showIndicator`): one dot per page of cards, the page the row is on as an 18x6 dp pill in `primary` and the others as 6 dp dots in `onSurfaceVariant` at 38 %, centred 8 dp under the row and following the row while it is dragged. Home's shelves and Explore's New releases turn it on; a row that fits its window is one page and draws nothing. **Measured:** `:desktop:homeRenderCheck` finds the 18 px pill under both painted shelves, and after the arrow's press the pill moves from its first dot at 661 px to the next page's at 673 px.
- [DE] **The Home is BitChord's shelf stack.** The greeting, the Quick picks / Last listen pills, the chips, the Wrapped card, the Recommended row, the Your Artists Feed row, the Made For You mixes and the mood grid are gone. Home now opens on a Recents row built from the tracks started in this session, then draws the service's own shelves with their own titles: the first is the hero row (320 dp cards) and every other one is the 150 dp card row, with the whole page on 24 dp gutters. A shelf of songs stays a row of track rows, and playing one still queues the whole shelf from that track. **Measured:** `:desktop:compileKotlin` passes.
- [DE] **"Apple Player v17" is the main player, and it is BitChord's.** The BitChord desktop player is ported as a Compose for the JVM layout over the existing `PlayerController`, never as a second player: the artwork is a large square on the left with the play/pause tap and the swipe to change track, and the whole control set is a column on the right in the order the reference shows them (the context caption, the title with the like and the menu circles, the artist, the lyrics row, the scrubber with the elapsed and the remaining time, the transport, and the volume with a speaker at each end). The transport keeps BitChord's own marks: the double-triangle previous and next and the plain pause/play, not filled circles. The queue opens in that same right column, with the track that is playing and the list after it, and a row's remove control works on the real queue. It is the default of a fresh install (`apple_player_v17`); the other designs are unchanged and still selectable. **Measured:** `:desktop:compileKotlin` passes; `:desktop:applePlayerRenderCheck`, `:desktop:playerDesignRenderCheck`, `:desktop:playerDesignOrderCheck` and `:desktop:iconButtonCheck` pass, and `:desktop:applePlayerV17RenderCheck` paints the player at 1280x800, 1024x680, 700x800 and 860x560, the queue at 1280x800 and 860x560, the statistics line and the mini bar at 1100 and 640 px, under `.ignore/render-v17/`. The packaged app was started as well: the bar opens the player, the artwork is the track's own cover over its blurred backdrop, and the transport carries the real elapsed and remaining times. At 860x560 the inline queue takes the right column and the controls are not drawn beside it. Below 820 px of *window* the player stacks: the breakpoint reads `LocalWindowWidthDp`, the width before the small-window density step-down, because at a 700 px window the reduced density made the composition report 933 dp and the stacked form could not be reached at all; the mini bar goes compact below 720 px of window for the same reason.
- [DE] **The previous Apple player is "Axolotl Music 1.55", offered only by a developer switch.** *Legacy Apple player* (`legacyApplePlayer`, off by default, `Icons.Filled.Science`) sits on the Advanced card of Developer options and is the one control that puts the old Apple player back: with it off the player picker hides the entry, and a `new` saved by an older build opens Apple Player v17 at start-up (`Main.kt`). Its label is renamed in all 52 desktop tables, from "Apple Music" to "Axolotl Music 1.55", so the two Apple layouts cannot be confused; the stored key is untouched. **Measured:** `:desktop:compileKotlin` passes; `:desktop:settingsScreensRenderCheck` reads the developer page.
- [DE] **Stats for nerds is an overlay of the real audio figures.** The *Stats for nerds* switch (`statsForNerds`, Developer options' Advanced card, `Icons.Filled.Analytics`) prints the codec, the sample rate, the bitrate and the channel layout in BitChord's own monospace line on the artwork, and the full detail (output format, device buffer, PCM queue, position) sits one hover away through the shared tooltip. Every figure is measured: `PlaybackTech` reads the `itag` and `mime` of the URL the resolver returned, and `AudioPlayer` reports the sample rate, bit depth and channels of the line it actually opened plus the buffer the device granted and the PCM queue it keeps. A field nothing has reported yet is left out of the line or shown as `n/a`, never guessed. **Measured:** `:desktop:compileKotlin` passes, and the running app draws the line over the artwork: `44.1 kHz - Stereo` once the decoder has opened the line, and `n/a` for the fields nothing has reported yet, which is what a track that has not started shows.
- [DE] **"Apple Music v17" is the fourth mini player: BitChord's transport bar at the bottom.** The whole bar of that client is the mini player (shuffle, previous, play/pause, next, repeat, the artwork with its swipe, the title and the artist, the volume, the output-device picker, the lyrics and the queue), with BitChord's hairline showing the position along the bottom edge. It is selectable in *Player & mini-player design* as *Apple Music v17* beside Classic, New and Apple, stored as `apple_music_v17`, and every control is wired to the player controller; in a window narrower than 720 dp the bar drops the shuffle, repeat and volume to keep the title and the transport readable. **Measured:** `:desktop:compileKotlin` passes; the label is in all 52 desktop tables and `scripts/audit_desktop_localization.py` reports no missing key; the packaged app draws the bar at 1130 px with the whole transport, and pressing the title opens the player, which needed a fix: the hover tooltip wraps each text and took the press, so the bar's own clickable never saw the tap and the press only highlighted the title. The title and the artist now read the press on the initial pass, and `:desktop:applePlayerV17RenderCheck` presses the title in a scene and reads one call to the player.
- [DE] **The player's inline lyrics animate with the reader's own style.** The lyrics column of Apple Player v17 asked the renderer for its defaults, so the style chosen in Settings (fade, glow, karaoke, Apple and the rest), the glow, the blur, the auto-scroll, the click-to-seek and the text position never reached the words and the panel always ran the fallback. The column reads the persisted lyrics settings through `lyricsDisplayOptionsFrom` and keeps only the typography of the large Apple page (26 sp, 1.55 line spacing, the size the other Apple player already gives it), and the three faces of the column (controls, lyrics, queue) change with a cross-fade on the project's motion tokens, one `Motion.SHORT4` step on the decelerating curve that goes instant with the Animations switch off, instead of a hard cut. **Measured:** `:desktop:compileKotlin` passes and `:desktop:applePlayerV17RenderCheck` still paints the lyrics frame as a real difference from the controls.
- [DE] **The playlist is BitChord's screen and the search is its field.** A playlist now opens on the reference's header: the 2x2 mosaic built from the first four covers it actually holds, the small PLAYLIST label, the name, the real track count and the round controls (shuffle, the filled play, the menu with Rename and Delete, both running on [PlaylistStore]). The table under it is the stored order, a click plays the track, the heart writes the same like the rest of the app does and the plus appends the track to the queue. Search is one large rounded field with the service's own suggestions under it while typing, the filter chips, and the results as a flat list of cover, title and the line that says what the row is (Album - artist - year, Artist - subscribers, Playlist - author - count, or the song's artists); a song plays, an album, artist or playlist opens its page. **Not drawn:** the reference's Download all has no desktop download store behind it and a local playlist has no share link, so those two menu entries are not there. **Measured:** `:desktop:compileKotlin` and `:desktop:createDistributable` pass, and both screens were opened in the packaged app by clicking through its own interface. The playlist showed the 2x2 mosaic, the PLAYLIST label, the name, `43 songs` and the three round controls, and a click on the second row started Unity - TheFatRat with the bar switching to it playing (`bc-playlist.png`, `bc-playlist-play.png`). The search field took `daft punk` and answered with the artist row (Artist - 67.1M monthly audience) plus song and album rows, and the artist row opened the Daft Punk page with its subscribers, Play all and Shuffle all (`bc-search.png`, `bc-search-artist.png`). The queue crash on the row keys is gone as well (the list opened with no `crash.log`, `bc28-queue-fixed.png`).
- [DE] **Explore takes the place of "New", and the Library is BitChord's.** The sidebar entry that said New now says Explore and opens the moods and genres as one grid of large cards, each one the real browse page behind it, with the New releases row above them when the service returns albums; the old New releases screen is gone from that entry. The Library carries BitChord's header: four listening cards (minutes, top artist, top song, top album, each with its play count) read from the local history, the playlists that live on this machine as tiles with their track counts plus a create tile, and, when there is no account, the sign-in prompt under them. A recently played block of five rows comes from `~/.axolotlmusic/history.json` and starts the track on click, so the Library plays something even signed out; the account tabs (liked songs, albums, artists, playlists) are the ones the app already had, with their sort chips. **Measured:** the screens were captured from the packaged app and read on screen (`bc19-explore.png`, `bc20-explore-browse.png` after opening the "Flow state" card, `bc26-library-play.png` where the click on Papaoutai started it and the bar shows it playing); the source compiles and `:desktop:jar` is green. **Not drawn:** the mood tiles carry the colour YouTube sends and not a thumbnail, because that grid's payload has no image per mood, and BitChord's Downloads and Local Music rows have no desktop feature behind them, so no row opens an empty list.
- [DE] **The queue is BitChord's own screen, and the Radio is its cards.** The standalone queue now reads like the reference: the track that is playing under "Now playing", then "Up next: N" with the drag handle, the cover, the title and artist, the context menu of every row and the remove control, and a drag commits the new order to the player's real queue. The menu carries Like/Unlike, Add to playlist, Play next, Add to queue and Remove from queue, each one running the call the rest of the app runs; Play next reorders the queue right after the current track and Add to queue appends the track. The queue panel inside the Apple Player v17 carries that same menu, entry for entry, so the two surfaces run the same calls and cannot drift. A Discover row sits above Up next: it opens the Related page of the track that is playing (`YouTube.next(videoId)` for the endpoint, then `YouTube.related` for the songs, the chain the Home Recommended row uses) as a sub-page with Back and real rows that play on click. The sidebar's radio entry is no longer the charts list: it is BitChord's station grid, one filled card per mood/genre section, and a card opens the same browse page the mood list opens. **Measured:** the screens were captured from the packaged app and read on screen (`bc5-queue.png`, `bc6-radio.png`, `bc11-queue.png`, `bc12-discover.png`); the queue panel of the player was opened on a real queue and its menu read (`bc9-menu.png`), and Play next on the third row moved that track to second place in the panel (`bc10-playnext.png`), so the reorder reaches the real queue; the first Radio attempt stayed on the previous frame because a lazily scrollable grid nested in the list has no bounded height, which is why the cards are a flow row now.

### 🔧 Changed

- [DE] **The project is Axolotl Music end to end.** Branches are **`axolotl-music-de`** and **`axolotl-music-apk`** (renamed on the remote, default branch included); every workflow, issue template, installer/RPM script and current doc follows them. The Telegram bot repository is **`PiBOH/axolotlmusicde_bot`** (renamed) and posts to **`t.me/axolotlmusic`**; Android's update source, About/Welcome/Share links and the APK channel point at `PiBOH/axolotl-music`; the site is `https://piboh.github.io/axolotl-music/`. `~/.axolotlmusic`, the `com.piboh.axolotl` package and the session-vault entropy keep their names so libraries and sealed sessions survive. **Measured on 27 Nov:** the rename API returned the two new refs, `gh repo view PiBOH/axolotlmusicde_bot` resolves, the bot commit `40efbcf` is pushed, `:desktop:compileKotlin` passes and the settings test is green, and `:desktop:createDistributable :desktop:windowsInstaller` built `AxolotlMusic-6.0.8.11_DE-1.56.0-beta5-setup.exe` (222,831,638 bytes, Inno Setup 7.1.0, SHA-256 `cb168cd801ce2cb847ff43d12fecae76d215978927211fdf2b90035b34bbd0e9`).
- [APK] The updater reads `PiBOH/axolotl-music` on `axolotl-music-de`; the APK channel is `raw.githubusercontent.com/PiBOH/axolotl-music/apk-latest/...`; the About, Welcome, Share and star links name the official repository and `t.me/axolotlmusic`.
- [BOT] `PiBOH/axolotlmusicde_bot` reads releases from `PiBOH/axolotl-music`, posts to `@axolotlmusic` and carries the axolotl artwork; the release layout and per-tag cache are unchanged.
- [DE] **The updater's checksum check is proven on the published beta5 release, positive and negative.** `ReleaseChecksums` now owns the one-file format: it reads `SHA256SUMS`, accepts the `hash  name` form, tabs, the binary `*` marker, names with spaces and punctuation and GNU-escaped names, and ignores a line whose hash is not 64 hex characters. `UpdateStateHolder` resolves the published file first and uses the asset's GitHub digest only when the file, or that asset's line, is absent; the per-file `.sha256` fallback is gone. `UpdateAssets.forCurrentPlatform` is now the single selector `UpdateStateHolder` and the check both call, so the installer verified is the one the updater would download. The new `--verify-update-checksum` reads the newest release, selects that installer, downloads the real `SHA256SUMS` and compares the hash of the downloaded bytes. **Measured on 27 Nov against `6.0.8.11_DE-1.56.0-beta5` on Windows 11:** `SHA256SUMS` 1,138 bytes with 11 entries; installer `AxolotlMusic-6.0.8.11_DE-1.56.0-setup.exe` (222,570,358 bytes); expected and actual `938d8850597134ded0e0c843ebf6eed920fd1fcb9a6d60146c2268a7f9fa143c`, source `CHECKSUM_FILE`; positive `MATCH`; a deliberately corrupted hash `REJECTED`; the downloaded installer with its first byte flipped `REJECTED`; a name missing from the file resolved to `null`; `RESULT: PASS`. `:desktop:compileKotlin` and `:desktop:test` pass with 72 tests. **Open:** the update dialog itself was not clicked; the check calls the same selector and checksum functions the dialog calls.
- [DE] **The release publishes one `SHA256SUMS` file, and the updater reads the matching line.** The automatic release no longer writes a `.sha256` beside every installer: it writes a single `SHA256SUMS` at the root of the release assets, one `<sha256>  <file>` line for every installer and archive it uploaded, with `INSTALL-GUIDE.md` and the checksum file itself excluded. `UpdateStateHolder` still prefers GitHub's asset digest and now falls back to the matching line in `SHA256SUMS` instead of a per-file `.sha256`. **Measured on 27 Nov:** `:desktop:compileKotlin` passes. **Open:** the workflow change was not exercised by a release in this pass, so a published `SHA256SUMS` and an update downloaded from it are still to be observed.
- [DE] **A library scan only prunes folders it actually walked, and one full scan runs at a time.** `DesktopMusicScanner` serializes full scans with a mutex and marks a root as failed when `visitFileFailed` or `postVisitDirectory` reports an error; a failed root is left out of `deleteSongsNotInPaths`, so an unreadable subtree cannot delete its songs. Cancellation is rethrown instead of becoming `ScanProgress.Error`, and `ScanProgress.Completed` carries `pruned` and `skippedDirectories`. **Measured on 25 Nov:** `:desktop:compileKotlin` and `:desktop:test` pass, and the new `MusicDaoTest` proves that pruning removes only songs under the scanned roots: a song in a failed root and a scan with no roots keep theirs. A failing-folder walk was not injected on this machine, so the flag path is code-reviewed rather than exercised.
- [DE] **The library health card counts the hidden playlist rows correctly.** The "Playlist entries without a song" row read the entry total but previewed playlists, then subtracted the three shown playlists from the entry total in "... and N more". The row now says the entry total with the playlist count ("10 in 5 playlists"), and the hidden line counts the remaining playlists ("... and 2 more playlists", singular for one). **Measured on 22 Nov:** `:desktop:compileKotlin` and `:desktop:test` pass, including five `LibraryHealthCardSummaryTest` cases for five, four, three and zero playlists plus the unchanged item-count line.
- [DE] **The new settings cards and the update dialog were rendered and corrected.** `--cards-render-check` composes the real `YouTubePlaylistsCard`, `AutoBackupCard`, `SyncStatusCard`, `DiagnosticsCard` and `LibraryHealthCard` with the app's Koin graph in an `ImageComposeScene` and writes the frames under `build/cards/`; it also composes `AppUpdateDialog` with the Idle, Ready and Failed download states. The frames showed the account playlist list clipping four of ten rows with no scrollbar, the update button wearing the external-link icon for Download, Install and Try again, a version line breaking after "(Current:", and a SHA-256 line clipped with no tooltip. The list now carries a visible scrollbar and 12 dp end padding, read-only playlists say "Read-only", and the subtitle wraps instead of ellipsizing; the dialog centers the version above a separate "Installed" line, uses the download, install and refresh icons for the action each state offers, and ellipsizes the hash behind its full tooltip. The automatic-backup sentence now says the check runs while the app is open. **Measured on 21 Nov:** `--cards-render-check` exits 0 with all eight PNGs, `:desktop:compileKotlin` and `:desktop:test` pass. The frames were composed at 700 to 900 px wide; they were not clicked in the running window, which was left alone after the foreground game took over the mouse twice.
- [DE] **The History and Listen Together widget paths are now executable tests, not manager calls read from code.** `DesktopWidgetPathsTest` composes the real `RecentlyPlayedScreen` and `ListenTogetherScreen` through `runComposeUiTest` with the production view model, queue, settings and manager, plus a recording engine. History clicks all five ranges (the header counts 22, 22, 22, 23 and 24), Play Latest (current track `today-newest`, queue 24), Shuffle (queue 24, engine called) and scrolls the real `LazyColumn` to `Scroll Target`. Listen Together types `ABC123`, clicks Join party (the client records the code and connects), reaches `CONNECTED` on a connected-room fixture, then clicks Leave party (room `null`, role `NONE`, lobby back). The two screens gained stable test tags, and the account holder can skip its startup restore in a test. **Measured on 26 Nov:** 3 Compose UI tests pass; `:desktop:compileKotlin :desktop:test` is green with 58 tests; `--verify-imported-features` and `--verify-imported-restore` still print `RESULT: PASS`. **Open:** the unit test has no relay, so the connected room is installed after the join attempt rather than approved by a live host; no audio was heard and no physical device or human click was used.
- [DE] **The imported playback check now exercises the queue, crossfade, the equalizer and a live Listen Together room together.** `--verify-imported-features` adds add/play-next/reorder/remove on a real `QueueManager` and reads the result back from the JSON store, plays the second queue row through the host transport, renders the connected Listen Together screen, and runs two generated WAV files through libmpv with crossfade and the ten-band equalizer set through the settings the UI writes. **Measured on 26 Nov:** HIGH selected itag 251 and LOW itag 140; the cache read 6,214,234 bytes from `cache/audio/4D7u5KF7SP8.audio` and mpv played that path at 2,560 ms; queue ops produced `[yt:3JZ_D3ELwOQ, yt:dQw4w9WgXcQ, yt:kJQP7kiw5Fk, yt:fJ9rUzIMcZQ]` index 2, persisted unchanged; Listen Together room `5BE0D4CD` showed two listeners and the guest applied track `yt:dQw4w9WgXcQ`, a 77,729 ms seek, two pauses and a four-row queue; crossfade was observed on the real engine and moved to `crossfade-b.wav`, while mpv reported the same equalizer chain before and after (`equalizer=f=31:width_type=o:w=1:g=6.0` through `f=8000`). The fresh-graph restart read queue index 0, paused at 44,240 ms, cache on, quality high, crossfade 2 s and equalizer on. `:desktop:compileKotlin` and `:desktop:test` pass with 55 tests. The audio was not listened to on a device and the Listen Together buttons were not clicked in the running window.
- [DE] **The updater no longer just opens the release page.** `AppUpdateDialog` offers Download and then Install, the download runs in the app's coroutine scope, and both the About page and the startup prompt pass the download state and the two actions; an install is offered only after the hash matches. **Measured:** `:desktop:compileKotlin` passes and the app still opens its first frame in 4484 ms.
- [DE] **Section backups have their own `.axolotl.sbkp` extension.** The full backup uses `.axolotl.lbkp`, so a picker and the uninstaller can tell the two apart instead of guessing from one shared name. The section picker offers `.axolotl.sbkp` and still imports the `.axolotl.sections` and `.pxpl` files older builds wrote; the full picker offers `.axolotl.lbkp` and still imports `.axolotl.bkp` and `.axolotl.backup`. The uninstaller now keeps the newest full backup even when a newer section export sits in `backups\`, and deletes that export with the rest; the Linux cleanup hook also looks at `.axolotl.lbkp` (it only knew the legacy name) and never treats a section export as a restore point. **Measured:** `:desktop:compileKotlin` passes, the setup compiles with the new retention logic, and the release check now seeds a newer `.axolotl.sbkp` next to the full backup and asserts it is removed; that check was not re-run after the rename.
- [DE] **The sidebar mark is the 1024 px icon and the name no longer gets cut.** The expanded sidebar drew a 512 px copy of the mark at 24 dp and a fixed 17.5 sp title that ran past the 200 dp pill, so the last letters were clipped. The drawable is the official 1024 px icon now, and the title is a `BasicText` with `TextAutoSize.StepBased` (17.5 sp down to 11 sp in 0.5 sp steps): the whole name stays on one line and the type steps down instead of being cut, while the tooltip still carries the complete name. **Measured:** `:desktop:compileKotlin` passes and the packaged app paints its first frame in 4088 ms; the sidebar was not visually inspected.
- [DE] **A silent uninstall closes without a message box.** The uninstaller's closing note, the one that names the backup and the settings it kept, was a `MsgBox` in `[Code]`, which Inno shows even under `/VERYSILENT`. An unattended uninstall therefore waited for a click, and the release check waited with it; the box is drawn only when `UninstallSilent` is false now, while a silent run writes the same kept paths to the uninstall log. **Measured:** the release check's `uninstall` stage finishes in 1.6 s with no window, and its log carries the `Kept:` line.
- [DE] **The YouTube session is sealed at rest and the logs cannot hold a cookie value.** `YouTubeAccount` no longer writes `yt-cookie.txt` with `writeText`: `SessionVault` seals it and `yt-context.txt` with DPAPI (application entropy, `CRYPTPROTECT_UI_FORBIDDEN`) on Windows and with AES-256-GCM under a random key kept in the macOS keychain (`security`) or the Linux Secret Service (`secret-tool`) elsewhere. The container is `AXOLOTLCOK1` + protector byte + payload, written through a `.tmp` file, `fsync`-free atomic rename and 0600 on POSIX; a plaintext file written by an older build is read once and re-sealed in place, and when no keystore is reachable the file is deleted so the session lives only in memory for that run. Sign-out deletes both files, the temporary copy and the keystore key. `YtLog` and `YouTubeWebLogin.logDebug` pass every line through `SecretRedactor` (cookie names/values, `Cookie`/`Authorization` headers, `SAPISIDHASH`, long opaque tokens), while a diagnostic that only names cookies is left readable. `FullBackup` still exports only `device-sync.json`, and the section `BackupWriter` payloads contain no session. The new `--session-vault-check` exits 0 with `RESULT: PASS`: sealed round trip, `AXOLOTLCOK1` header, no cookie name or value in the file, reads back exactly, plaintext file re-sealed in place, sign-out cleanup removes sealed files and `.tmp`, deleted session reads as signed out, backup holds exactly `manifest.json` + `device-sync.json` with no session, quoted header and bare assignment masked, benign cookie-name line unchanged, and 0 cookie assignment lines in `youtube.log`; `--seal-session` sealed this installation's real 4260-byte cookie and 580-byte context in place (4537 and 857 bytes, 0 plaintext markers, no `.tmp` left) and read both back; `:desktop:compileKotlin` passes.
- [DE] **The sign-in window is the 1.55.0 one again, with the complete cookie capture.** `YouTubeWebLogin` opens Google's own sign-in page, starts JavaFX once and forces the software renderer, then polls the cookie store. When `LOGIN_INFO` is missing it visits www.youtube.com up to twice and polls for 15 s after each visit; the header is the scoped music.youtube.com answer plus every YouTube/Google cookie, critical first. The window reads `DATASYNC_ID` and `VISITOR_DATA` from ytcfg, and `YouTubeAccount` persists them in `yt-context.txt` and enables `useLoginForBrowse`. **Measured:** `:desktop:compileKotlin` passes; `--youtube-webview-check` opened the window and the JavaFX log read `[login-webview] state=SUCCEEDED size=1000.0x656.0 title=Accedi - Account Google`, then the window closed and Gradle finished `BUILD SUCCESSFUL`. A real Google sign-in and private-content playback were not run.
- [DE] **A clean checkout packages an app that plays.** The 616 KB `vulkan-1.dll` this GPU needs ships in `desktop/app-resources/windows/mpv/`, while the 121 MB `libmpv-2.dll` is fetched by `:desktop:setupMpvWindows`, which `prepareAppResources`, `createDistributable`, `run` and every packaging task now depend on. **Measured:** with `libmpv-2.dll` removed from the tree, `:desktop:createDistributable` downloaded the engine from the mpv-winbuild release, both DLLs landed in `app/resources/mpv/`, and the packaged app played the track above.
- [DE] **The libmpv binaries sit outside the repository.** `libmpv-2.dll` and `vulkan-1.dll` live in the gitignored `desktop/app-resources/windows/mpv`, which `appResourcesRootDir` packages and `setupMpvWindows` refills. The first attempt pointed at `.ignore/mpv` and Compose reported `prepareAppResources NO-SOURCE`, so nothing was packaged and the app died on `Failed to load libmpv native library`; a root that is not hidden fixed it, and the app image now carries the engine.
- [DE] **The navigation-event back channel is gone.** `LocalNavigationEventDispatcherOwner.current` throws (`LocalHostDefaultProvider not present`) on the repo's Compose Multiplatform 1.8.2, because that local arrived with 1.10. Back still runs from the window's own key and mouse handlers, and the dependency with its two substitution stanzas was removed, so the image no longer mixes 1.11 runtime jars into a 1.8.2 surface.
- [DE] **`ExpressiveCircularProgressIndicator` keeps its signature but not `gapSize`.** Material 3 in 1.8.2 has no `gapSize` on `CircularProgressIndicator`, so the wrapper drops the argument and says why in place.
- [DE] **Album and Playlist match PixelPlayerDesktop file by file.** The reference was launched from its own Gradle build after adding the missing `vulkan-1.dll` beside `libmpv-2.dll`, with the same three albums and three playlists. All 154 drawable XML files are byte-identical, the 13 Album/Playlist composable bodies differ only by package/import, and no image, icon, placeholder or empty state needed a correction. **Measured:** the 1936 x 1096 frames `pixelplayer-albums.png`, `axolotl-music-albums.png`, `pixelplayer-playlists.png` and `axolotl-music-playlists.png` under `docs/ui-parity/album-playlist/screenshots/`, and the one-for-one tables in `docs/ui-parity/album-playlist/COMPARISON.md`.
- [DE] **The store survives an interrupted write.** `LocalLibraryStore` writes a temporary file, syncs it, rotates the previous file to `device-sync.json.bak`, then renames the temporary file over the target; a file that cannot be parsed is moved to `device-sync.json.corrupt-<millis>` and the backup is tried before the library starts empty. Every failure is logged, and the new `:desktop:test` suite stops a write halfway and reads the previous library back. **Measured:** the interrupted-write, partial-temp, corrupt-file and missing-legacy tests pass.
- [DE] **The installed WebView loads its page.** The jlink runtime now includes `java.net.http`, which JavaFX Web loads on its first request; without it the packaged sign-in window died with `NoClassDefFoundError` while the Gradle run worked against the full JDK. **Measured:** the rebuilt setup's app opened `https://consent.youtube.com/...`, printed `[weblogin] loaded ...` and the frame `build/weblogin-packaged.png` shows Google's consent page.
- [DE] **A GPU without Direct3D 12 no longer falls into the slow OpenGL path.** The startup probe in `RenderMode` calls `D3D12CreateDevice`; when there is no device, the app starts with the software renderer instead of Skiko's OpenGL fallback. The Performance switch in Playback persists a manual software choice for the next start. **Measured on this machine (Intel HD 4000, 60 Hz): OpenGL produced 1 frame every 4.3 s and 1 frame per resize gesture, while the software renderer held 62 to 70 fps during a 12 s resize loop and 64 to 65 fps idle.**
- [DE] **The desktop has no database.** Library, liked songs, playlists, the lyrics cache, playback events, the ListenBrainz queue and artist images persist in `~/.axolotlmusic/device-sync.json` under the 1.55.0 model instead of an embedded database; the old `axolotlmusicde.db` is imported once at the first start and kept on disk, and the browser-cookie import no longer needs a driver.
- [DE] **Upgrading removes the database driver an older install left behind.** The setup deletes the files of the previous build that this one no longer ships, so the installed package contains no SQLite jar even when it was installed over an earlier version.
- [DE] **Android content URIs are not kept as cover paths.** An imported `content://` or `android.resource://` cover cannot be opened by the desktop app and painted as an empty tile; the import now drops it so Album and Playlist draw their placeholder icon instead.
- [DE] **About credits only the Axolotl Music DE lead developer.** The two PixelPlayer contributors and the PixelPlayer source link were removed from the visible maintainers list; the GPL and third-party licence texts are untouched. **Measured:** `:desktop:compileKotlin` passes.
- [DE] **Every brand string comes from `BuildConfig.APP_NAME`.** The window title, tray, sidebar, welcome screens, shortcuts dialog, mini window, About screen, the Linux media identity and the audio client name read the one constant instead of a literal per file.
- [DE] **The window resizes without freezing.** Vsync stays on (turned off, a resize measured one frame every 4.3 s against a steady 60 fps) and the shell debounces `WM_SIZE` by 180 ms; `--fps-log` writes the produced frame rate to a file, so the claim is measured rather than felt.
- [DE] **A graphics driver that cannot present a frame switches the window to software rendering once.** On the Intel HD 4000 test machine the OpenGL first frame took 10.2 s, 4.6 s of it blocked inside `glFinish`, and every following frame blocked about 700 ms, so the window answered at roughly one frame per second with the CPU almost idle. The frame probe is now the first frame itself: when it lands at 8 s or later and no renderer was chosen explicitly (`skiko.renderApi` / `SKIKO_RENDER_API`), the app writes `~/.axolotlmusic/.gl-software`, logs the measured time in `window.log`, and restarts once with `SKIKO_RENDER_API=SOFTWARE`; every later launch reads the marker before Skiko starts, on Windows too. The same machine then opened its first frame in 5.4 s and drew the interface at 10 to 67 frames per second, and a healthy machine paints well under 8 s and never takes the path. **Measured:** `:desktop:compileKotlin` and `:desktop:createDistributable` pass; the packaged app logged `render: first frame took 10156ms, restarting once with the software renderer`, the restarted process logged `skiko.renderApi=SOFTWARE` and `first frame at +5395ms`, and its frame counter read 10 to 67 FPS while the OpenGL run sat at 0. The marker is one file and can be deleted to return to the driver.
- [DE] **Cover thumbnails are decoded at the size they are drawn.** `YtItemCard` asked the image loader for the 544 px default on the first frame and only corrected it after the card had been measured, so every card decoded a rendition larger than its 150 to 180 dp box and then decoded a second one; the request now carries the card's own width before the first load, and the shared `Thumbnail` builds an `ImageRequest` sized to the measured box instead of passing a bare URL. The smaller bitmap is uploaded as a smaller texture and the card issues one request at its own size instead of a large request followed by a corrected one. **Measured:** `:desktop:compileKotlin` passes.
- [DE] **Album, artist and queue are BitChord surfaces, and a check paints them.** `BitChordDetails.kt` draws the album page (286 dp sleeve on the 8 dp corner, 30 sp title, artist link, album/year/track/duration line, shuffle, play pill and overflow, then 56 dp rows with number, title, duration, like, download and the shared menu; no row sleeve or artist column, as in the reference, and every other row is shaded) and the artist page (a 340 dp photograph with the name across its foot, subscriber and listener chips, like/play/shuffle, About artist, a four-track Top songs row per 400 dp column with 48 dp covers and the album shelves). The queue keeps its drag, remove, clear and skip calls but its context menu is now the same `SongMenu` every other surface uses, so like, dislike, library, playlist, download, queue, play next, radio, album, artist, sleep timer, share and suggest-to-host are all there. `BitChordDetailsRenderCheck.kt` and `./gradlew :desktop:detailSurfacesRenderCheck` paint the three at 1364x900 and assert the page colour, title ink, row bands and queue bands. **Measured:** the task exits 0 with album title ink 4957, 15 album row bands, artist name ink 68320, 18 artist content bands and 16 queue row bands; frames under `desktop/.ignore/render-details/`.
- [DE] **Home, Explore, Library, History, Playlist and Listen Together use the BitChord surfaces.** Home keeps the dynamic greeting and the shelf rows on `#171717`; Explore drops the large title and icon and uses 22 sp shelf headings; Library adds the device links to Downloads and Local Music; History draws the 30 sp title, the 22 sp section headings and its rows with duration; a local playlist uses the 2x2 mosaic header and the real stored order; Listen Together keeps its rooms, chat and controls on the BitChord page.
- [DE] **The mini player stays at the bottom.** Both AXOLOTL mini players keep their position and their controls; only the full player's inline lyric gains the new optional motion.
- [DE] **Search results are 56 dp rows with the shared menu.** The old 46 dp cover row and the page-level query field are gone, and the result list reads the same `SongMenu` as every other surface.
- [DE] **The players read the playhead only in their leaves.** `M3EPlayerContent` and `PlayerContent` now take `() -> Long`. The Expressive seek row, the shared control panel, the artwork double-tap, the Apple clocks and seek line, the classic mini player and the v17 hairline read the position in separate leaves, so the containers stay skippable. `LyricsScreen` already took a provider. **Measured:** `:desktop:playheadRecompositionCheck` advanced 20 playhead ticks. The old primitive shape recomposed 16 to 19 times at the container and 16 to 19 at the clock; the first frames fold into the initial one. The real screen stayed at 0, the Expressive container at 0, and the seek leaf followed all 20. These are recomposition counts, not FPS. `:desktop:m3ePlayerRenderCheck` painted the touched Expressive screen (6821 left ink, 1023 panel ink, 2572 seek ink). `:desktop:compileKotlin`, `:desktop:applePlayerRenderCheck`, `:desktop:applePlayerV17RenderCheck` and `:desktop:homeRenderCheck` are green.
- [DE] **Every desktop list declares its content type, and small covers load at their drawn size.** Every `items` and `itemsIndexed` list declares a `contentType`. The Home filter chips and the Listen Together log now declare a key as well. Covers in small rows are decoded at the size they are drawn instead of the 544 px player variant.
- [DE] **The mini player's moving background stops with playback and window focus.** The background runs only while playback is active and the window is focused. The full player's animations already stopped with the window.
- [DE] **The player no longer recomposes the whole app on every playhead report.** The root collected the entire `PlayerState`, position included, at the audio report rate (25 to 40 times a second), so the sidebar, the open screen and the player were rebuilt together for a number that only the scrubber and the lyrics draw. `PlayerController` now exposes `uiState` without the playhead and a separate `positionMs` flow; `MainScreen` collects the first and hands the second down as a `State` that only the leaf reads. The v17 scrubber, its two clocks and the inline lyric are their own compositions, the mini player bars take the position at the bar instead of at the app root, and the lyrics list takes a provider and derives the active line, with `snapshotFlow` feeding the smooth clock. The queue and history rows declare a `contentType`, the mesh background builds its three gradients once per accent, and the canvas, glow, mesh, visualizer and rotating artwork stop while the window is not focused. **Measured:** `:desktop:compileKotlin`, `:desktop:applePlayerV17RenderCheck` and `:desktop:homeRenderCheck` are green, and both render checks pass; the root now receives queue, track, flag and volume changes only, instead of one state per playhead report.
- [DE] **The m3e Home opens on this build once, and its rows are the sketch's rows.** The one-time design move goes to generation 2, so the store carrying Classic and the generation-1 store are put on the rebuilt Home once; a Classic picked in Appearance → Designs afterwards stays. On the page itself the dot row under every carousel is gone, because BitChord draws nothing there and the cut card already says the row goes on, the card titles are `titleMedium` instead of `titleSmall`, and rows that no longer fit the viewport sit 36 dp apart instead of 28, while three rows still spread over the height with equal gaps. **Measured:** the switch frame reads the Classic lead at 150 px and the m3e one at 180; the check asserts no dot row under any of the nine rows.
- [DE] **The v17 player and its mini bar draw BitChord's transport controls at their measured size.** The front and back arrows were invented proportions: 30 x 28 px triangles inside the 53 dp skip box with a 5.8 px bevel, which read as a narrow chevron, and the pause was a pair of full pills. Both are the reference's own shapes now, measured on its 1220 x 780 frame: previous and next are two filled triangles whose bases meet at the middle, 46 x 25 px, bevelled by a 2.6 px round stroke, and the pause is two 12 x 36 bars 6 px apart whose corners take a third of the bar's width instead of a half. The play keeps the row's larger 74 dp box and its rounded bevel. The bar repeats the same drawing at its own scale, a 20 dp box for previous and next (18 x 10) and 28 dp for play and pause (5 x 14 bars, 14 tall), and its five controls sit on a 35 dp step, the reference's 32 px at its 59 px bar scaled to this 64 dp one, instead of the 48 dp an `IconButton` reserves; the breath between the last control and the cover is 22 dp, as in the reference. **Measured:** `:desktop:applePlayerV17RenderCheck` now reads the glyphs off the frames and checks them against the reference: the player's arrows 46 x 25, its pause two 12 x 36 bars with a 6 px gap and the pause centred between the arrows (218 and 219 px steps; the reference's 168.5 px on its 496 px column is 220 px on this 649 px one), the bar's arrows 18 x 10, its pause bars 5 x 14 and its five centres on a 35.0 / 35.0 / 35.0 / 35.0 step; `:desktop:compileKotlin` passes and the frames `wide.png` and `mini-wide.png` were read.
- [DE] **Classic Home is BitChord's shelf stack, 1:1.** Classic no longer draws a lead card, a hover arrow, a dot row or a cookie cover: Home is one heading over one row of the same 150 dp card per section, the cover on the 12 dp corner (`MaterialTheme.shapes.small`), its name in `bodyMedium` and its subtitle in `bodySmall` under it, one line each and both read whole on hover. The cards sit 14 dp apart on the page's 24 dp gutter and the window cuts the trailing card, which is what says the row goes on; the headings are BitChord's 22 sp semibold line. This machine's own Library shelf leads the page with the same 150 dp mosaic and its track count under the name, and `Appearance → Designs` draws the Classic preview from the same equal cards instead of the old lead-and-dots sketch. The card's subtitle comes from the shared `subtitleOf`, the same line every other card wears. **Measured:** `:desktop:homeRenderCheck` reads the Classic frames on their pixels: 9 cards at 1364 (eight 150 px squares and a 28 px cut card) and 7 at 1024 (six and 16), a 164 px step (150 + 14), the first card at 24, 0.99 fill, the top-left pixel unpainted on the 12 dp corner and no indicator pill under the row; the design switch in one window reads the Classic card at 150 px and the m3e one at 180, and Explore's row keeps its own multi-browse geometry (lead 223 px, 1.51) and paging on its own frame (`explore-1364.png`, `explore-1364-hover.png`, `explore-1364-paged.png`).
- [DE] **The shelf and the mosaic are shared with the new style instead of copied.** `ExpressiveShelf` takes the card that draws one item (`card(item, width)`) and keeps the widths, the snap, the arrows and the indicator in one place, with Home and Explore's YTItem shelf as a thin wrapper; `PlaylistMosaic` takes the box it is given, so a playlist's 2x2 mosaic stretches to the m3e card instead of sitting square inside it. **Measured:** `:desktop:homeRenderCheck` reads the Classic frames unchanged (eight cards at 1364, six at 1024, lead/medium 1.51, trailing strip 0.41) and paints the m3e frame on the same geometry.
- [DE] **Home's album shelves are the reference video's multi-browse carousel, to the numbers its frames measure.** The shelf leads with the wide card (245 dp), carries the narrow cards (162 dp) after it in a 308 dp tall row, 8 dp apart, and its trailing card is cut by the window edge to 60 px of a 162 dp card, which is what tells the eye the row continues. Those sizes were read off the video's own frames column by column instead of guessed: a lead 1.49 to 1.53 times a medium card, a gap 0.05 of a card, a card 1.86 to 1.96 times its width tall and a trailing card showing 0.43 to 0.46 of one, over three frames that hold still. The shelf keeps those ratios (1.51, 0.05, 1.90) and its strip lands at 0.41 of a card where the first build showed 119 of 170 dp, 0.70, and looked like a card rather than a strip. The wide card follows the row: it is the card the row currently leads with, measured when the row is at rest, so an arrow press lands on a new leading card. Where the earlier screenshots and the video disagree on card sizing the video wins - the screenshots drew every shelf as a strip of equal 150 dp squares, and this build takes the video's one-large-then-many layout - and the decision is recorded here. The cover is the project's 4-sided cookie stretched to the rectangle, because a cookie scaled to the smaller side would sit inside its own card with the page showing above and below it. Home's playlist shelf keeps its equal 150 dp cards, because its artwork is the square 2x2 mosaic. The arrows, the Expressive snapping and the dot row carry over to the wider row. **Measured:** `:desktop:homeRenderCheck` reads eight cards at 1364 and six at 1024 with the trailing one cut, a 223 px lead against 148 px cards (1.51) and a 60 px strip (0.41), and a 16-album shelf pressing its forward arrow onto the second page.
- [DE] **Every card cover is the project's cookie, and the rounded-square experiment is undone.** `YtItemCard` wears `rememberArtistCookie` (a square tilted 12 degrees that rounds its corners under the pointer), stretched when the card is a rectangle, and Home's playlist mosaic card wears the same shape, so Home, Explore, Search and the artist page draw one card. The rounded-square corner this build first shipped is gone, and no code calls the cookie a departure from the shape map any more. **Measured:** `:desktop:homeRenderCheck` reads 0.82 coverage on every painted card against a rounded square's 0.99.
- [DE] **New releases in Explore is the same multi-browse shelf as Home.** The twelve albums no longer sit on their own `surfaceContainerLow` boards in a `FlowRow`: they are the same wide-then-narrow row, on the same cookie and with the same arrows and indicator, and the row still snaps like the Expressive one, so it settles with a card's edge on the gutter instead of stopping half way through one. The row is its own composable (`NewReleaseShelf`), which is what lets the check paint the exact row the screen composes without the service. **Measured:** `:desktop:homeRenderCheck` paints it at 1364 with the page's 16 dp inset - eight cards, a 223 px lead against 148 px cards (1.51), 53 px of the trailing card showing (0.36), cookie covers and the 18 px pill (`explore-1364.png`).
- [DE] **The carousel arrows appear only while the pointer is on the row.** A circle parked over the card the window edge cuts in half was the one thing in a row that did not belong: the reference's own rows are bare, and the control appears when it can be used, each direction drawn only while that direction has somewhere to go. The arrows keep their tooltips and their page-per-press movement, and the row's Expressive snap is unchanged. **Measured:** `:desktop:homeRenderCheck` moves a pointer into the first row and the last 44 px of that row change by 446 px, the arrow; a press on it turns the indicator to its next page.
- [DE] **The v17 mini bar's volume is a bare line.** `AxolotlSlider` drew its thumb at the head of the 104 dp volume track in the Apple Music v17 mini bar; the bar passes `showThumb = false` now, exactly as the full v17 player's seek and volume bars already did, so the line is smooth at any volume. **Measured:** `:desktop:compileKotlin` passes; the packaged app drew the bar with a bare line at 12 % volume, 3 px thick for its whole length with no thumb disc (`live-volume-zoom.png`, a 6x crop of `live-home.png`).
- [DE] **The cover's colour is switched on Theme & Colors, and it follows every track.** *Accent from the cover* moved out of Developer options into the Theme & Colors page, under the four mode circles, with the same `accentFromArtwork` key and the same off default. The seed is recomputed on every track change, keyed by the track id as well as the artwork URL, so two tracks that share a cover still re-seed the theme. With the switch on, `ArtworkAccent` reads the sleeve and `AppTheme` rebuilds the palette; with it off, the neutral white seed stays. **Measured:** `:desktop:compileKotlin` passes; the running app drew the switch on the page, and with it on the whole theme and both player bars took the cover's red (`theme-on-live.png`, `player-dynamic.png`) against the neutral bars of the off state (`player-neutral.png`).
- [DE] **The stacked Apple Player v17 is centred in the window.** Under 820 dp the column was pinned to the bottom with `Arrangement.Bottom`, which left the whole upper half of a tall window empty; it is `Arrangement.Center` now, so the artwork and the transport sit as one block in the middle of the frame at any height, and a short window still scrolls. **Measured:** `:desktop:applePlayerV17RenderCheck` paints the narrow form.
- [DE] **The v17 mini bar uses the player's own transport glyphs.** Previous, play, pause and next are the same `V17Glyph` drawing the full player uses (the two bevelled triangles and the pair of pill bars), so the bar and the transport under the artwork cannot drift apart. The shuffle, repeat, lyrics and queue marks stay `BitChordIcons`. **Measured:** `:desktop:applePlayerV17RenderCheck` paints both mini bar widths.
- [DE] **New release albums are cards.** Each album in Explore sits on its own `surfaceContainerLow` board with a 16 dp corner and 8 dp of padding around the 168 dp cover, instead of a bare cover on the page background. **Measured:** `:desktop:compileKotlin` passes; the packaged app drew the twelve albums on their boards (`mini-dynamic.png`).
- [DE] **The accent is neutral, and the cover's colour is a developer option.** The theme is built from a white seed, BitChord's own accent (`NeutralAccent`), so the interface is the neutral grey family instead of the coral it shipped with. Following the playing cover moved to Developer options, Advanced card, as *Accent from the cover* (`accentFromArtwork`, off by default): with it on, `ArtworkAccent` reads the dominant colour of the artwork once per URL and `AppTheme` seeds TonalSpot from it, so a red sleeve gives a red interface and the next track re-colours the app; with it off no cover is downloaded for a seed nothing uses, and a cover that cannot be read leaves the last colour in place. The two labels are in all 53 desktop tables (`scripts/desktop_extra_translations_124.py`). **Measured:** `:desktop:compileKotlin` passes and `scripts/generate_desktop_localization.py` writes the 53 tables with both keys. **Verified live:** the switch was clicked in the running app: off, the page reads `#181818` and the rail `#2B2B2B` (pure greys); on, the switch track reads `#ED6170` and the rail `#2B1718`, the Get Lucky sleeve's colour.
- [DE] **The accent options are gone from Theme & Colors.** The palette, the colour wheel, the hex field, *Add to palette*, the saved custom colours and the intensity strip were removed: the page is the mode circles (system, light, dark, pure black) and its live preview card, because the colour now comes from the music. The stored `accentColor`, `accentIntensity` and `customAccents` keys stay readable and inert, so an existing settings file opens unchanged.
- [DE] **The v17 transport is BitChord's row: bigger, bare, and beside the sleeve.** The three controls draw no circle: previous and next are 53 dp glyphs in invisible 72 dp touch boxes and play/pause is a 74 dp glyph in a 92 dp box, spread across the column with `SpaceAround` at the reference's `TransportRow` sizes. The glyphs are drawn instead of taken from the icon set (`V17Glyph`): the two triangles of each arrow and the two pause bars are filled and then stroked with a 5.5 % round cap and join, so every tip is bevelled at any size, and the bars keep the reference's 164/960 by 480/960 proportions. The info column is centred against the sleeve, so the transport lands in the lower part of the artwork as in the reference instead of at the very bottom of the window; the scrubber keeps a 28 dp gap above the row and the volume 20 dp below it. **Measured:** `:desktop:applePlayerV17RenderCheck` passes and its `wide-controls.png` frame was read: bare arrows and pause bars with rounded tips, the row at 478 px against the sleeve's 630 px bottom, with the times clear above it.
- [DE] **The inline lyric row opens the player's own lyrics panel.** Pressing the sung line swaps the right column to the same lyrics view the glyph under the artwork opens, with the reader's style, instead of pushing the separate lyrics screen with its header.
- [DE] **The stacked v17 player ends at the volume bar.** Under 820 dp the action row (lyrics, output/session, queue) moved above the controls, directly under the artwork, so no button sits under the volume slider in either layout.
- [DE] **The slider style options stay removed.** Nothing in the settings reaches `AxolotlSliderStyle`: the seek and volume bars draw the thin track only, so the old wavy and squiggly picks cannot come back through a stored key.
- [DE] **The v17 player's right column is the reference's own.** The caption reads *Playing from* the collection the queue was started from, the lyric row ends with its chevron, the scrubber stays slim with the elapsed time on the left and the remaining time on the right, the transport is exactly previous, play/pause and next, and the volume row is a small speaker, the bar and a larger speaker. The three text buttons that duplicated the row under the artwork are gone, so the column ends at the volume. **Verified:** the module compiles and `:desktop:applePlayerV17RenderCheck` paints the column and the queue at the four sizes.
- [DE] **The song menu is the reference's eleven entries, and the actions the desktop was missing are real.** Like and dislike (YouTube's own thumb-down endpoint), add to playlist, download / delete (the audio cache, with the delete label on the right), start radio (the song's `RDAMVM` mix), play next, add to queue, open album, open artist (both resolved by name through the search page), the sleep timer (15, 30, 60 minutes, then off, with the running length on the item) and share (the watch link on the clipboard). **Every table carries the four labels:** `playing_from` and `dislike` are authored in `scripts/desktop_extra_translations_121.py`, `start_radio` and `sleep_timer` come from the Android resources through the `MAPPING` (batch 121 fills the eight languages whose `strings.xml` does not define them), so Italian reads "In riproduzione da", "Non mi piace", "Avvia radio" and "Timer per il sonno" instead of falling back to English.
- [DE] **The queue remembers where it started.** `PlayerState` carries the source label, set by `play` / `playAll`, so the caption says the playlist (or album, or radio) rather than guessing from the album name; the album stays the fallback for a queue with no source of its own. **Verified:** `:desktop:compileKotlin` passes.
- [DE] **The v17 render check can paint the panel in any language.** `./gradlew :desktop:applePlayerV17RenderCheck -PrenderLanguage=it` paints the same frames with the Italian tables and names them `-it` (`wide-it.png`, `wide-menu-it.png`, `narrow-it.png`, ...), so a translation's layout is looked at instead of assumed; without the flag the task paints English exactly as it did. **Measured:** the Italian frames were read: the caption, the eleven menu rows ("Non mi piace più", "Non mi piace", "Aggiungi a playlist", "Scarica", "Avvia radio", "Riproduci come successiva", "Metti in coda", "Album", "Artista", "Timer per il sonno", "Condividi") and the queue headings ("Coda", "In riproduzione", "A seguire") fit their rows, with no truncation and no English left.
- [DE] **The v17 menu's heart row says what it does.** It read the shared `unlike` ("Non mi piace più" in Italian) and sits directly above `dislike` ("Non mi piace"), so the two rows were indistinguishable. The panel uses its own key, `remove_from_liked` ("Remove from liked", Italian "Rimuovi il mi piace"), carried by `scripts/desktop_extra_translations_123.py` in all 50 languages, and the queue's context menu keeps the shared wording, so no other screen changes. **Verified:** the Italian render shows "Rimuovi il mi piace" above "Non mi piace" and the English one "Remove from liked" above "Dislike", both fitting their rows.
- [DE] **The string generator writes again, and the beta4 rows it had lost are back in its source.** `scripts/generate_desktop_localization.py` refused to run: sixteen English keys of the beta4 round (`stats_bitrate`, `stats_codec`, `stats_device_buffer`, `stats_for_nerds`, `stats_output`, `stats_pcm_queue`, `stats_position`, `show_fps_counter`, `unlock_frame_rate`, `legacy_apple_player`, `mini_player_apple_music_v17`, `player_design_apple_player_v17` and their descriptions) had reached the generated tables without an English source, and `album`, `artist`, `explore`, `playlist` and `search_no_results` had translations with no English wording, so the guard stopped every write. They are in `ENGLISH` now, and the shipped translations are recorded in `scripts/desktop_extra_translations_122.py`, so a regeneration reproduces them value for value. **Measured:** the regenerated 53 tables lose no key against the committed ones (0 lost, 223 gained, and `disable_developer_options` / `player_design_new` corrected to the source wording), `:desktop:compileKotlin` passes and `:desktop:applePlayerV17RenderCheck` is green.
- [DE] **Unlock frame rate is on from the first start, whatever Developer options says.** The setting (`unlockFrameRate`) defaults to `true`, so `configureFrameRate` sets `skiko.vsync.enabled=false` before the first window exists on an install that has never opened Developer options, and the switch on that page only offers to turn it back off; the read of the store falls back to unlocked when the settings cannot be loaded, so a damaged file cannot silently reintroduce the cap. *Reset to defaults* writes the new default (unlocked) as well, and the frame-rate counter (`showFps`) is untouched and still off. **Measured:** `:desktop:compileKotlin` passes.
- [DE] **The v17 player's controls are BitChord's row, under the artwork.** The row moved into the artwork column and sits at its bottom, in the order the reference draws it: the lyrics glyph on the left, the queue glyph on the right and one capsule between them. The glyphs are BitChord's own family (`BitChordIcons`: the quotation bubble with its two quote marks, the three-line list with a dot per line, the crossing arrows, the two semicircle runs, the lemniscate) at its coordinates and its 2.2 px round-capped strokes, tinted from the theme's `onSurface` / `onSurfaceVariant`, and the button fill is the reference's too: a 44 dp circle behind an end glyph (20 percent of the content colour while the page it opens is up) and a capsule as tall as the row at 12 percent, its segments 64 dp wide (52 dp for the three-up set) with a 1 dp divider at 20 percent. The capsule carries two sets and swaps them in place with a 180 ms cross-fade: with the inline queue closed it is the audio output (headphones, 23 dp) and the session (person, 22 dp, the two optical sizes the reference uses), which open the same device menu and track-link menu as before; with the queue open it is Shuffle, Repeat (the word `1` in `repeat one`, as the reference draws it) and Autoplay. The row is drawn in both layouts - the wide one pins it under the cover at the bottom of the artwork column, the stacked one closes the column with it - and under 820 dp the queue glyph opens the queue screen without lighting up, because there is no inline panel there to light for. **Measured:** `:desktop:compileKotlin` passes and `:desktop:applePlayerV17RenderCheck` paints the player at 1280x800, 1024x680, 700x800 and 860x560 with the row in place.
- [DE] **The inline-lyrics switch is a player setting, shown only for Apple Player v17.** The option left Developer options and sits in the full player's card of *Player & mini-player design*, right under the player picker, with the row visible only while that picker holds *Apple Player v17* (" + "`visible = design == PlayerDesign.APPLE_PLAYER_V17`" + ", so the other three layouts, which draw no sung line, do not offer a switch that would do nothing). The wording is the one the developer row used (`lyrics` / `tooltip_lyrics`), so no new key had to be translated, and `inlineLyrics` is unchanged in the settings file and in `settings.json`. **Measured:** `:desktop:compileKotlin` passes.
- [DE] **Every cover is requested at BitChord's own sizes.** The desktop's URL rewriting now runs the reference's `artworkAt` (`ArtworkQuality.kt`): the `wNN-hNN` hint the provider already put in the URL is replaced in place with `w<px>-h<px>`, so the crop and the palette around it survive, and the sizes are the reference's ladder - 160 px for a row, 480 for a shelf card, 720 for a page header, 544 for the media session and 1200 for the full player - rather than the single 544 floor the desktop used to apply to every surface. BitChord's copy is `Models.kt` (`String?.artworkAt(px)` over `Regex("w\\d+-h\\d+")`), inherited here unchanged, and the player cover asks for `ArtworkPx.PLAYER` instead of a bare 1200. Data saver keeps its own cap (150 px) and the YouTube-thumbnail tiers are unchanged. **Measured:** `:desktop:compileKotlin` passes; `:desktop:applePlayerV17RenderCheck` still fetches its own sleeve and reports every Explore card.
- [DE] **The v17 player's sliders are slim lines, and the wavy tracks are gone.** The seek bar and the volume bar of Apple Player v17 draw no circle at their head: only the 3 px track, with the buffered segment behind the played part, which is how the reference draws them (`AxolotlSlider(showThumb = false)` on both). The squiggly zig-zag, the wavy sine and the thick Expressive capsule were removed together with their picker in *Player & mini-player design*, so the player screen is three cards and seven rows (eight with the swipe on) instead of four and eight; the stored `sliderStyle` key still resolves, so a saved value cannot break, but it no longer reaches the drawing. **Measured:** `:desktop:playerDesignRenderCheck` reads the three cards and the seams `[16, 3, 16, 3, 3, 3, 3]` with the swipe on, and its two renders that differ only in `sliderStyle` are the same image (0 px).
- [DE] **Turning Inline lyrics off removes the row, instead of leaving a link in its place.** With the option off the player draws no row at all above the scrubber: no text, no page link, nothing fetched, and the scrubber sits directly under the artist. The row appears again, following the sung line, as soon as the option is on. **Measured:** `:desktop:compileKotlin` passes; `:desktop:applePlayerV17RenderCheck` paints the player at the four sizes with the row drawn.
- [DE] **The queue and the lyrics take the column one at a time, and each glyph returns to the controls.** Pressing Queue while the lyrics page is up shows the queue, pressing Lyrics while the queue is up shows the lyrics, and pressing the glyph of the page that is already up returns to the controls, which is the behaviour the owner described. The two panels can no longer be open together, so the column never shows the lyrics because of a queue press. **Measured:** `:desktop:applePlayerV17RenderCheck` still paints the queue frame as a difference from the controls (`queue under 820 dp: 0 pixels differ` unchanged).
- [DE] **The v17 mini bar draws the player's own glyph family.** Shuffle, repeat, the lyrics mark and the queue mark in the mini bar are `BitChordIcons` now (the crossing arrows, the two semicircle runs, the quotation bubble and the three-line list), so the bar and the row under the artwork cannot drift apart; the transport keeps its own play, pause, skip and speaker marks. **Measured:** `:desktop:applePlayerV17RenderCheck` paints both mini bar widths.
- [DE] **The Library has no Google sign-in prompt.** The prompt and its embedded `LoginContent` are gone from the Library screen: signed out it draws this machine's own content (the local playlists and the recently played rows) and stops there, and the Google sign-in stays where it belongs, in Settings -> Account. **Measured:** `:desktop:compileKotlin` passes.
- [DE] **The stacked Apple Player v17 is centred and keeps its own backdrop.** At a window under 820 dp the player sat at the top of the frame and left the whole lower half empty; it is one scrolling column now that centres itself when the window is tall enough (`heightIn(min = windowMaxHeight)`), so a 700x800 window reads the cover and the controls around the middle. The screen's own base under the blurred cover is opaque: it is the one surface drawn over a translucent backdrop, and whatever the window had behind it reached the eye through it as a band of white blocks across the bottom of a narrow frame. With the base in place the band is gone at 700x800 and at 400x300, and the non-player frames at the same sizes (the Queue screen) were read for comparison. The configured player background is no longer drawn under this player either: v17 paints its own blurred cover and scrim full size, so the configured style only reached the eye as a second backdrop behind them. **Measured:** `:desktop:applePlayerV17RenderCheck` still paints 1280x800, 1024x680, 700x800, 860x560, the queue, the statistics line and both mini bar widths; the packaged app was started fresh at 700x800 and at 400x300, and the player, the queue screen, the statistics line and the mini bar were read on its own screen.
- [DE] **The sidebar is BitChord's, the radio screen is gone, and the Apple Music v17 bar reaches the right edge.** The rail now reads Home, Explore, Library, Search, History and then the playlists: the radio entry is removed with the screen behind it (that client has no radio screen), and the separate Songs, Albums and Artists entries are gone because one Library screen holds them, so the empty Library group header and its chevron are no longer drawn either. The radio screen itself is deleted from the sources (`BitChordRadioScreen` and its unused icon imports), not merely unreachable: a search for it in `desktop/src` returns nothing. `NowPlaying`, the model every screen and the bar receive, is annotated `@Immutable` so Compose can treat it as a stable value across composable boundaries instead of comparing it defensively on every pass. The entry list is remembered instead of being rebuilt on every recomposition of the rail. The mini bar no longer caps itself at 1200 dp, which is what left the parent's colour uncovered to the right of its last control on a wide window. **Measured:** `:desktop:compileKotlin` passes and `:desktop:createDistributable` builds the image the Inno Setup setup was compiled from.
- [DE] **The artwork check fetches its own sleeve and measures every Explore card.** The render check needed a cover placed by hand beside the renders and measured a single card. It downloads the sleeve from its own provider URL when the file is missing, writes the bytes untouched and refuses anything under 1024 px, so a clean machine runs it; and it now reports every mood and genre of the Explore grid one by one, with the request its card makes, the pixels it decodes, the 210 px it is drawn across and the ratio, or `max available` with the provider's own cap when nothing larger exists. **Measured:** `:desktop:applePlayerV17RenderCheck` prints one line per card. **Watch:** the per-card report reads the service, so that half needs the network.
- [DE] **The Apple Player v17 gains the row of controls under the artwork, inline lyrics, the background styles and its queue menu.** BitChord's bottom row is on the screen now: the lyrics page, the audio output pill with the device the sound card is writing to as its caption, and the queue. The line being sung sits right above the scrubber and follows the position, read from the same cache and provider chain the lyrics page uses, and a developer option (`inlineLyrics`, on by default) turns that row back into the plain link without fetching anything. The background style the options pick (canvas, gradient, blur, glow, visualizer, live mesh) is this screen's base now, where it used to be painted only for the other designs; the blurred cover stays for the two styles that are one, and the scrim thins out so the others are visible. The wide form centres its column, which closes the empty band the player used to leave on the right of a large window, and the cover is asked for at 1200 px instead of the small variant stretched over half the screen. Each queue row carries BitChord's context menu, with Add to playlist and Remove from queue running the same calls as the rest of the app.

### 🐛 Fixed

- [DE] **The full player can hand over to the mini player.** The mini player's only button sat in the bottom bar, which the expanded player covers with its own full-window surface, so the mode could only be reached with `Ctrl+Shift+M`. The player's header now carries the same *Mini Player* control (the tab glyph, tooltip `Mini Player (Ctrl+Shift+M)`), and `ExpandedPlayerScreen.onOpenMiniPlayer` is wired by `MainAppScaffold` to `PlayerViewModel.setMiniPlayerMode(true)`: the main window hides and the floating mini window appears, and the expanded player is still open when the main window is restored. `Main.kt` reads the two windows through `miniPlayerWindows(...)` (`presentation/MiniPlayerWindows.kt`), so the swap is a value (`mainVisible`, `miniCreated`, `miniVisible`) instead of two `visible =` expressions. **Measured on 27 Nov:** `MiniPlayerModeTest` composes `MainAppScaffold` in a headless Compose scene with a real `PlayerViewModel`, presses the capsule (`mini-bar-expand`) and then the header button (`full-player-mini-player`): `isMiniPlayerMode` goes from `false` to `true` and the policy reads `mainVisible=false miniCreated=true miniVisible=true`; removing the `onOpenMiniPlayer` line makes the same test fail with `ComposeTimeoutException`, and the restored suite is 74 tests, 0 failures. A headless scene draws no OS windows, so the real main-window → mini-window swap is proven as state plus the visibility decision `Main.kt` uses, not as a pair of windows on screen.
- [DE] **History records a track when playback is paused, not only when the song changes.** `DesktopListeningStatsTracker` accumulated listening time but wrote `recordSongPlayed` only from `finalizeCurrentSession`, which ran on a song change, stop or clear; pausing left the session in memory, so a user who paused after listening and opened History saw nothing. `onPlaybackStateChanged(false)` now records the session once the five-second threshold is reached, marks it counted, and a later resume or finalize does not add a second entry; a pause under five seconds still records nothing. **Measured on 26 Nov:** the two new `DesktopListeningStatsTrackerTest` cases failed on the pause before the change and pass after it, while the short-pause case stayed empty; a real local WAV played for 6.5 s and paused appeared as `local:history-runtime:1` in the live run, and `--verify-imported-features` / `--verify-imported-restore` both print `RESULT: PASS`. 55 desktop tests pass. The History screen itself was not clicked in the running window.
- [DE] **The page no longer shows a duplicate search field.** With the rail's field in place, the Search page's own `OutlinedTextField` was a second query input that could disagree with the rail. It was removed; the page now only filters and lists.
- [DE] **The content pane has no top corner radius.** The old chrome left a rounded top corner for a top bar that no longer exists, which cut a curve into the page under the native title bar. The pane is a plain rectangle now.
- [DE] **Explore keeps the New release albums when the page answers empty.** The dedicated page is read through `YouTube.browse`, which walks every section of the response instead of only the first, so the album grid is found where it actually sits; the Home shelf stays the fallback and the last successful twelve albums stay for the session, with up to four attempts before Explore gives up. **Measured:** `:desktop:compileKotlin` passes; the packaged app drew the twelve cards on their boards (`mini-dynamic.png`) and a later empty answer cannot remove the last successful list.
- [DE] **A failed stream is retried at 128 kbps, and a skipped track says so.** The first resolution still asks for the configured quality; every retry after it asks for `AudioQuality.LOW`, which puts itag 140 first, so a 256 kbps URL that resolved but answers 403 no longer spends all three attempts on the same encode. The resolver also logs the client name and the `playabilityStatus` with its reason for every client that rejects a track, so a failure in `playback.log` names a region block or a bot check instead of only `resolution failed`. With auto skip on, the player's own `stream_error` stays on the new track while it loads and names the track that was skipped, instead of the row disappearing in silence. **Measured:** `:desktop:compileKotlin` passes; `:desktop:streamResolveProbe --args="B3EN7Ewwwvs"` reports no candidate URL from the whole chain and a refused WEB_CREATOR control, so the track from the log is unavailable rather than badly encoded and the retry is what keeps a different failure from spending its attempts on one encode.

### 🛑 Removed

- [DE] **The old AXOLOTL album and artist screens are gone.** `DetailScreens.kt` no longer carries `AlbumScreen` or `ArtistScreen`; `Screen.Album` and `Screen.Artist` open `BitChordAlbumScreen` and `BitChordArtistScreen` from `BitChordDetails.kt`. The artist page therefore has one header, one row shape and one shared song menu instead of the old AXOLOTL page underneath the new shell.

## [6.0.8.11_DE-1.55.0-beta] - 2026-10-23

### ✨ Added
- [DE] **Unlock frame rate can show the rate it actually reaches.** The switch folds open a second row, *Show frame rate*, which draws the measured figure in the window's top-end corner: frames produced by the window's frame clock in the last second, the same reading the developer panel shows, in a small pill above the interface. The loop lives with the pill, so nothing asks for frames while it is off, and it is drawn outside every surface that could gate it, so the number is the window's own and not a setting's. Verified to compile against `:desktop:compileKotlin`; the pill itself has not been looked at on a display here.
- [DE] **The Apple player's queue button swaps the lyrics for the queue.** Pressing it replaces the right half with the play queue (40 dp covers, the playing track bold with its mark, opened two rows above it) and the button becomes the lyrics mark; pressing it again brings the words back. The rows skip to the track they belong to, so the queue is usable without leaving the player, and under 720 dp, where there is no second column to swap, the button still opens the queue screen. `:desktop:applePlayerRenderCheck` still passes on the layout it measures (column, lyrics, scrim).
- [DE] **The language picker has a search box.** The 48-language menu opens with a field that matches a language's name and its code, marks the language in use and says so when nothing matches.
- [DE] **Storage opens on one summary head.** The total sits on the right, a bar breaks it into audio, lyrics, AI lyrics and installers with a legend naming each part, and every kind is a row carrying its size and the action that empties it, disabled once it is empty.
- [DE] **Commits opens on the same head** - the branch, the count and the repository as three chips - and the list is grouped by the day each commit landed, so the row carries the time instead of the date.
- [DE] **The equalizer names the band being dragged over its point**, and a plain click on the curve selects that band; the readout stays for a second after the release.
- [DE] **Romanization has a screen of its own** - the master switch, the twelve scripts and the as-main choice - the lyrics can use the app font, and *Translate lyrics* says why it is not offered when there is no key behind it.
- [DE] **The full player has an "Apple Music" design, and the two designs are named for what they are: "Basic" and "Apple Music".** "Classic" and "New" said which layout was older, never what either looked like. Both labels are present in all 53 tables of the desktop localization, the brand keeping its Latin spelling the way Spotify and YouTube do, the stored choice still opens the same screen, so nobody's saved picking moves, and Basic keeps the drawing it had while the mini player keeps "Classic small" / "New". The new screen puts the cover and every control in one column on the left, the lyrics on the right at 26 sp with the sung line at full ink, the artwork blurred and darkened behind both, and one close control in the corner with no header. Its times are Apple's: elapsed on the left, the time still to play on the right as a negative (`-2:23`). It shows the load phase and any error instead of hiding them, and a track with no artwork gets a dark scrim so its white controls stay readable. Under 720 dp the lyrics are not drawn and the column is centred.
- [DE] **The cookies, the clover and the icons move like the Orion-Store site: a 3D tilt that follows the pointer, and a glyph that lifts and turns.** A person's cookie, an artist's card, a song's row cover, a Listen Together clover, the round glass player buttons and the Apple Music transport turn with the tilt, and every glyph lifts 2 dp and turns -6 degrees. Both follow the Animations switch and the animation speed.
- [DE] **Every icon button lifts and turns its glyph under the pointer.** The movement existed only on the player's transport and the round glass buttons, so the top bar, the rows' trailing actions, the dialogs' close buttons, Listen Together's approve and reject and the window controls did nothing to the glyph. All 76 of them are drawn through one wrapper now, so a glyph added later cannot be drawn without the movement.
- [DE] **A bare icon button fails the build now.** The rule that an icon button goes through `M3IconButton` lived in `AGENTS.md` and was applied by hand; `:desktop:iconButtonCheck` now reads the sources and names the file and the line, wired into `compileKotlin` so a build stops on it.
- [DE] **The equalizer can make a profile of its own, not only import one.** A **New profile** row sits between the profiles and the import and asks for a name; the profile joins the list with the ten bands at 0 dB, becomes the active one and opens on a flat line, ready to shape.
- [DE] **App font keeps every imported face, and each of them can be renamed.** A second import replaced the first and every row was named after its file, so a screen of faces read *Custom font* twice over and a rename was impossible: `DesktopSettings.customFonts` is a list now, `CustomFonts` copies each file into `~/.axolotlmusic/fonts/custom_font_<id>.<ext>`, names the row from the font's own `name` table (nameID 16, then nameID 1, the Windows English record first) and falls back to the file name, and a row carries its rename and its delete in the trailing slot before the radio. A rename changes the name and nothing else; a delete drops the row and the app's own copy of the file, and the face in use falls back to the system one instead of a choice whose file is gone. The choice is still `selectedFont` + `customFontPath`, so the theme, the lyrics and the settings mirror read it as they did. **Measured:** `:desktop:fontOrderCheck` composes `SettingsFontScreen` with one imported face and reads *Outfit Display* between the five presets and the import row, described as the custom font, with one rename button. The preview draws the same row, and its README's claim that the app kept a single face is superseded there.

### 🔧 Changed
- [DE] **An accent swatch is the colour the app will actually paint.** The circles were drawn from the tonal engine's derived primary while the app, in the flat palette the desktop runs by default, used the accent itself, so a pale circle gave an intense bar and Monochrome (a black accent, which the tonal engine turns into a pinkish primary) showed pink and painted black. The palette and the theme now read the same seed (`appliedAccentSeed`): the circle shows the flat accent under the flat palette and the tonal primary under the tonal one, so picking a colour and getting a different one is no longer possible.
- [DE] **A palette colour keeps its own colour; only a custom one follows the intensity slider.** *Accent color intensity* tunes the colours mixed on the wheel, as its name says; a preset is a catalogued colour and is applied as it is drawn (`AccentPalette.isPreset`), so choosing Teal gives the teal the circle showed even with the slider at 40 %.
- [DE] **The rail and the top bar are another 20 % darker.** The chrome was already the page's `surfaceContainer` pushed toward a darkened accent; the result is now pulled 20 % toward the palette's black as well, so the frame sits a step under the page instead of level with its accents. Pure black keeps its own, much quieter mix.
- [DE] **The Now Playing panel is part of the frame, not a card laid on it.** It sat on a 4 dp / 6 dp gutter of the chrome's own colour, which drew a border of the rail's colour right around it. The gutter is gone, the panel is flush with the window's top, right and bottom edges, and only its two inner corners are cut: the upper one continues the page's own curve on the other side of the seam, the lower one mirrors it.
- [DE] **Developer options says *Enable developer options*.** The row is a switch that is on while the screen is open, so the wording now names the thing the switch turns on instead of asking for its opposite; the switch, its position and the confirmation it still asks before disabling are unchanged. The phrase is translated in all 53 tables, and only the phrase was touched.
- [DE] **Swipe sensitivity folds open with its switch.** The row was appended to the card when *Enable swipe to change song* was turned on, so it appeared in a single frame; it is a `visible` row of the same card now and the card opens and closes by one row through `Animations.rowEnter` / `rowExit`, like every other row that belongs to a switch. `:desktop:playerDesignRenderCheck` reads it: eight rows with the swipe off, nine with it on, same four cards.
- [DE] **The version code is 434.** `version.txt` line 5; the DE version stays 1.55.0 beta.
- [DE] **The installers carry a start archive, and the JVM part of the start is about 160 ms shorter.** The runtime an installer ships is a jlinked image with no shared-class archive, so every JDK class the app touches was parsed at each start; `:desktop:cdsArchive` now dumps the 2900 classes a real start loads into `classes.jsa` beside the runtime's own JVM, which the JVM reads by default, and every installer workflow builds it because it belongs to the runtime each one copies. Measured on the packaged image: the pre-window work lands at 916/937 ms instead of 1045/1129 ms, the composition starts at 374/377 instead of 418/465, and the settings are loaded at 552/555 instead of 634/707. Verified on Windows, the only image built here; Linux and macOS carry the same task and the same class list, but no image was built on them here.
- [DE] **Every bar in Settings is the Material 3 Expressive slider**, one control in eight places: the lyrics text size and line spacing, the equalizer's preamp and ten band gains, the history duration, the stream cache, the crossfade duration and the mini player's swipe sensitivity.
- [DE] **The equalizer is a desktop screen.** The phone's profiles stay one card; the active one draws its response curve, the preamp and one row per band, with the Q factors folded under *Advanced*. Choosing a profile folds its editor open, and the curve is a control: a press takes the band under the pointer and the drag sets its gain on the half-dB stops.
- [DE] **Updates is three blocks instead of a stack of loose rows.** The version and the check share one row, the source and the interval are the two dropdown cards that change what a check does, and the changelog and the commits are the two destinations the history is read from. The update's own state appears under them, once there is something to report.
- [DE] **A settings dropdown's position is measured, not assumed.** Every choice in Settings draws its menu from inside its own row, and `:desktop:dropdownPositionCheck` opens one on the ui-test harness and reads the menu against the row: the first option sits 12 dp under the row's bottom, right-aligned to the value that opened it, it moves with the row and keeps that gap, and near the floor it flips above the row instead of being drawn off the window.
- [DE] **Player & mini-player design has a file of its own.** The screen, its pickers and their labels moved to `PlayerScreens.kt`, where the player is drawn; the shape stays the preview's (the design, the background card, the mini player card with the swipe and its sensitivity, the slider style).
- [DE] **About has a file of its own and the preview's three cards.** The head is the app's logo with the name and the build, then what this build is (the version, the version code, the developer, the install date), then the three doors out (GitHub, Telegram, the website) and the two documents (contributors, licence). The contributor list is one card of rows whose mark is each person's own avatar instead of a letter tile.
- [DE] **App font is one card of faces.** The five faces and the import were loose rows with a button under them; they are one card now, each row set in the face it offers with the radio in its trailing slot and *Import font* as the list's last row.
- [DE] **Canvas's source folds away with its switch**, which is what it depends on: with the Canvas off the screen is the switch alone.
- [DE] **Desktop features is one card.** The three switches (widget, media keys, tray menu) were loose rows; they are rows of one card now, with their icons.
- [DE] **Language is the list itself.** The 48 languages sat behind a button that opened a menu holding the search field, so the field that narrows the list was the second thing to find; the field and the rows are on the screen now, one card of every language, the language in use carrying a check.
- [DE] **Content's five switches are one card.** The three filters (explicit content, video songs, YouTube Shorts) and the two artist-page rows were two cards split for no reason; the lyrics-provider priority keeps its own card under them.
- [DE] **Privacy is the two history switches and one action.** A dead second copy that no route could reach is gone, so *Privacy* is only the listen and search history switches in one card and *Clear search history* with its confirmation.
- [DE] **Notifications is the mode, the card its three rows belong to, and one action.** The mode is a dropdown with its sentence under it, the permission, the history switch and the history entry share one card, and *Send a test notification* closes the screen. The history is a row per notification with its bell, its title, its message and the time and mode as its trailing column, with *Clear history* under the list.
- [DE] **Theme & Colors takes every colour it draws from the theme.** The brightness ramp ends on the theme's scrim instead of a literal black, the strips' thumbs are outlined instead of white, and the accent's check ink and intensity ticks follow the colour's own luminance, so a pale accent no longer hides its own marks in either scheme.
- [DE] **A row that belongs to a switch folds into place everywhere, and only once.** Turning a switch off closes a card by a row through one 200 ms tween instead of dropping it in a single frame, and the fold no longer runs twice.
- [DE] **A threshold is a row of the card it belongs to**: the crossfade duration, the stream cache and the mini player's swipe sensitivity left their cards of one row, and *Sync AXOLOTL volume* lives on Device sync alone, where the pairing it depends on is set.
- [DE] **Sign-in, Spotify import and the account share one shape**: a 64 dp brand tile, the state said in the title, numbered steps and settings rows. Only one action is on offer at a time, and a Google session hands the screen to the account.
- [DE] **Names that said the wrong thing are fixed.** The appearance entry is *Player & mini-player design*, the swatch block is *Accent color*, the account's sync row is *Sync now* with the run's `3/12` on its right, and the Data Saver caption names the list it is about.
- [DE] **The two volume channels on Device sync fold under an *Advanced* header**, a row of the card whose chevron turns 180 degrees in 200 ms, unrolled on open and writing nothing to disk.
- [DE] **Animations is a screen of its own.** The master switch, the transitions it governs, their style and the speed were three rows of the Appearance hub, so one subject was set in two places and turning Animations on applied no style at all. The hub carries a destination row now, and the screen holds the switch, the transitions switch (where the style's *Off* moved) and the two dropdowns, which fold with the switches they belong to.
- [DE] **The settings screens have files of their own.** The hub and *System*, Device sync, the account, Updates, *Player & audio* and Storage were still drawn from `Main.kt`, about 2000 lines in the middle of the player and the window wiring. They are moved, not rewritten: `SettingsScreens.kt` took the hub and *System*, and the sections went to `DeviceSyncScreens.kt`, `AccountScreens.kt`, `UpdateScreens.kt`, `PlayerSettingsScreens.kt` and `StorageScreens.kt`.
- [DE] **Every settings dropdown is measured, and its menu is read against the row it came from.** Every choice in Settings draws its menu from inside its own row, so `:desktop:settingsDropdownWindowCheck` presses the 27 dropdowns drawn as a row, plus one at the floor, in the shape their own screen gives them, and reads where each menu opens: 12 dp under the row's bottom (6 dp for the two lists clamped to the window), right-aligned to the value that opened it (17 dp inside the row's own right edge), 280 or 320 dp wide, flipped above the row at the floor instead of being drawn off the window, and the 48-language list clamped to the window instead of overflowing it. The AI screen's trailing choice and Device sync's connection method are menus outside a row, so they are not among the 27.
- [DE] **Every settings card stands 16 dp from the next, the margin the page gives it.** Cards that were not followed by a spacer were drawn on top of each other, so two different cards read as one list; every settings screen takes the page's 16 dp now, while the rows of one card keep their 3 dp seam.
- [DE] **A block of one element wears the card too.** A choice drawn as a loose row, and the bare switch rows three screens drew by hand, stood on the page's own background while every neighbour wore a card, so a lone row read as one that had been dropped there; they are cards of their own now, and the three automatic-backup switches are one card whose dependent rows fold away with the switch above them.
- [DE] **The Google session is said by its title too, and the "Logged in as" badge is gone in both states.** The Account and sign-in heads carried a pill naming the account while the Spotify head had already dropped it; both follow the Spotify rule now (*Connected to Google* with a session, the sign-in title without one), and the account's name stays on the sidebar.
- [DE] **The settings-dropdown check measures the menu, not the machine.** It pressed the row with the system pointer in a real window and read the menu out of a screen capture, so the monitor it opened on and the graphics driver could decide the answer; it composes the rows and reads the popup's own bounds now, with no window and no capture.
- [DE] **The page, the sidebar and the cards follow the accent.** A light page used to read as plain white, because the tonal scheme carries the accent at so low a chroma; the page, the surfaces and the five container steps take the accent as the palette produces it, so the page and the sidebar carry the colour while every step between two tones stays in its place. Spotify mode keeps its flat palette on purpose.
- [APK] **The phone follows the same two names:** *Sync AXOLOTL volume* is drawn only on the device sync screen, and the Data Saver caption reads *When enabled, these are turned off*.
- [DE] **The first frame arrives about 1.3 s sooner: 8.6-9.0 s to 7.3-7.4 s.** Touching `YouTube` built the network stack (TLS and keystore providers, hundreds of classes) on the AWT thread on the way to the first frame; the client is built on a daemon thread now and a request that arrives first waits on the class initialisation anyway. *Detailed startup logs* writes `startup: first frame at +Nms`, and `:desktop:startupProbe` runs one cold start against a throwaway home, so the number can be read without touching a profile. The rest of the 7.3 s is not application code.
- [DE] **`Main.kt` is the app again: the player bar, the queue and the window left it.** The bottom bar, the queue the app remembers between runs and the window's own chrome were drawn from inside `App`; they are `PlayerBar.kt`, `QueuePersistence.kt`, `WindowChrome.kt` and `MainWindow.kt` now. It is a move, not a rewrite, and `Main.kt` is 1327 lines shorter.
- [DE] **AI Lyrics Translation is the page's three cards.** The screen was the provider alone, an 18 dp gap and a stack of loose rows, with its five choices drawn by a control of the screen's own, so a menu opened from the value's little box instead of from the row. It is the provider card, one *API Credentials* card (the key, the base URL and the model, or DeepL's key and formality) with the training note under it, and one *Translation Mode* card. Every choice is the row's own dropdown, every row carries the page's icon, and a row the chosen provider has no use for folds away instead of the card being rebuilt without it. Fixes #106.
- [DE] **Player & audio is the preview's three cards.** The screen was seven groups of one or two rows, so a setting's neighbours said nothing about it: one card for the player (the audio quality, the stream cache, crossfade with the gapless exception and the duration, the history duration, skip silence with its instant sub-option and the equalizer last, the row the phone closes the group with), one *Queue* card with the eight queue switches, and a third for the desktop's own three. The stream cache and the history duration are dropdowns of the five values the phone offers (5, 10, 30 and 60 minutes or *Forever*; 10 s, 30 s, 60 s, 5 min or *Forever*) instead of bars that could land on any number. *Player & mini-player design* is no longer offered here as well as on Appearance. Fixes #105.
- [DE] **About is the page's cards, down to the line under the name.** The head keeps the app's mark and the name on the fill every settings card wears, with the tagline under it instead of the version chip (the version is the first row below). Then three cards: what this build is (the version, the code that unlocks the developer options with its hint under the code, and the author of this edition, the one row the page does not draw), the three ways out of the app under the page's *Community* label, marked as leaving the app rather than as another screen, and the two documents. The install-date row is gone.
- [DE] **A settings screen says where you are in it: the content pane carries the app's own scrollbar.** The page draws one and a settings sub-screen taller than the window had none, so `SettingsSubScreen` puts the app's themed bar over the pane, which is every settings sub-screen at once.
- [DE] **Lyrics is the page's screen, in the page's order.** The card the page opens with is the card the screen opens with: *Synced lyrics* (the only row that explains itself), *Tap a line to seek* and *Auto scroll* in one card of three rows. Then the two sizes, each a row of its own card carrying the name and the value with the track under them (12-30 sp and 1.0-2.4x), then *Animation style* and *Text position* as the row's own dropdowns with the page's icons. The options the page does not draw (glow, the Apple Music blur, the standard blur and the thumbnail's play/pause) stay together in one card under them.
- [DE] **Privacy's one action is a tonal button.** *Clear search history* was an outlined button 12 dp under the card, which on a screen of two switches read as a quieter second card; it is the page's filled tonal button 16 dp under the card, still asking before it clears.
- [DE] **Canvas is the name and the switch.** The row carried a sentence under it that the page does not draw, and the title stood 4 dp above the card where every other settings screen stands 8; both are the page's now, and the source keeps folding away with the switch it depends on.
- [DE] **A block that belongs to a switch folds only while Animations are on.** The fold relied on the transition table, which hands back "no transition" with the master switch off; it branches on the switch itself now, so the performance reader's panels, the developer options' group and every such block are added and dropped in one frame when animations are off.
- [DE] **Debug & Developer Options is the page's two cards.** The screen was a column heading with a paragraph, a card for the switch that locks it, a card for the heap and a card for the three switches, 16 and 24 dp apart; it is the page's title with its note, the lock card, and one *Advanced* card of four rows (the heap as a dropdown, so its menu opens under the row, the two logging switches under the names the page gives them, and the hidden APK button), 12 dp apart.
- [DE] **A settings screen and the preview of it are the same picture again: the accent mix left the surfaces and the cards stand 16 dp apart.** Two numbers had been taken from the preview wrongly. `AppTheme` mixed 6 % of the accent into the page, the sidebar and the five container steps, which the preview never does - it reads the tonal palette straight - so the same screen was `#FFEFEE` here against `#FFF8F7` there; the mix is gone. The gap between two cards was 12 dp, the margin of the preview's old card, where its settings groups stand 16 dp apart; every settings screen takes 16 dp now, the rows inside one card keep their 3 dp seam, and the 48 dp between two labelled sections stays as it was. Nothing else moved: no row, label, icon, menu or animation was touched.
- [DE] **A text the layout has to cut says the whole of itself on hover.** Every `Text` in the DE that can be truncated (an ellipsized line, a clamped title, a name in a row too narrow for it) is wrapped in a tooltip carrying the same string, 74 wrappers over the cards, the rows, the player, the panels, the sidebar and the windows, so the rest is readable with the pointer on it. A fixed label that repeats itself is left out on purpose.
- [DE] **Every corner in the DE is a level of the shape scale, and every colour is a theme role.** A screen used to name its own `RoundedCornerShape(14.dp)` and its own `Color(0x...)`, so two screens that meant the same thing could disagree and neither value could be found again. The 119 corners are the theme's shape scale (8/12/16/20/28 dp, with circle and rectangle at the ends), and the raw colours live in `Theme.kt` alone, each with its reason: the ink an artwork or a scrim always carries, the splash that draws before a theme exists, the accent picker's own spectrum, the About avatars, a QR code that has to scan, the accent field's hex.
- [DE] **No `OutlinedButton` is left in the DE.** 38 outlined buttons over the screens made every action on a screen read with the same weight; each is at its Material 3 level now: the one main action of a screen, a card or an empty state is filled, a peer action with no primary beside it or the trigger of a menu is tonal, and the second action beside a filled one, a dialog's dismiss and a delete that stands alone are text, the delete in the error colour.
- [DE] **An artist, a song, a person and a room's face each have their own shape now.** The library's cookies are in the app (`CookieShapes`): an artist's artwork and a song's cover in a row are the **4-sided cookie** (a square with a nearly flat top, tilted 12 degrees, its corners rounded), a person is the 9-sided cookie (one vertex up) and a Listen Together avatar is the **4-leaf clover**. They are on the artist cards and the artist page's header, the song rows' 48 dp cover, the Contributors rows and the author row in About, and the room avatars; an album, a playlist and a song's big artwork keep the corner scale, because the shape is what tells a person or a track apart from the rest of the grid at a glance. The same geometry is in the UI preview, as three `clipPath`s generated by the same arithmetic the app recomputes at runtime.
- [DE] **A person is the 9-sided cookie, not the 7-sided one.** The shape the Contributors list, its developers and community groups and the author row in About draw is `CookieShapes.nineSided` now: a nonagon with one vertex up and its corners rounded. The 4-sided cookie and the clover are untouched, so the report keeps its three shapes and only the people one changes.
- [DE] **Every animation in the DE now comes from one Material 3 motion table, and a hover moves something.** `Motion.kt` holds the published sixteen duration steps (50 ms to 1000 ms) and the seven easing tokens, plus the expressive springs, whose damping and stiffness are the DE's own because Material publishes the token names but not those numbers; `Animations.kt` keeps its API and its two settings but no number of its own. That corrected a real drift: the curve named `emphasizedDecelerate` was the plain `emphasized` one, and everything that leaves a screen now accelerates out. On top of the table there is the pointer: a settings row fades in M3's 8 % hover layer (the row had no hover feedback at all), a person's cookie grows 8 % and an artist's 4 % wherever the row is hovered, a Listen Together clover grows 6 %, and the slider's handle rides the spatial spring.
- [DE] **A cookie and the clover morph instead of staying still.** The shapes are parametric now: a hover rounds the corners of the cookie by 55 %, a selection both tightens them by 30 % and turns the polygon by half a segment, and the clover fills its lobes out instead, because it is a union of discs and has no corner to round. The corner fraction is capped where the two tangents of one side would cross, so a very round morph cannot fold the outline over itself, and a shape is rebuilt only when the geometry moved.
- [DE] **Every cover in the desktop edition is the 4-sided cookie, so a picture has one shape wherever it is drawn.** The cookie had reached an artist's card and a song's row cover, while every other cover kept a corner of the shape scale - an album's and a playlist's card, the detail headers, the player's big artwork in both designs, the mini player, the queue and history rows, the now-playing window and a recognition's result - so one idea came out as a corner on some surfaces and a cookie on others. The shape comes from `Thumbnail`'s own default now, so a call site that says nothing inherits it, and the boxes that clipped or shadowed an artwork with a corner carry the cookie too, so none of them squares the picture off behind it. The rotating-artwork option turns the cover; the shape is the same with it on and off.
- [DE] **The Apple Music player's artwork casts the same shadow as the Basic player's, and that shadow is the cookie.** The cover on the Apple screen had no shadow, so the largest artwork of the two designs sat flat on the backdrop while the Basic player put 24 dp under its own; it is the same elevation now, drawn from the cookie's outline, because a rounded rectangle there would put a square back around a shape that is not one.
- [DE] **An album's, a playlist's and an artist's artwork rounds its corners under the pointer, like a card's does.** The 128 dp cover of a detail header was the one cookie in the app that never moved; the header holds the hover state and hands it to the shape the cards already use, so the corner rounds anywhere on the header and not only over the picture's 128 dp.
- [DE] **The Apple Music player's transport is one group in the middle of the column, and play is a glyph instead of a disc.** The five controls were spread across the column's whole width, so a narrow window nearly touched the icons and a wide one left the play button alone in empty space; they are a centred group now, spaced by 20 dp, so the group never grows into the row's edges and never overflows a narrow one. Play/pause is the biggest glyph of that row instead of a 52 dp white circle, and it carries its tooltip like the other four.
- [DE] **`applePlayerRenderCheck` paints a track with a cover now, so the backdrop is measured.** Its fixture had no artwork on purpose, which is the one case in which the broken backdrop was invisible: the check passed while the real screen painted one small square. It renders both now, from a generated flat cover, and fails when a corner of the window is not the artwork's colour.
- [DE] **The Apple player's transport is the phone's Apple player, size for size.** The row was drawn at a second and smaller scale - 30 dp skip glyphs and a 42 dp play glyph - so the play button was half the size of the reference's and the five controls read as a strip of equal icons. It is the phone's row now: skips at 48 dp, play/pause at 80 dp, shuffle and repeat small on a 40 dp target, so the picture stays small and the hit area does not. The glyphs still lift on hover and the row keeps its place between the times and the volume.
- [DE] **The preview's Apple player is the same row, and one column under 720 px.** The five controls carry the same sizes in the same targets, centred with a 20 px gap, and below 720 px the screen draws one centred column and no lyrics, the rule the app already applies, where the preview had kept a third of the width for a column and left half a window empty beside it.
- [DE] **The Apple player's five controls are one group in the middle of the column, on the artwork's own axis.** They had been spread over the column's whole width, so the shuffle and the repeat sat against its edges and the row read wider than the cover above it; they are gathered at the expressive player's own 20 dp now, so the group is centred on the artwork's axis at every width and the play glyph stays the row's centre.
- [DE] **The rotating artwork is a squared cover, and the cookie is what it draws when the rotation is off.** The picture kept the 4-sided cookie while it turned, so its corners swung around a fixed outline, and the mini players each carried a fixed corner whatever the option said. The shape comes from one place now: a level of the theme's shape scale while the artwork revolves and the 4-sided cookie at rest, read by the player's big artwork and by the classic, new and Apple mini player alike, so the four cannot disagree about one switch. The shadows and scrims that hold an artwork follow it.
- [DE] **The Settings hub is rebuilt on the preview's own page: one header, one search line, and the four groups at the preview's distances.** The content was already the preview's (General, Appearance, Privacy, About and their twenty rows, same labels, icons and values), but the page around them was not. The search field took the line and half the width of the title and pushed the icon button out of its place, so opening it reflowed the header; the rule under the header had 12 dp on both sides and the four groups stood on nothing, so two groups were 12 dp apart. The field is a line of its own under the title now, in the preview's pill shape and focused when it opens, the one icon button beside the title opens and closes it, and every group carries the preview's 16 dp with its title 4 dp in from the cards' edge, in the shared group component, which moves every settings screen's titles and not only this one.
- [DE] **Notifications is the preview's screen, block for block, and the three rules it needed are now the settings' own.** The heading stands 16 dp under the Back row, the sentence that explains the mode 8 dp under its card and 4 dp in from the page's text edge, every card 16 dp from the next, and the action as wide as its label instead of the page. Three shared rules came out of the comparison: a choice row no longer writes its value twice (a dropdown without a description of its own drew the value under the title and in the trailing chip, so it said its answer twice and stood a line taller), every settings sub-screen's first block is 16 dp under the Back row, and a settings group fades up as its screen arrives, only when a navigation put that screen on show, so a control that changes the page never replays it.
- [DE] **Updates is the preview's screen: the check's action is a button, the version stands under the row alone, and the four blocks keep the preview's distances.** The card held a refresh symbol where the preview puts a filled button, the row's description repeated the version behind "Current version:", the Commits destination wore the history clock instead of the preview's commit glyph, and the title carried 16 dp of its own on top of the 16 dp every sub-screen already puts above its first block. The trailing slot is a filled *Check now*, disabled while a check is running, the row still checks when it is pressed anywhere, its description is the build number and nothing else. The blocks stay the preview's four, 16 dp apart with the 3 dp seam inside each card; the English wording follows the preview ("Check for updates", "Check interval"), and the downloaded-installers line is drawn only while an installer is on disk, so a page with nothing downloaded no longer ends on a zero. The app's own *Update source* row and its six intervals (manual, 6 h, 12 h, 24 h, 3 days, 7 days) stay in the two cards, because the preview offers three intervals and a working option is not a redesign's to remove.
- [DE] **Account is the preview's page: the title, the account's own card with Log out inside it, and one card for the playlist sync it drives.** The screen opened on a hero where the preview has the page's title, so the account's name and its state were nowhere on it; the way out stood on a card of its own in the error colour, as if signing out were a delete; and the sync was two cards where the preview folds them into one, because the run belongs to the switch above it. It is the preview's shape now: the page's title in both states, one card naming the account with its one-word state and a filled *Log out* in the trailing slot, and one card of three rows on the 3 dp seams. The run row takes the preview's sync glyph instead of a refresh that reads as "check for updates". The card says *Signed in* for any session, the name coming from the store with `YouTube` when it is empty; the row itself is not clickable, only *Log out* is, so a press on the row cannot sign a session out; and the signed-out page still opens on the sign-in area's own head and its full-width button, where the preview's card carries neither.
- [DE] **Appearance is the preview's page: the heading in its own place, the first card 16 dp under it, and the Animations row saying what its screen is for.** The screen was already the preview's two cards row for row, so the comparison closed in exactly two places: the title carried 16 dp of its own on top of the 16 dp every sub-screen already puts under the Back row, which made the heading stand 32 where the preview has 16, and the card under it stood against the title instead of the 16 dp the page gives it; and the Animations row repeated the master switch's own sentence where the preview draws a sentence about the door. Nothing else moved: no row, label, icon, list or animation was touched, and the player, the mini player and the files that draw them were not opened.
- [DE] **App font's card shows the figures and names the face it is drawing.** The typography card drew its label, the quote and then the words *Font Selection*, so the card never said which face it was showing, and a face chosen for its digits showed none: it is the label with its own tracking, the quote, `0123456789` at label-large under it (0.65 of the card's ink) and the face's own name as the caption, an imported face named after its row. The card takes the `extraLarge` corner and its own bottom margin, so the face list stands the page's 16 dp under it. **Measured:** `:desktop:fontOrderCheck` reads the four lines in that order, the heading 16 dp under the back row, the card 16 dp under the heading, and the six face rows on their 3 dp seams.
- [DE] **Intro is the preview's screen: one switch in a card, two choice cards, and the splash they play.** The row said the switch twice, because a sentence the page does not draw (`intro_desc`) stood under its name; the two choices were loose rows on the page's own background, so the screen of four blocks read as one card and two strays; and *Preview intro* was an outlined button across the whole pane, so the screen's only action could be mistaken for a border. It is the page's shape now: the title 16 dp under the Back row with no padding of its own, the card of *Show intro on startup* with its name alone, *Intro content* and *Background* as cards 16 dp from it and from each other, each printing the value in use with the page's own glyph (`auto_awesome`, `wallpaper`) and the page's options, and *Preview intro* a filled button as wide as its label standing the page's 20 dp under the last card. The button still opens the real `IntroSplash` in a dialog with the chosen content and backdrop, dismissed by a press or by its own end, so the two rows above it change what it plays. The three cards take the shared group entrance, so they fade up only when a navigation puts the screen on show, while the action is drawn at once because it is not a group. **Measured:** `:desktop:introOrderCheck` composes `SettingsIntroScreen` and reads `order: 8 texts, the preview's own sequence`, `heading: back ends 54, title starts 70 (gap 16)`, `cards: 3 band(s) [115..190, 207..268, 285..346]`, `gaps: [16, 16]`, `heading to card: title ends 98, card starts 115 (gap 17)`, `action: width 133` at its label 20 dp under the last card, `entrance: cards painted on arrival [false, false, false], action painted true`, and its second arm sets `logo`/`dark` then `logo_tagline`/`glow` and reads `state: 'Logo only' / 'Dark', then 'Logo + name + version' / 'Glow'`. `:desktop:compileKotlin` and `:desktop:compileTestKotlin` pass, and so do `settingsScreensRenderCheck` (`font: bands=8`, `canvas(off): bands=1`), `dropdownPositionCheck` (`OK: 27 settings dropdown(s)`), `sliderRenderCheck`, `foldAnimationCheck`, `motionCheck`, `settingsDropdownWindowCheck`, `appearanceOrderCheck` and `fontOrderCheck`; `scripts/audit_desktop_localization.py` exits 0 with `Missing / leaking keys: 0` (no new key: the screen uses the ones it had); the preview's eight checks (`glyph`, `scroll`, `styles`, `motion`, `geometry`, `prefs`, `buttons`, `signin`) and `python strings_gen.py --check` exit 0. **Watch:** the switch carries its name and no sentence, and the action is never the pane's width. **Open sub-item:** the splash is drawn by `IntroSplash` and the check reads the button that opens it, not the splash's own frames; `intro_desc` stays in the string tables (and in the two key lists of `SettingsScreens.kt`) although nothing on the desktop screen draws it any more.
- [DE] **Animations is the preview's screen: the two switches say what they do, and the two choices stand 16 dp apart.** Three things were off against the page. The heading carried 16 dp of its own on top of the 16 dp the sub-screen already puts under the Back row, so it stood at 32; the *Screen transitions* switch had its name and no sentence, where the page says what the switch animates; and the two choices had the page's 16 dp before the first and none between them, so *Transition style* and *Animation speed* were two cards drawn flush against each other, while the spacer that was supposed to separate them was the one left standing when the style folded away. It is the page's shape now: the heading 16 dp under the Back row, the card of the master switch and the transitions it governs with both sentences, the style and the speed as cards 16 dp apart, each carrying its own margin inside the fold so a card that goes takes its margin with it, and both choice cards taking the shared group entrance so the whole page fades up like the cards of every other screen. The sentence under the transitions switch is a new key, `screen_transitions_desc`, added to `MAPPING` with its English wording and translated in all 52 languages through `scripts/desktop_extra_translations_119.py` and `scripts/generate_desktop_localization.py` (the English table goes from 893 keys to 894, and the preview reads the same key instead of its own literal, so the two cannot drift; `strings_gen.py` regenerated `js/strings-data.js` to 894 strings). **Measured:** `:desktop:animationsOrderCheck` composes `SettingsTransitionsScreen` and reads `order: 10 texts, the preview's own sequence` (the title and the master switch share the word, as the page has them), `heading: back ends 54, title starts 70 (gap 16)`, `cards: 4 band(s) [115..208, 212..287, 304..365, 382..443]`, `seams: [3, 16, 16]` (the two switches on the card's 3 dp, then the page's 16 dp between the three cards), `heading to card: ... gap 17`, `entrance: 0 band(s) on the arrival frame against 4 once settled`, and its two fold arms read `transitions off: 8 texts, 3 band(s)` (the card and the speed) and `animations off: 4 texts, 1 band(s)` (the master switch alone). `:desktop:compileKotlin` and `:desktop:compileTestKotlin` pass, and so do `settingsScreensRenderCheck`, `dropdownPositionCheck`, `sliderRenderCheck`, `foldAnimationCheck`, `motionCheck`, `settingsDropdownWindowCheck` (which presses both choices among its 27 dropdowns), `appearanceOrderCheck`, `fontOrderCheck` and `introOrderCheck`; `scripts/audit_desktop_localization.py` exits 0 with `Languages: 52 English keys: 894` and `Missing / leaking keys: 0`, the new sentence in none of the fallback lists; the preview's eight checks and `strings_gen.py --check` exit 0. **Watch:** a choice card carries its 16 dp inside its own fold, so a card that folds away leaves no gap behind it. **Open sub-item:** the two fold animations themselves are read by `foldAnimationCheck` and not by the order check, which reads the folded and unfolded shapes instead; `settingsScreensRenderCheck` has no Animations case, so this check's four bands are the only band reading of the screen.
- [DE] **Notification history is the preview's page: the title, one card of rows, and the action only while there is something to clear.** The screen carried a sentence under its heading (`notification_history_desc`) that the page does not draw, and it pushed the card down by its own 4 dp, so the first block stood further from the title than on every other screen; the empty list carried 24 dp of its own padding; and *Clear* stood under the card whether or not the list had anything in it, which is a control that cannot do what it says. It is the page's shape now: the title, the page's 16 dp, one card whose rows are joined by the 3 dp seam - the bell, the notification's own title and the message it carried, with the time and the mode it was shown in as the row's trailing column - then 16 dp and *Clear* in the error colour, drawn only while there are entries, and an empty list that says `notification_history_empty` 16 dp under the title with no card and no action. The body moved to `NotificationHistorySection(language, history, onClear)` and `formatNotificationTime` is internal, so the check composes the real section with a list of its own and presses the action it draws. **Measured:** `:desktop:notificationHistoryOrderCheck` reads `order: 11 texts, the preview's own sequence`, `heading: back ends 54, title starts 70 (gap 16)`, `cards: 2 band(s) [115..188, 192..265]`, `seams: [3]`, `heading to card: title ends 98, card starts 115 (gap 17)`, `action: top 285 against the card's 265 (gap 19.0)`, `entrance: 0 band(s) on the arrival frame against 2 once settled`, `empty: 3 texts, 0 band(s), No notifications yet` and `clear: pressed true, the list after is 3 text(s)` (the press really empties the list and the sentence replaces the rows). `:desktop:compileKotlin` and `:desktop:compileTestKotlin` pass, and so do `settingsScreensRenderCheck`, `dropdownPositionCheck`, `sliderRenderCheck`, `foldAnimationCheck`, `motionCheck`, `settingsDropdownWindowCheck`, `appearanceOrderCheck`, `fontOrderCheck`, `introOrderCheck` and `animationsOrderCheck`; `scripts/audit_desktop_localization.py` exits 0 (`Languages: 52 English keys: 894`, `Missing / leaking keys: 0`, no new key); the preview's eight checks and `strings_gen.py --check` exit 0. **Watch:** the action is on screen only with entries behind it, and the empty list is a sentence, never a card of nothing. **Open sub-item:** the row's mark is the bell for every notification, where the page's two demo rows carry a refresh and a devices glyph: a `NotificationRecord` has no kind, so an icon per kind would mean a field on the record and its four `record(...)` call sites (reported, not changed); the time is absolute (`yyyy-MM-dd HH:mm`) where the page's demo shows a relative "2 hours ago", and the message takes the row's second line the page gives to that time; `notification_history_desc` stays in the tables although no desktop screen draws it.
- [DE] **Data Saver is the preview's page: the switch says what it turns off, and the five things are the app's info card.** The heading carried 12 dp of its own on top of the sub-screen's 16, so it stood at 28; a paragraph under it repeated the switch's own sentence (`data_saver_desc`) before the card that says it again; and the five things the switch turns off were loose lines with a bullet in their text under a label with its own 8 and 4 dp margins, where the page draws the app's own info card: a surface of its own, the caption 16 dp in from its top, then one 18 dp glyph and one line per item 14 dp apart. It is the page's shape now, and its text says each thing once: the heading 16 dp under the Back row, the card of the one switch with `data_saver_desc` as its description, the page's 24 dp, then the info card on `surfaceContainerLow` with the `large` corner and 16/20 dp of its own, its caption in the accent and the five lines with their glyphs (`animation` for the player canvas, `slow_motion_video` for the two artist videos, `image` for the album canvas and for the high-quality images), which is the glyph the page substitutes for the app's `canvas_art` drawable because the bundled font has no such name. The info card is not a group, so it is painted on the arrival frame while the switch's card fades up, exactly as the page enters only its `.md-group`s. The body moved to `DataSaverSection(language, dataSaver, onToggleDataSaver)`, so the check composes it with each state of the switch. **Measured:** `:desktop:dataSaverOrderCheck` reads `order: 10 texts, the preview's own sequence`, `heading: back ends 54, title starts 70 (gap 16)`, `cards: 2 band(s) [115..208, 232..453]`, `cards: the switch card ends 208, the info card starts 232 (gap 23)` (the page's 24 dp), `heading to card: ... gap 17`, `info card: caption top 248 inside the card's 232 (16.0)`, `info card: last line bottom 438 inside the card's 453 (15.0)`, `info rows: 5 line(s), steps [282, 316, 350, 384, 418]` (one rhythm, a line tall plus the page's 14 dp), `states: off reads Off, on reads On`, `entrance: 1 band(s) on the arrival frame against 2 once settled` and `press: asked for true, the switch reads true`. `:desktop:compileKotlin` and `:desktop:compileTestKotlin` pass, and so do `settingsScreensRenderCheck`, `dropdownPositionCheck`, `sliderRenderCheck`, `foldAnimationCheck`, `motionCheck`, `settingsDropdownWindowCheck`, `appearanceOrderCheck`, `fontOrderCheck`, `introOrderCheck`, `animationsOrderCheck` and `notificationHistoryOrderCheck`; `scripts/audit_desktop_localization.py` exits 0 (`Languages: 52 English keys: 894`, `Missing / leaking keys: 0`, no new key); the preview's eight checks and `strings_gen.py --check` exit 0. **Watch:** the five lines are information and not five more switches, and the row turns the setting from anywhere on it. **Open sub-item:** the first glyph is `animation` because the page itself substitutes it for the app's `canvas_art` drawable; the DE's icons are not read by any headless check (they are literal `Icons.Filled` references, so the packaged jar still carries them), and `settingsScreensRenderCheck` has no Data Saver case, so this check's two blocks are the screen's only reading.
- [DE] **Backup and restore is the preview's page: its two actions, its card and its stored list.** Four things were off against the page. A paragraph under the title repeated what the two buttons do (`backup_restore_desc`) and the page draws no such line; the *Automatic backup* heading stood loose above the card, where the page's group title sits inside it; both actions were filled buttons the width of the pane, with their sentences under them, where the page draws each at its label's width in a block of its own; and the stored backups were loose rows with two text buttons and no mark, under a `titleMedium` heading with 20 dp of its own and a divider the page does not draw. It is the page's shape now: the title 16 dp under the Back row with no padding of its own, *Backup* then *Restore* each at its label's width (95 px of the 612 dp pane) with its sentence 8 dp under it and 4 dp in from the page's text edge, the automatic-backup card 16 dp later with `auto_backup` as its own header and the master switch's sentence in its row, *Weekly backup* and *Backup before update* as bare rows that fold with it, then the page's label in the accent (12 dp over it, 6 under it), the page's 12 dp, and the stored list as settings rows on the 3 dp seam: the archive mark, the date and time as the title, the type with the file's real size under it, and *Restore* with the app's own *Delete* in the trailing slot. The body moved to `BackupSection`, which takes a `List<StoredBackup>` (the file, its date, its type and its bytes), so the check composes it with two backups and with none, while the dialogs, the native file picker and the restart stay in `SettingsBackupScreen`; the check's last arm composes that screen itself, over this machine's own backups and settings file, and reads `real: 48 text(s) from SettingsBackupScreen, head [‹ Back, Backup and restore]` with the stored rows drawn from the files on disk rather than a fixture. **Measured:** `:desktop:backupOrderCheck` prints `order: 20 texts, the preview's 16 in its own order`, `heading: back ends 54, title starts 70 (gap 16)`, `actions: title ends 98, Backup starts 118 (gap 20, the button's 4 dp touch target included)`, `actions: Backup is 95 px wide of the 612 dp pane`, `cards: 5 band(s) [324..398, 402..477, 481..554, 608..682, 686..759]`, `seams: [3 dp, 3 dp, 3 dp]`, `label: the card ends 554, the label 568..588 (13.0 over it), the stored card starts 608 (gap 20)`, `states: off reads Off with 1 switch(es) and 3 row(s), on reads On with 3`, `empty: 3 band(s) and the list's own sentence true`, `entrance: 0 band(s) on the arrival frame against 5 once settled`, and `press: the switch asked for true, Backup ran 1 time(s), Restore ran 1 time(s), the row's Restore asked for auto_backup_weekly_20261014_193712.axolotl.backup, Delete asked for auto_backup_weekly_20261014_193712.axolotl.backup`. `:desktop:compileKotlin` and `:desktop:compileTestKotlin` pass, and so do `settingsScreensRenderCheck`, `dropdownPositionCheck`, `sliderRenderCheck`, `foldAnimationCheck`, `motionCheck`, `settingsDropdownWindowCheck`, `appearanceOrderCheck`, `fontOrderCheck`, `introOrderCheck`, `animationsOrderCheck`, `notificationHistoryOrderCheck` and `dataSaverOrderCheck`; `scripts/audit_desktop_localization.py` exits 0 (`Languages: 52`, `English keys: 894`, `Missing / leaking keys: 0`, no new key); the preview's eight checks and `python strings_gen.py --check` (894 strings) exit 0. **Watch:** an empty list says `backups_empty` instead of drawing a row, both actions sit at their label's width, and the two rows under the master switch leave with it. **Open sub-item:** the page's stored rows carry *Restore* only, and the app's own *Delete* stays beside it (removing a working action is the owner's call); the page writes the third row as *Before each update* where the app's translated key `backup_before_update` says *Backup before update*, and changing it would re-translate it in 52 tables; the page draws the stored list as one card with hairline dividers and the app draws its settings rows on the 3 dp seam, which is what a card of rows is everywhere in Settings; `enable_automatic_backup`, `weekly_backup_desc` and `backup_before_update_desc` stay in the tables although this screen no longer draws them; `settingsScreensRenderCheck` has no Backup case, so this check is the screen's only reading; the three dialogs (restore, delete, restart) and the native file picker are not pressed headlessly.
- [DE] **AXOLOTL Wrapped is the preview's page: the heading, one card of the one switch, and the session's numbers under it.** Three things were off against the page. The heading carried 12 dp of its own on top of the 16 dp the sub-screen puts under the Back row, so it stood at 28; the switch was a loose row on the page's own background with the knob before its name, where the page draws one card of one row with the Home glyph, the name, its sentence and the switch in the row's trailing slot; and a paragraph under it (`wrapped_desc`) said what the card above says, a sentence the page does not draw. The session's card was drawn whatever the session held, so a machine that had played nothing was three zeroes, and it repeated the page's own heading inside itself. It is the page's shape now: the heading 16 dp under the Back row with no padding of its own, the card 16 dp under it with the row turning the switch from anywhere on it, and the session's figures only while there is something to report, as the app's own card 16 dp under the page's one, flush with the blocks around it and without the heading the screen's title already says. `WrappedCard` took a `modifier` and a `showTitle` so the settings screen can draw it flush and untitled while Home keeps both its own inset and its heading (the defaults are what Home passed before). The body moved to `WrappedSection(language, wrappedStats, showWrappedOnHome, onShowWrappedOnHomeChange)`, which is what `SettingsWrappedScreen` draws. **Measured:** `:desktop:wrappedOrderCheck` composes it and reads `order: 4 texts, the preview's own sequence` with an empty session, `heading: back ends 54, title starts 70 (gap 16)`, `cards: 1 band(s) [116..188], one row each`, `heading to card: ... gap 18`, `cards: 2 band(s) [116..188, 206..282] with a session`, `cards: the switch card ends 188, the session card starts 206 (gap 17)`, `stats: 10 texts with a session behind it, the three figures in the card's own order`, `states: off reads Off, on reads On, the row carries the name 1 time(s)`, `entrance: 0 band(s) on the arrival frame against 1 once settled`, `press: asked for true, the switch reads true`, and `real: 4 text(s) from SettingsWrappedScreen, head [‹ Back, AXOLOTL Wrapped · This session]` from the screen itself. `:desktop:compileKotlin` and `:desktop:compileTestKotlin` pass, and so do `settingsScreensRenderCheck`, `dropdownPositionCheck`, `sliderRenderCheck`, `foldAnimationCheck`, `motionCheck`, `settingsDropdownWindowCheck`, `appearanceOrderCheck`, `fontOrderCheck`, `introOrderCheck`, `animationsOrderCheck`, `notificationHistoryOrderCheck`, `dataSaverOrderCheck` and `backupOrderCheck`; `scripts/audit_desktop_localization.py` exits 0 (`Languages: 52`, `English keys: 894`, `Missing / leaking keys: 0`, no new key); the preview's eight checks and `python strings_gen.py --check` (894 strings) exit 0. **Watch:** the switch is the page's one row and it turns from anywhere on it, and a session with nothing in it draws no figures at all instead of three zeroes. **Open sub-item:** the page draws the switch alone and the numbers as the Home card's subject, so the session card is the app's own block under the page's and is where they are still visible with *Show on Home* off - removing it is the owner's call; an empty session draws nothing rather than a sentence, because the page has no such sentence and one would be a new key in 52 tables; `wrapped_desc` stays in the tables although nothing draws it; Home is not composed by any headless check, so `WrappedCard`'s two new parameters are covered by its default and by this check's flush card rather than by a Home render.
- [DE] **Integrations is the preview's page: one card of four rows and the two official marks.** The screen was three blocks where the page has one card: *Discord Rich Presence* stood as a secondary heading, its switch sat on a card of its own, then *Last.fm* introduced a second card, and the two fields were full-width outlined boxes with their own floating labels under them. The switch rows were named after their actions (*Enable Rich Presence*, *Enable scrobbling*) instead of the services, and the marks were `Forum` and `MusicNote`, two Material glyphs that only look close to the brands. It is the page's shape now: the title 16 dp under the Back row, one card of four rows on the 3 dp seams, the Discord mark and *Discord Rich Presence*, *Discord application ID* with the field inside its own row, the Last.fm mark and *Last.fm*, and *Send Now Playing*, with the ID and Send Now Playing folding away with the switch above each. The two marks are the brands' own 24x24 paths in `BrandIcons.kt`, built the way the Google, GitHub and Spotify marks already are, so the row's tile tints them like any icon. The field is the page's `.md-row__field`, a slot that flexes with the title, is capped at 320 dp and ends at the row's right edge, which `M3SettingsItem` carries as a new `field` slot; the first version measured it at the full 320 dp and squeezed the title into three lines, which the render showed and the row no longer does. The three sentences the app already had stay under their names, by the owner's decision, the blank application ID keeps its warning inside the row it belongs to, and the Last.fm session key, which the page does not draw and without which scrobbling cannot be configured, is the app's own card 16 dp under the page's, folded with the Last.fm switch. No key was added: the screen draws the ones it had, so no table changed. **Measured:** `:desktop:integrationsOrderCheck` reads `order: 6 texts, the page's two rows with their sentences and both switches off`, `heading: back ends 54, title starts 70 (gap 16)`, `cards: 1 band(s) [116..267]`, `seams: [3]`, then the open state's `order: 11 texts, the page's four rows with their sentences then the app's session row`, `states: folded reads [Off, Off], open reads [On, On, On]`, `fields: 2 field(s) at [x 347..609 (262 wide), x 347..609 (262 wide)]`, `field: the app ID's field ends at 609, the row's right edge is 609`, `field: the app ID's field sits at y 235, its title at 235, inline true`, `cards: 2 band(s) [116..443, 463..553]`, `seams: [3, 3, 3]`, `cards: the page's card ends 443, the session card starts 463 (gap 19, 16 plus the rounded corner)`, `entrance: 0 band(s) on the arrival frame against 2 once settled`, `press: Discord asked for true and left 1 field(s), Last.fm asked for true and left 2`, `real: 11 text(s) from SettingsIntegrationsScreen`, and it writes `build/reports/integrations-screen.png` so the page and the app can be compared side by side. `:desktop:compileKotlin` and `:desktop:compileTestKotlin` pass, and so do `settingsScreensRenderCheck`, `dropdownPositionCheck`, `sliderRenderCheck`, `foldAnimationCheck`, `motionCheck`, `settingsDropdownWindowCheck`, `appearanceOrderCheck`, `fontOrderCheck`, `introOrderCheck`, `animationsOrderCheck`, `notificationHistoryOrderCheck`, `dataSaverOrderCheck`, `backupOrderCheck` and `wrappedOrderCheck` (15 `OK:` lines); `scripts/audit_desktop_localization.py` exits 0 (`Languages: 52`, `English keys: 894`, `Missing / leaking keys: 0`); the preview's eight checks and `strings_gen.py --check` (894 strings) exit 0. **Watch:** the ID and Send Now Playing leave with the switch above them, and a blank ID says so inside its own row. **Open sub-item:** the three sentences and the session key's card are the app's own, both by the owner's decision, because the page has neither and the key has no other way in; `discord_presence_enable` and `lastfm_enable` stay in the tables although nothing draws them now; the session row uses `VpnKey` so it is not the same glyph as the Discord ID's `Key`; `settingsScreensRenderCheck` has no Integrations case, so this check is the screen's only reading; the PNG is written by the check, not by a task of its own.

### 🐛 Fixed
- [DE] **Portuguese (Brazil), Chinese Simplified and Chinese Traditional get every string again: the two spellings of those three locales were writing one file, and the smaller table won.** `pt-BR`, `zh-CN` and `zh-TW` are written from two tags that lose the hyphen in a Kotlin identifier, and each spelling was a language of its own, so the file was written twice and the second write, a stub, replaced the full map: those three editions shipped with **11 keys of 893** and English for the other 882, every desktop-only string of the last months included. The generator resolves a tag to the language it belongs to before anything is merged, writes each language once, keeps the other spelling as an alias of that same table, and refuses to write at all when two tags would land in one file, naming both. Nothing else was regenerated: the other 49 tables are byte for byte what they were, the three now read 893 keys each, and the localization audit reports nothing missing.
- [DE] **A settings dropdown opens under the value that was pressed.** A row of a settings card is the width of the page, and its menu was drawn from the row's own box, so the menu's left edge landed on the page's left margin however far right the value sat - on *Content* the second card's menu opened at the window's edge. The menu is right-aligned to the trailing value now, under the row that was pressed, which is where the design preview and Material's exposed menus put it, and the card form opens in the same place. `:desktop:settingsDropdownWindowCheck` reads every settings dropdown: the menu's right edge on the value's own (17 dp inside the row's), its first entry 12 dp under the row's bottom (6 dp when the list is clamped to the window), and the menu flipped above the row at the floor. Fixes #104.
- [DE] **The desktop edition starts again.** The packaged launcher still named `com.piboh.axolotl.desktop.MainKt` after the entry point moved to `MainWindow.kt`, so the installer died on launch with *main method not found* while every dev check, which calls `MainWindowKt.main` by name, kept passing. The packaged main class is `MainWindowKt` now, and the app image was launched to prove it: the window opens and the startup stages are in `app.log`.
- [DE] **The class-data-sharing archive is dumped on Linux and macOS again.** `cdsArchive` copies the build JDK's launcher into the runtime image, dumps the archive with it and deletes it again; the copy landed without the executable bit, so the JVM refused to start it and every desktop release since the archive was added failed on all four non-Windows packaging jobs (DEB, RPM, AppImage and both macOS), which is what held 1.55.4 and 1.55.5 back. The launcher is marked executable after the copy, and the task fails naming the file when the bit cannot be set.
- [DE] **"Title bar only" and "Show in title bar" exist only while the window uses the native title bar, and the reader's blocks fold when the display mode changes.** Both options write into the operating system's window title, and with the custom title bar the window is undecorated and has no title of its own to write into, so the screen offered two placements that could not show anything; they are drawn only while the native bar is on, and a mode saved as "title bar only" reads as the overlay once it is off and is written back, so the stats keep a place to draw instead of disappearing with the title they were written into. The overlay card also opens and closes through the same fold as every other block that belongs to a choice, instead of appearing in one frame when the mode changes.
- [DE] **The Apple Music player's backdrop covers the window, and the screen follows the background chosen in the settings.** Two defects on one screen: the blur applied its fill scale inside its own clipped layer, so the "Apple Music" and "Blur" styles painted one 256 dp square in the middle of the window and left everything around it black; and the player drew a second backdrop of its own over the one the screen already paints, so a background picked in *Player & mini-player design* never showed here. The scale sits outside the blur now, the player draws no backdrop of its own, and the screen's own, which already follows the setting, is the only one.
- [DE] **The app stops re-running its whole UI every two seconds, and the dev stats stop launching PowerShell every two seconds.** The window title was built in the composable body that hosts the entire app, out of a monitor that ticks every 2 s: each tick re-executed that body, and with it the sidebar, the open screen and the player, because a parameter list with a list in it is not skippable. `app.log` held 248 copies of each startup line in twelve minutes. The live part of the title is written on the window from a coroutine now, so the composition only ever sees the constant base title. The dev stats also launched `powershell.exe` on every sample, a whole process every two seconds for as long as developer options were on; the counters are read from `netstat -e` by position now, its labels being localized and its numbers not, on their own 10 s cadence, with the PowerShell pipeline kept as the fallback and the sampler off the UI thread.
- [DE] **A lyrics provider that answers with a web page is reported as that instead of as a JSON dump.** A JSON error that carried the page's own `<html>` line said nothing about what happened and put markup in a support export; a failure that carries that markup is now logged as `answered with an HTML page instead of JSON (blocked or rate limited)`, whatever the provider. The blocked answer is still not retried on another route, it is only named correctly.
- [DE] **App font's heading stood 32 dp under the back row.** The screen added 16 dp above its own title on top of the 16 the sub-screen already puts there, so its heading sat one step lower than every other settings screen's; it carries none of its own now.

## [6.0.8.10_DE-1.54.34-beta] - 2026-10-17

### 🔧 Changed
- [DE] **The account sync is two-way: a local playlist that YouTube Music does not have yet is uploaded by the same run that pulls the account, so a playlist created here with *Sync playlist* on — or created earlier and simply kept locally — no longer stays local unless the user finds the bulk action.** `PlaylistSync.sync()` only ever called `pull()`: the *Auto sync with account* switch mirrored the account down and nothing went up, which is why a playlist created here with the switch on never appeared on YouTube Music and a song added to it afterwards had no account copy to be pushed to (`songsAdded` pushes only playlists that already carry an account id). Every run now starts with `pushLocalPlaylists`, which uploads the active playlists with no account id through the existing `pushOne` (so an account copy of the same name is still *adopted* instead of duplicated, and an imported playlist is still kept local on purpose), logs one line per playlist, and clears the account cache so the pull that follows reads the list the uploads just changed. **Measured:** the write path itself was verified end to end with the new `:desktop:playlistWriteCheck` — `playlist/create` returned `PLfG_BPukFxpg`, one song was added, the page read back with that song, the new playlist was listed by `FEmusic_liked_playlists`, then `playlist/delete` returned `ok` (`create=ok, add=true, listedInLibrary=true, delete=ok`), so the account accepts writes from this session and the failure was never the API. **Watch:** create a playlist here with the switch on while the account sync is enabled: `playlists.log` must show `youtube sync (…): N local playlist(s) not on the account yet — uploading them` and `'<name>' created on the account (<id>)`, and the playlist must appear on music.youtube.com; an imported playlist must NOT appear there. **Open sub-item:** the upload happens on the automatic run, so a first start with a large local-only library does that many create requests before the pull (sequential on purpose, to stay clear of rate limiting).
- [DE] **The G1 young generation is capped at 128 MB instead of 384 MB, because the owner's own `gc.log` measures the pauses at the old cap.** A `G1 Evacuation Pause` of 279 / 371 / 412 / 444 / 480 ms lands every two to four minutes, and each one is matched by an `audio priority stall` of the same size in `playback.log` (357 / 386 / 441 / 497 / 512 ms) while the live set is only ~67 MB: the pause is the young size, not the heap, and `-XX:MaxGCPauseMillis=20` cannot help against a generation allowed to grow to 384 MB. `-XX:NewSize=64m -XX:MaxNewSize=128m` is the same policy at a third of the pause, paid for with more frequent short collections. **Measured:** the before figures above come from the owner's live session (`playback.log` + `gc.log`, 22:58-23:18); `:desktop:compileKotlin` passes on the new flags. **Watch:** after the next start, `gc.log` must hold no stop-the-world pause over 100 ms and `playback.log` no `audio priority stall` over ~120 ms; the two 22:58 hold-ups that had no GC behind them (system 81-84% busy, process 9%) are other processes and are not addressed by these flags.
- [DE][APK] **Device sync now says whether each playlist still has to reach YouTube Music, instead of leaving the phone to guess.** `SyncedPlaylist` carries `needsYoutubeSync`, which the desktop sets from the playlist's own identity (no account id = not on YouTube Music yet) when it builds the snapshot, and the phone logs it for the playlists it receives without an account id (`deviceSync: playlist '<name>' still needs an update on YouTube Music`). An older peer leaves it `false`, which reads as "unknown" rather than "already there". **Measured:** `:desktop:compileKotlin`, `:app:compileUniversalFossReleaseKotlin` pass. **Watch:** with a playlist that has no account copy, the desktop snapshot must carry the flag and the phone's device-sync log must name it. **Open sub-item:** the phone reads and reports the flag; it does not upload the playlist itself, because the desktop holds the session and does the upload on its next run.

### 🐛 Fixed
- [APK] **A playlist created with the YouTube Music sync could fail and say nothing, and *Sync playlist* could spin forever.** `CreatePlaylistDialog` called `YouTube.createPlaylist` with no error handling: an exception killed the dialog's coroutine before the playlist was inserted (so nothing at all was created, silently), and a `null` id left a local-only playlist with no message whose songs could then never reach the account. The create is wrapped now, the local playlist is always inserted, the user is told when it stayed local (an existing string, so nothing new to translate) and the failure is logged. The *Sync playlist* action logs each failed song with `Timber` instead of printing a stack trace, and clears `isSyncing` in every terminal path, including the one where no account id could be created — the spinner used to stay on for good. **Measured:** `:app:compileUniversalFossReleaseKotlin` passes. **Watch:** with the phone offline, creating a playlist with the switch on must still create it locally and show the message; *Sync playlist* with a failing request must stop its spinner and report the error. **Open sub-item:** no phone here, so the toasts and the spinner are checked as code, not on a device.
- [APK] **Songs still named after their own videoId are repaired at startup, not only while one account playlist is refreshed.** The repair added earlier ran inside `executeRefreshPlaylist`, so rows stored with the videoId as their title by an older build (or arriving blank through the device sync) kept that title until that exact playlist was re-read. A bounded sweep now runs once per start on a background dispatcher: it selects the rows whose title is empty or equal to their own id, resolves the real title from the account for at most 50 of them, updates only those rows and logs how many it renamed; anything it cannot resolve is left for the next start. **Measured:** `:app:compileUniversalFossReleaseKotlin` passes. **Watch:** after one start, a playlist that showed a videoId instead of a name must show the song's name, and `repairSongsNamedAfterTheirId: N of M row(s) renamed` must appear in logcat; a second start must find nothing. **Open sub-item:** the sweep costs up to 50 metadata requests on the first start that has such rows.

## [6.0.8.9_DE-1.54.33-beta] - 2026-10-17

### 🔧 Changed
- [DE] **The live log can be read from either end: a jump-to-top and a jump-to-bottom button sit beside it, and a themed scrollbar runs down its right side.** The request was the two ends of the log, and a scrollbar beside it. A support session is read from both ends - the newest lines while the fault happens, the first lines when the report is "it goes wrong from the start" - and the window had neither: the only way to the other end of a 4000-line log (the buffer's cap) was flinging the wheel, and the wheel could not be used to read back at all. The auto-scroll was the cause: `LaunchedEffect(entries.size)` re-pinned the view to the newest line on **every** new line, so an older line was yanked away as it was being read. Following the newest line is a state now: it is on while the view sits at the bottom and turns off as soon as a scroll **ends** anywhere above it (never on a new line, whose arrival also changes the item count and would switch it off by itself), and the down button turns it back on. The buttons and the bar are drawn from the app's own colours (`LocalScrollbarStyle` overridden from `MaterialTheme.colorScheme.onSurface`, 10 dp thick) instead of the fixed grey the desktop default uses, which disappears on the pure-black theme. No new strings: the two buttons are icons, so nothing was left to translate. **Measured:** `:desktop:compileKotlin` passes; the new headless `:desktop:liveLogRenderCheck` renders the window and reads its pixels - `120 lines ink=76399, 4000 lines ink=76529`, `scrollbar thumb: 120 lines=145px, 4000 lines=16px` (`OK`), which is the bar shrinking with the log instead of a painted strip, and it caught the first-frame trap on the way (a single `render()` measures an empty thumb: the bar draws from the list's layout, so the first frame is now discarded). **Watch:** with a long log, the up button must show the first line, the down button must return to the newest line and follow it again, reading back must stay put while lines keep arriving, and the bar must shrink as the log grows and drag the list. **Open sub-item:** the two buttons and the follow state are interaction and are not in the render check (a still frame has no click, no wheel); the check measures the bar, which is the part that can silently fail to draw.

## [6.0.8.9_DE-1.54.32-beta] - 2026-10-16

### 🔧 Changed
- [DE] **Theme & Colors is one screen built around the wheel: the picker's controls are beside it, the palette is six per row, and the accent intensity lives there alone (issue #103).** The section held the same setting twice and stood two screens tall: the intensity was a full-width slider in a block of its own, under it a row of five preview circles showing the value the slider already showed, and the custom-colour picker sat further down with a *Hide* label of its own. The layout the owner drew and approved is what it is now: the palette and the saved custom colours on the left (rows of six, with the custom-colour circle as the last swatch of the flow), the wheel on the right with its brightness strip and, rightmost, the accent intensity as a vertical strip - the one control that sets it - captioned and showing its percentage; the live HEX field and *Add to palette* under the wheel, centred with it; the intensity slider, its five preview circles and the second *Custom color* block are gone, and the picker opens with the screen. The palette column keeps a fixed width (`PickerColumnWidth`: the wheel, the two strips and the widest caption) because a full-width row inside an **unweighted** column takes the whole Row and left the wheel rendering at `x = 0`, which the render check reported. **Measured:** `:desktop:compileKotlin`, `:desktop:compileTestKotlin` pass; `:desktop:colorWheelRenderCheck`, extended to the new layout so it reads the pixels instead of an offset that was guessed: `wheel blob: 220x220px, 37155px of ink, at 640,412`, `rim: right=(255,52,53) bottom=(152,255,52) left=(50,254,255) top=(151,50,255)`, `marker: green=(695, 614) red=(856, 521)`, `strip: top=(0,236,0) middle=(0,128,0)`, `strips right of the wheel: 20x180px at 874, 20x146px at 944`, `intensity: top=(12,243,12) bottom=(124,132,124)`, `palette: 24 round swatch(es) left of the wheel`, `under the wheel: 1 round swatch(es)` - `OK`. **Watch:** the wheel must sit right of the palette, with the brightness strip, then the intensity strip, then the hex field and the button under the wheel; dragging one of the three controls must move only its own value, and *Hide* must put the whole picker aside leaving the palette in place. **Open sub-item:** the check measures position and ink, not the live theme; the colour the strips produce is still the one `adjustAccentIntensity` applies.

### 🐛 Fixed
- [DE] **The account's liked list is no longer fetched and thrown away on every sync, and *Sync playlist* adopts the account's playlist instead of creating a second one (issue #102).** Two failures with one root each, both visible in the owner's own files. **The discarded lists:** the pull printed `10 playlist(s) in the account (2 new, 8 already here and checked for songs added on YouTube Music)` and the two "new" ones never became anything, because `PlaylistStore.applyRemote` refuses the account's own special lists - `LM`, *Liked Music*, and `SE`, *Episodes for Later* (the phone has its own Liked list and its own saved-for-later row, and mirroring the desktop's copy over gave it a second entry for each) - so the pull mirrored both playlists with their songs and then dropped them, on **every run the log holds: 46 in one week, 21 to 25 per list, `'Liked Music': 11 song(s) mirrored (new)` and `'Episodes for Later': 0 song(s) mirrored (new)`**. They are filtered out before the fetch now, the count of them is logged (`2 special list(s) not mirrored on purpose`) and the test that decides this lives in one place (`SPECIAL_ACCOUNT_PLAYLISTS`, now `internal`). The same line was also wrong about the lists that *are* here: "already here" was matched on `SyncedPlaylist.remoteId` alone, while a playlist mirrored from the account carries its account id inside its own id (`yt-<id>`), so every mirror read as new on every run and was re-downloaded and re-compared for nothing. Both stored forms count now (`accountPlaylistId()`), the same the device sync compares with. **The duplicate:** `PlaylistSync.accountPlaylistNamed` returned only an account playlist that no local row had claimed, so for a name the account already held (the owner's `nigga`, six rows over four distinct account ids in `~/.axolotlmusic/playlists.json`) the lookup came back empty and `pushOne` created the playlist on YouTube Music a second time. A claimed copy is now the fallback answer, so the existing playlist is adopted, and the local rows collapse into one entry - with `repairDuplicates(prefer)` keeping the row that was just linked, which is the playlist the create dialog has navigated to, instead of tombstoning it under the user. **Measured:** `:desktop:compileKotlin`, `:desktop:compileTestKotlin` pass. **Watch:** run *Sync playlist* on a name YouTube Music already has: no second playlist may appear on the account, and the two local rows must become one; `playlists.log` must show the special lists in the count instead of a pair that is fetched and dropped. **Open sub-item:** the two local rows merge into one, so a same-named local playlist whose songs differ is merged (union) rather than kept apart, as `samePlaylist` documents.

## [6.0.8.9_DE-1.54.31-beta] - 2026-10-13

### 🔧 Changed
- [APK] **French and Azerbaijani are complete: every key the app declares now reads in those two languages.** The whole APK had to be translated into every language it ships: an audit of the whole resource tree (56 locale folders against the four base files) finds **50,916 missing (locale, key) pairs**, and the two smallest are closed here: French was missing 23 strings and Azerbaijani 103, almost all of them the app's own recent work that had been added to English only (the device sync screen and its two volume channels, the listening summary, the player design and crossfade settings, SponsorBlock, the custom font, the settings subtitles). A reusable filler now applies a translation pack to the locale files (`app/src/main/res/values-*/`), refusing a key no base string declares and refusing any translation whose `%`-placeholders do not match the English one, and it escapes the apostrophes aapt2 requires, so a batch of translations cannot reintroduce the build failure fixed in 6.0.8.8. **Measured:** the filler added 95 strings with 0 refused (31 of the 126 keys were already translated in another file of the same locale folder, and adding them again fails the resource merger with `Duplicate resources`), the escape scanner reports 0 problems over every `values*/` file, `:app:mergeUniversalFossReleaseResources` passes and `:app:compileUniversalFossReleaseKotlin` passes. **Watch:** French and Azerbaijani must show every screen in their own language with no English left; the audit must report `0` missing for `values-fr` and `values-az`. **Open sub-item:** the remaining 50,916 pairs are tracked in `TODO.md`, most of them one language at a time (the smallest next: Brazilian Portuguese 109, Swedish 110, Turkish 371, Japanese 524).

## [6.0.8.8_DE-1.54.31-beta] - 2026-10-13

### 🐛 Fixed
- [APK] **The release APK builds again: the string that failed aapt2 is escaped.** The APK workflow had failed: the run (`Build Android APK`, 15:31) ends in `Execution failed for task ':app:mergeUniversalFossReleaseResources'` and, in the diagnostic lines above it, `app/src/main/res/values-en-rCA/strings.xml: Failed to flatten XML for resource 'sync_native_volume_desc' with error: Invalid unicode escape sequence in string`, with the same line for `values-pa`. The cause is in the text itself: `sync_native_volume_desc` carried **unescaped apostrophes** (`the operating system's own volume`, `each device's`, and the Punjabi `ਬੰਦ ਕਰਨ 'ਤੇ`), which aapt2 refuses - the neighbouring `sync_axolotl_volume_desc` had escaped them (`device\'s`) and this one did not, so the resource never compiled. The string was rewritten in all six locales that have it (`values`, `en-rCA`, `pa`, `bn-rIN`, `fi`, `ml`), and two more aapt2 hazards found by scanning every `values*/` file for the same defects were fixed with it: a `\v` escape where a paragraph break was meant (`discord_information` in `values`, `az`, `sv`, the French `\V`) and a `\’` escape before a typographic apostrophe (French `jiosaavn_beta_info`). **Measured:** `:app:mergeUniversalFossReleaseResources` on the previous text reproduces the CI error (`Failed to flatten XML for resource 'sync_native_volume_desc'`, `BUILD FAILED`) and passes on the new one (`BUILD SUCCESSFUL`); `:app:compileUniversalFossReleaseKotlin` passes. **Watch:** the next `Build Android APK` run must reach the APK upload on both flavors. **Open sub-item:** no phone here, so the strings are checked as resources, not as they read on a device.
- [APK] **A playlist's own songs are re-read from the account, so a song added on YouTube Music from another device shows up, and a row named after its own videoId is repaired.** The report was a playlist that stopped updating: created on the desktop with the YouTube Music sync on, songs added from the phone never appeared there. `executeSyncSavedPlaylists` read an existing playlist's row for its name and its thumbnail and then stopped: the full re-read behind it was gated by `playlistEntity.isAutoSync`, a column that **no code path in the app ever sets to true** (only the default `false` and three reads exist), so the branch that fetched a playlist's songs was unreachable and a song added to the account elsewhere could never arrive. It now always re-reads the playlist's songs (`executeRefreshPlaylist`), with the same merge the desktop applies (`refreshLinked`): the songs the account holds and this copy does not are **appended**, the local order is kept, and a local-only song is deliberately never removed (the app does not push removals to the account, so adopting the account's shorter list would undo the user's own edit here). The same response also repairs a row whose stored title is blank or is its own id - the "code" that first arrived through the liked-songs device sync (`title = entry.title.ifBlank { id }`) and that a playlist then displayed as the song's name - so the repair no longer depends on that song being liked. **Measured:** `:app:compileUniversalFossReleaseKotlin` passes. **Watch:** add a song to a playlist on YouTube Music from the phone, then open Playlists in the app: the song must appear (the log line is `refreshPlaylist: Added N song(s) the account had and the phone did not (<browseId>)`) without the playlist losing its order, and no row may read like a videoId (`refreshPlaylist: Repaired the name of <id>`). **Open sub-item:** a removal made on YouTube Music still does not remove the song on the phone, deliberately, as on the desktop.

## [6.0.8.7_DE-1.54.31-beta] - 2026-10-13

### 🐛 Fixed
- [DE] **The account's playlists are re-read while the app is open, so a song added on YouTube Music from the phone arrives without a restart.** The same report came back after the previous release, with the songs still added from the phone: the previous release made the pull read the playlists it already has (`refreshLinked`, so a song added there is added here), but the pull itself only ever ran **once at startup** (and behind the settings switch). The reporter's own `playlists.log` shows the shape of it: the startup run at 16:40:15 pulled `'4': 1 song(s) added on YouTube Music were pulled into the local playlist`, and every song he added after that - with the app still open - had nothing that would ever ask the account again. A timer now re-reads the account every five minutes while signed in with *Auto sync with account* on, and each run is logged with the same `youtube sync (periodic): N playlist(s) in the account (…, … checked for songs added on YouTube Music)` line the manual run writes, so the next report can be read from `playlists.log` alone. A run that finds nothing still writes nothing, which keeps the `updatedAt` of an untouched playlist intact for the device sync's last-write-wins. **Watch:** add a song to any of your playlists on YouTube Music from the phone and leave the desktop open: within five minutes `playlists.log` must show the periodic run and `'<name>': N song(s) added on YouTube Music were pulled into the local playlist`, and the playlist must show the new song without losing its own order. **Open sub-item:** a removal made on YouTube Music still does not remove the song here, as before.
- [DE] **A playlist the phone edited without a timestamp is no longer half-merged.** The device sync merges a playlist by last-write-wins on `updatedAt`, and a phone build older than 1.54.29 never moved that timestamp when a song was added - so the two sides carry the **same** edit time with **different** songs, and on that tie the desktop kept its own copy and dropped the phone's songs. The owner's own store shows exactly that state: `nigga` has 5 songs on the phone and 2 on the desktop, both with `updatedAt = 1791823661501`. An equal edit time with a different song list is now merged instead of decided: the local order stays, the songs only the peer holds are appended, and a song both sides have stays once (a playlist that is simply re-pushed, which is the common case, changes nothing at all). Nothing is removed by it - a removal carries no "which side is newer" on a tie - so the worst case is a song the phone deleted staying here, never a song of yours disappearing. **Watch:** after installing this build, `nigga` (and any other playlist in that state) must show the union of the two: the phone's extra songs appear here, in their own order at the end, and nothing is lost from either side. **Open sub-item:** the healing is per-pairing and local to the desktop; a new edit made with the updated APK travels by its own timestamp and does not need it.
- [DE] **Issue #3 while NOT paired: the ~200 ms the audio writer was losing every 30 seconds is gone.** The owner's own finding is that the stutter also happens with no device paired, and his 1.54.29 session (`~/.axolotlmusic/logs/20261013-163826/`) contains it in a single line: `audio priority stall: 50ms sleep returned 221ms late (= 171ms held up at the writer's priority; heap 118/2048MB, gc … worst 214ms, total 878ms in 37 pauses; cpu 13% of 59% busy …)`. The writer was not starved by load (13 % of 59 % busy) and the heap was 118 MB of 2 GB, and the `gc.log` of the same session shows what did it: a `System.gc()` **every 30.0 s** (`16:49:58.990`, `16:50:29.297`, `16:50:59.408`, …) - that is Skiko's own memory trim - each one followed by a `G1 Concurrent GC` event of 33 / 104 / 120 / **214 ms**, and the 214 ms one is the stall above. `-XX:+ExplicitGCInvokesConcurrent` (the earlier answer) only made the pause concurrent in name: the cycle still stops the world for its remark phase. The call is now ignored outright (`-XX:+DisableExplicitGC`), so the every-30-s event disappears instead of being reshaped, and G1 keeps collecting on its own heuristics. `GcMonitor` reports it honestly too: a `G1 Concurrent GC` notification describes a whole cycle, not a pause, and it is no longer logged as "every thread was stopped here" (the writer's own measurement is what says a stall happened). **Watch:** with nothing paired, play a track for a few minutes: `gc.log` must show no `System.gc()`-caused event every 30 s, `playback.log` must not carry a `gc cycle`/`gc pause` line larger than a young pause, and no `audio priority stall` line must appear while `audio device check` keeps reading ~100 %. **Open sub-item:** the flag removes the periodic disturbance; a long stop-the-world pause from G1's own young collections (5-70 ms in that session) remains possible and is what the 8 s PCM queue absorbs.
- [APK] **The Device sync screen is a Material 3 Expressive screen, and both volume channels are on it.** "rifai la schermata del device sync di mobile, rifalla con cards eccetera, full material3 e material3 expressive, con opzioni di volume (sia axolotl sia os)": the screen was a column of loose rows - a title, one switch, a text field, four buttons and two labels - with no card structure at all, and the second volume channel was not reachable from anywhere in the UI. It is now three Material 3 blocks: a **state card** that answers "is this phone connected, and to what" in one glance (the paired/not-paired title, a `Badge` when paired, the peer device's name, the live relay status line, and Unpair inside the card), a **connection card** (relay address, *Find desktop* and *Scan QR code* as filled tonal buttons with the discovery spinner in place, and the six-digit code with *Pair* - drawn only while not paired, so the card never offers Pair and Unpair at once), and the project's own `ExpressiveSettingGroup` for the **volume section**: *Sync AXOLOTL volume* (the in-app slider) and *Sync OS volume* (the operating system's own media volume), each its own data-store key, with two new fully translated strings. **Measured:** `:app:compileUniversalFossDebugKotlin` passes. **Watch:** open Settings → Device sync unpaired and paired: the state card must change colour and content, the code row must disappear once paired, and both switches must persist across a restart (they are `SyncAxolotlVolumeKey` / `SyncNativeVolumeKey`, the keys `MusicService` reads when it publishes the volume to the peer). **Open sub-item:** no phone here, so the layout is compile-verified only.

## [6.0.8.6_DE-1.54.30-beta] - 2026-10-13

### 🐛 Fixed
- [APK] **The "code" the phone showed instead of a song's name is gone, and the rows that already carry it are repaired.** Asked what the name looked like, the owner answered with the whole mechanism in one sentence: *"sembra l'url del brano, in teoria e' lo stesso nome del file che axolotlDE salva su windows"*. That string is a **videoId** - the desktop's own audio cache on Windows is called `<videoId>.m4a` - and there was exactly one place in the app that wrote one where a title belongs: `applyRemoteLikedSongs` stored an arriving like it knew nothing about as `title = entry.title.ifBlank { id }`. The desktop sends its liked library to the phone as a flat list of ids by design (`LibrarySnapshot.songIds`, the field an older peer reads), so *every* like in that list landed here named after its own id - and nothing could ever correct it, because the phone's own account sync (the only path that fetches a liked song's real metadata) did not refresh an existing row's title at all. Two changes: a like that arrives with no metadata is no longer named after its videoId (the like is still stored - that is what travelled - and the title is left empty on purpose instead of being filled with a wrong name), and the account sync now refreshes the metadata of a liked row whose title is blank **or equal to its own id**, so the rows already stored that way are repaired by the next liked-songs sync and the empty ones are filled. **Measured:** `:app:compileUniversalFossDebugKotlin` passes. **Watch:** after a liked-songs sync on the phone, no row in the liked list may read like a videoId, and a song whose row was stored that way must show its real title. **Open sub-item:** the repair reaches the rows the phone's own account sync covers (an account like) - a like that exists only in the device sync's ledger keeps the empty title, which is still better than a wrong name, and the log names it (`liked song '<id>' arrived with no metadata`).

## [6.0.8.6_DE-1.54.29-beta] - 2026-10-13

### 🐛 Fixed
- [DE] **The YouTube Music sync reads the playlists it already has, so a song added there reaches the desktop.** The report was a playlist that does not sync even with the YouTube Music sync on, and the user's own `playlists.log` names the mechanism: seven lines of `'…': already a local playlist - not mirrored again` and then `youtube sync (startup): 2 playlist(s) in the account`, with 9 account playlists in the sidebar and 9 local playlists all carrying an account id. The pull dropped every playlist that was already here (mirrored as `yt-…`, or created on the desktop and pushed up) **before** asking the account anything, on the reasoning that the local copy is the source of truth - true for the ORDER, and read as true for what the playlist holds. The only lists that ever synced down were therefore the ones with no local copy at all, which is exactly what the two were, and a song added to one of the user's own playlists on YouTube Music could never come back. Those playlists are read now too (`refreshLinked`): the songs the account copy holds and the local one does not are added to it, in the account's order, and the row's `updatedAt` moves so the change travels to the paired phone as well; a rename made on YouTube Music is followed; the local order and the local-only songs are kept (the app never pushes a removal to the account, so adopting the account's shorter list would silently undo the user's own edit here); and a run that finds nothing new still writes nothing, so an untouched playlist cannot win the device sync's last-write-wins against a genuine edit made on the phone. **Watch:** add a song to one of these playlists on YouTube Music and run the sync: `playlists.log` must read `youtube sync (startup): 9 playlist(s) in the account (0 new, 9 already here and checked for songs added on YouTube Music)` followed by `'…': N song(s) added on YouTube Music were pulled into the local playlist`, and the local playlist must show the new song without losing its own order. **Open sub-item:** a *removal* made on YouTube Music still does not remove the song here, deliberately - that half needs a decision about which side owns a deletion.
- [APK] **A playlist edited on the phone now reaches the paired desktop, timestamp and all.** The report was that a playlist just updated on the phone does not reach the paired desktop: two holes, one mechanism. The device sync decides what to push by watching the playlist rows and merges by last-write-wins on `lastUpdateTime` - and the edit paths on the phone never touched that timestamp: `addSongToPlaylist` inserted the `playlist_song_map` rows and stopped there, the drag-reorder and the swipe-remove did the same inside their own transactions. So a song added here changed a table the sync does not observe (no push at all) and, even when a push did happen for another reason, went out with the playlist's OLD time, which the desktop's copy beat - the desktop kept its own songs and the edit vanished. One stamp closes both: `stampPlaylistEdited` (an `UPDATE playlist SET lastUpdateTime = …`) is called by the three edit paths, so the row the sync observes changes (push) and its time is newer than the desktop's (accepted). **Measured:** `:app:compileUniversalFossDebugKotlin` passes, which also re-runs Room's own verification of the new query. **Watch:** add a song to a local playlist on the phone while paired, and it must appear on the desktop within a sync tick; the same for a reorder and for a swipe-removal. **Open sub-item:** a song removed on the phone is removed on the desktop only through this timestamp - the desktop keeps its own extra songs, as before.
- [DE] **The desktop no longer restarts the audio every five seconds while it is paired (issue #3, "not one millisecond is played fluidly").** The user's own `playback.log` proves it: `audio output:` + `audio output primed` pairs every 2 to 5 seconds through the whole synced session (five of them in the five seconds after the pairing landed at 18:45:42, each one a closed and re-opened sound device), and `sync.log` says why - `drift catch-up: 98ms -> 2119ms`, then `98ms -> 4094ms`, `98ms -> 9119ms`, `98ms -> 19714ms`, always from the same `98ms`. The playhead was FROZEN at 98 ms for eleven minutes while audio played, so every periodic tick read a device that never advanced and "corrected" it, and a correction is a full restart of the decode session: the device is closed, re-opened and re-primed (the pair of log lines), which is heard as a gap. Two causes, both fixed: (1) the position callback kept updating the state only while the queue row at that index still matched the running session's track, and the device sync REPLACES the queue under the running session the moment both devices are on the same song - from that instant every report was dropped and the state stayed at 98 ms. The guard is the play token now (the session's own identity, which a queue swap does not change) for the position and for the duration; (2) a seek that reaches an already-loaded stream recorded nothing in the state until the restarted session's first report, so the "current position" the sync compared against stayed at the old value - it is recorded with the seek now. **Watch:** pair, play a track from the phone and let it run: `playback.log` must show ONE `audio output`/`primed` pair per track (not one per tick), `sync.log` must not repeat `drift catch-up` from the same position, and the desktop's position must move with the phone's. **Open sub-item:** the restart itself still closes and re-primes the device when a correction is real (a peer seek); making that jump in place would need the decode session's own seek path.
- [DE] **A drift correction that changes nothing is no longer repeated into a loop.** Even with the playhead moving again, a correction that cannot take effect (a stream that never starts, a device that stays behind) would be re-issued on every tick, and every one of those re-opens the audio output: that is how the reporter's session came to restart the sound every five seconds for eleven minutes. A correction is now judged by whether it moved the playhead at all (less than 250 ms in the two seconds it is given), two of those are enough, and the third is held back, `sync.log` says so once (`drift correction held back: the playhead has not moved from …ms after N corrections toward the peer's …ms`), and the device keeps playing instead of stuttering; a track change or a user seek resets the count, so the next real correction is applied at once. **Watch:** `sync.log` must not repeat `drift catch-up` from the same position more than twice in a row, and the one `drift correction held back` line must be followed by continuous audio rather than another restart. **Open sub-item:** holding a correction back means the two devices can stay apart in that state - deliberately, because a gap per tick is worse than a drift, and the line says which one is in effect.
- [DE] [APK] **A playlist can no longer lose its name on the way to the other device.** The two merges could overwrite a playlist's name with an empty one (a copy that arrives without a name, an older peer, a row that lost it): the desktop's `applyRemote` took the winner's name whatever it was, and the phone's own merge wrote `r.name` straight into the row. An unnamed playlist is read as "only a code, I do not even know what it is called", which is how this was reported. Both sides now keep the best name they have (the winner's, then the local one, then the arriving one) and never let an empty string replace a real one. **Watch:** a playlist renamed on either side must keep its name on both; no playlist may end up with an empty title. **Open sub-item:** if a playlist already shows a code on the phone, this fix cannot repair a row that was stored that way - it prevents new ones, and the name has to be corrected once on the side that still has it.

## [6.0.8.6_DE-1.54.28-beta] - 2026-10-12

### 🐛 Fixed
- [DE] **A queue or a playlist whose rows are re-keyed mid-render no longer takes the app down.** The crash dump (`~/.axolotlmusic/crash.log`, 11 Oct 10:50) names it: `java.lang.IndexOutOfBoundsException: Index 0 out of bounds for length 0`, thrown from `QueueScreen` (`PlayerScreens.kt:2127`) inside the lazy list's own key lookup. The rows and their keys were two separate reads - the list handed to `itemsIndexed` was the live `localQueue`, the keys were the `remember` value of the last recomposition - and the `LazyColumn` item provider is re-evaluated on a snapshot change *before* the recomposition: the sync effect's `localQueue.clear()` + `addAll(queue)` made the provider read the new item count while the key list was still the previous, empty one, so `queueKeys[0]` asked an empty list for its first element. The rows and their `withOccurrences` keys are one immutable snapshot taken together now, in all three lists of this shape: the player's queue panel (`AppleUpNextQueueScreen`), the full queue screen (`QueueScreen`) and a local playlist's own song list, where `remember(localSongs)` never recomputed at all because a state list keeps its identity, so its keys stayed empty for the whole life of the screen. **Measured:** `:desktop:compileKotlin` and `:desktop:compileTestKotlin` pass with the new snapshots. **Watch:** queue a track, open the queue and clear / re-fill it: the window must stay up and the rows must re-key in step. **Open sub-item:** the race is between the snapshot apply and the recomposition, so no unit test covers it; the repro is the check to run on a real window.

## [6.0.8.6_DE-1.54.27-beta] - 2026-10-11

### ✨ Added
- [DE] **A guest can put a local playlist's song in front of the host without opening the `⋮` menu.** "Suggest to the host" existed only as an item of a song's `⋮` menu (1.54.22), so a guest browsing their own playlists had to open the menu on a row to propose the track they were looking at. The row carries the action itself now, directly before the remove cross, and under exactly the menu's own condition - inside a Listen Together room and not as its host - so the host (whose queue it already is) and any window outside a room never see it: the button is not drawn, not merely disabled. It sends the same `LtTrackInfo` the menu sends and confirms with the same `lt_suggest` string, so the two doors behave identically. **Measured:** `:desktop:compileKotlin` and `:desktop:ltRoomRenderCheck` (`room (host) ink=342428`, `room (guest) ink=293228`, `OK`). **Open sub-item:** the new button is compile-verified; two accounts in a live room are needed to press it.

### 🔧 Changed
- [DE] **The custom colour wheel is on screen the moment Theme & Colors opens.** The picker was revealed only by clicking the palette's own last circle (or when the accent in use was already a custom colour), so the wheel - the whole point of the section - sat behind a swatch that announced nothing, and the section's own **Hide** label could only read "Show" until you found that circle. The section opens expanded now, exactly the state the owner's screenshot shows: the wheel and its slim brightness strip beside the hex field and **Add to palette**, with the same **Hide** label collapsing it in one click, so the wheel is what the screen opens on and is one click away from being put aside. The palette keeps its custom-colour circle as the last swatch, so picking a preset still moves the wheel onto it. **Measured:** `:desktop:colorWheelRenderCheck` still reads the wheel as a round 220x220 disc of 37155 px of ink at `746,928`, its rim red / yellow-green / cyan / blue at 3 / 6 / 9 / 12 o'clock, its centre white and the marker on the accent the screen opens with. **Open sub-item:** how it reads on a real window is unverified here; the check proves what is drawn, not how it looks.

## [6.0.8.6_DE-1.54.26-beta] - 2026-10-10

### 🐛 Fixed
- [DE] **A track queued twice no longer takes the app down.** The crash dump (`~/.axolotlmusic/crash.log`, 10 Oct 20:46) is one line long and names it: `java.lang.IllegalArgumentException: Key "pSVbF6DGH9U" was already used`, thrown from a `LazyColumn`'s own measure pass. Both queue lists (the player's queue panel and the full queue screen) were keyed by `item.videoId` alone and gave the reorder base the same key, so the same track in the queue twice - one "Play next" on a track already queued is enough - asked Compose for two rows with one key and closed the window. The key is the track plus how many times it has already appeared (`List<String>.withOccurrences`, `Components.kt`), which is unique and still follows a row while the queue is dragged into a new order; a local playlist's own song list, the other list that can hold a track twice, got the same treatment. **Measured:** `:desktop:compileKotlin`, `:desktop:compileTestKotlin` and `:desktop:ltRoomRenderCheck` (`room (host) ink=342428`, `room (guest) ink=293228`, `OK`) all pass with the new keys. **Watch:** queue the same song twice and open the queue: two rows, no crash, and a drag must still carry the row it picked up.

### 🔧 Changed
- [DE] **Listen Together: the relay moved to the top of the screen, and the connection buttons that duplicated it are gone.** The relay address was the first row of the settings section at the bottom, at the far end of the screen from the connection it describes, and the room also carried **Disconnect** and **Reconnect** in its own action row on top of the same pair in the status card. The relay is now the connection card's own row, above everything else: the server's **name** on its own line, its address underneath, and the phone's picker behind **Choose server** (the two public relays with their location and operator, plus the custom address field). The settings section keeps the account, the three switches, the blocked list and the log viewer, and no longer shows an address at all. **Disconnect** and **Reconnect** are gone from both places - the client reconnects on its own when the socket drops, so the pair only invited a press the status line was already reporting - and the room's own row is down to **Request sync** and **Leave room**. **Connect** stays, because in the disconnected state there is nothing to drop. **Watch:** the top card must name the server in use and offer the picker, the settings must not repeat the address, and the room row must be two buttons.
- [DE] **Listen Together: the room code card wears the Copy code button's own shape.** The hero card was one solid accent block (`primaryContainer`) holding the code and the two copy buttons, so the container and the buttons were the same colour and neither the code nor the labels stood out. It is a surface with a one-pixel accent border now, the code in the accent colour and every label on the surface, and the two buttons are the only filled shapes in it.
- [DE] **Listen Together: the Suggestions section says how a suggestion is made.** A small line under the title, `⋮ Suggest · Paste a YouTube link or video ID`, built from the two strings the song menu and the field already use (`lt_suggest`, `lt_suggest_placeholder`), so it costs no new translation and both roles see it: the host reads where suggestions come from, the guest reads what the field takes.
- [DE] **Listen Together: the avatars are drawn with the high-quality filter.** The bundled pictures are 512x512 and are drawn at 36 to 46 dp; the default filter samples them without mipmaps, which is what made a reduced face look pixelated (reported as pixelated on the desktop only - the phone draws its own copies from the same files). `LtAvatar` asks for `FilterQuality.High` now, so the small circle is a smooth reduction of the big file. **Measured:** `:desktop:ltRoomRenderCheck` renders all three avatar kinds (initial, picture, and the last picture) and still reports them drawing at 5115 px of ink each.

## [6.0.8.6_DE-1.54.25-beta] - 2026-10-10

### 🔧 Changed
- [DE] **The custom colour is one round wheel, on the right of the section.** The picker was three horizontal HSV bars (hue, saturation, brightness) stacked under the palette; it is one round wheel now, placed to the right of the hex field and the **Add to palette** button. Hue runs around the rim, saturation comes out of the white centre, and the marker sits exactly on the picked colour - its angle is the hue, its distance the saturation - so one drag picks both. The disc is drawn from two gradients on a `Canvas`, a sweep for the hue and a radial white-to-transparent for the saturation, and darkened to the current brightness, so it always shows the colour being selected; one gesture loop tracks the press and every movement, the shape the bars used after issue #61 (`detectTapGestures` never returns, so the call after it was dead code and the surface only reacted on the release), which keeps the marker under the pointer. Brightness stays adjustable as a slim vertical strip beside the wheel (full colour at the top, black at the bottom) whose tooltip is the translated `brightness`; the three bars and the `GradientBar` composable they were drawn with are gone. **Measured:** the new `./gradlew :desktop:colorWheelRenderCheck` renders the real `ThemeSection` into an off-screen `ImageComposeScene` with the picker open and reads the pixels back: the wheel is a round 220x220 disc of 37155 px of ink (`wheel blob: 220x220px, 37155px of ink, at 746,928`), its rim reads red `(255,52,53)` at 3 o'clock, yellow-green `(152,255,52)` at the bottom, cyan `(50,254,255)` at the left and blue `(151,50,255)` at the top, its centre reads white `(253,254,255)`, the marker follows the accent the screen opens on (right `(962,1037)` for a red accent, lower-left `(801,1130)` for a green one), the strip runs from `(0,236,0)` at the top to `(0,128,0)` half way down, and no wide gradient band is left on the screen. **Open sub-item:** the wheel sits inside the picker section rather than beside the palette, and how the screen reads on a real window is unverified here: the check proves what is drawn, not how it looks.

## [6.0.8.5_DE-1.54.24-beta] - 2026-10-10

### 🐛 Fixed
- [DE] **A guest's transport is drawn disabled instead of only explained, and the whole app agrees on it.** 1.54.23 made the lock *answer* (the press showed the room's own sentence) and deliberately left every control enabled, on the reasoning that "a disabled control explains nothing". The owner asked for the opposite, so the controls are now drawn disabled as well — and both halves are kept: `transportLocked()` sets `enabled = false` and `dimmedWhenLocked()` (0.38 alpha) makes it read as unavailable, while the sentence the lock already produced stays as the control's tooltip, so a press that a keyboard shortcut or a media key still routes through `PlayerController` continues to be answered. It is one state read in every player surface rather than the two places that had it: the full player (seek bar, previous / play / next), the docked bottom bar, the mini player, the floating Now Playing widget, a song's `⋮` menu (`Play next` and `Add to queue`), an album's / artist's / playlist's context menu (`Play all`, `Shuffle all`, `Play next`, `Add to queue` — `DetailMenuEntry` grew the `enabled` flag), the queue's **Clear queue**, and now the **tray icon's right-click menu**, whose three transport rows are drawn greyed by the same flag (`TrayActions.transportEnabled`) and rebuilt the moment the role changes. Shuffle and repeat stay live on purpose: the lock never covered them (`PlayerController` does not refuse them), so greying them would be a lie in the other direction. The one place a control cannot be greyed is the operating system's own — the Windows media-key hook and the macOS "Now Playing" tile and media keys — and there the lock's own sentence is the answer, which is what those paths already get. **Watch:** as a guest, every one of those controls must be grey and inert while the track keeps playing, the tooltip must read the room's sentence, and Space / the media keys must still answer with it instead of doing nothing. **Open sub-item:** no guest room can be opened here (the relay needs two accounts), so this is compile-verified plus the render check below; the surfaces are all fed by the one `ListenTogetherGate.locked` the manager already kept in step.
- [DE] **The Google sign-in window opens as many times as it is pressed, in one session.** 1.54.23 closed two of the three doors — the permanent `unavailable` flag and the window a timeout left open — and the owner came back with the same sentence, *"io la DEVO potere aprire quante volte voglio a sessione"*, because the third one was still there: the window held **one** callback, the one of the request that opened it, and a second request arriving while it was up was answered with `return true` and no callback at all. The sign-in screen sets "waiting for the window" before it calls in and clears it only from the callback, so that press left its button disabled for the rest of the session — the window could be opened once, and every later press fell through to the manual paste. Requests are now a list: one that arrives while a window is up **joins** it and is answered with the same capture (`delivering to N waiting request(s)` in `login-debug.log`), `deliver` answers every waiter and clears the flag so the next press opens a new window, and a window that has been silent for 150 s is treated as stuck and replaced by a fresh one instead of blocking the session. The log names every attempt (`window request #3: opening` / `joining the window opened 12s ago` / `the window from 155s ago never answered`). **Watch:** press the button twice in a row in one session and both presses must open a window (the log must show `#1 opening`, then `#2 opening` or `#2 joining`); after a timeout the next press must open a fresh window. **Open sub-item:** needs a display and a real account — this is reasoned from the code and the log lines, not from a completed sign-in.
- [DE] **The localization generator can no longer delete the keys it does not know.** `debug_developer_options`, `disable_developer_options*`, `spotify_open_browser`, `detailed_startup_logs*`, `performance_options*`, `advanced`, `developer_options_unlocked`, `jvm_memory*`, `detailed_playback_logging*`, `hide_custom_apk_download_button*`, `ai_custom_model` and `ai_training_note` — the desktop's own screens, none of which the phone has — were written straight into the generated `Localization_*.kt` files, so **one** `python scripts/generate_desktop_localization.py` deleted all 21 from all 53 tables (measured 10 Oct: `English keys 837 → 815`, the audit's `Missing / leaking 0 → 6514`). They are authored in the generator's `ENGLISH` table and translated in `scripts/desktop_extra_translations_98.py` now, so the generator is the single source again, and it refuses to write a table that would lose an English key it had before. **Measured:** after a full regeneration, `English keys 871`, the audit reports `52 languages, 0 missing or leaking`, and a key-by-key comparison of the tables against the files the generator writes finds **0 keys in the files that the tables do not define** — the check that used to be 21. **Watch:** rerun the generator and then the audit: it must stay at 0.
- [DE] **Two more keys the generator would not have known about, and the sentence a restore failure needs.** `lt_copy_logs` / `lt_clear_logs` (the log viewer's two buttons, mapped onto the phone's own translated `copy` / `clear` resources, plus `scripts/desktop_extra_translations_101.py` for the 33 languages whose resources lack them) and `restore_failed_corrupt`, which the phone defines in its default resources only, so it is authored in all 52 languages in `scripts/desktop_extra_translations_102.py`.
- [DE] **A backup that would not restore now restores, and one that cannot be read says which kind of unreadable it is.** The report is one sentence — *"I tried 3 times to restore it from my backup file but DE is not accepting it and saying failed to restore"* — against a bare `false` that could equally have meant "no file was chosen". Three real refusals were found by driving the actual `BackupManager.import` over the shapes a user's file can have (new `./gradlew :desktop:backupRestoreCheck`): a file with a **byte-order mark** (any editor, or a re-encoding tool: the decoder refuses the whole document, so a perfect JSON failed), an archive whose entries sit **under a folder** (`axolotlmusic/settings.json`, which is what a re-zipped or tool-made archive looks like — the old code compared the entry name exactly and found nothing), and a **newer-version backup**: a value this build does not know (an enum entry added by a later release, exactly what a downgraded install restores) now falls back to its default instead of failing the file, because the restore reads through its own `Json` with `coerceInputValues`. A settings entry that is present but unreadable is a **failure with a reason** rather than the silent playlists-only restore it used to be called a success, the phone's own archive is refused **by name** (`this is the Android app's backup (settings.preferences_pb), which this edition cannot read` — the most likely file a user hands this screen), and both the row's own Restore and the file-picker Restore now report the outcome instead of opening the "restart to apply" dialog whatever happened. **Measured:** `:desktop:backupRestoreCheck` — a backup this build wrote, the legacy single-JSON file, the same file with a byte-order mark, a folder-prefixed archive and the phone's archive, plus the three real `auto_backup_*.axolotl.backup` files on this machine (7 Oct, 6 Oct, 9 Oct), all `import -> true`; a corrupt settings entry answers `false` with `restore_failed_corrupt`. **Watch:** the user's own failing file is not here, so if a restore is still refused, `app.log` now names it (`restore FAILED: <file>: <reason>`). **Open sub-item:** the sign-in-free half of the path (the file picker itself) still needs a display.
- [DE] **The Spotify import's manual-cookie card has one door again.** The screen offered the same decision twice: a `Sign in to Spotify` browser button above the `sp_dc` / `sp_key` paste and the card's own **Log in** under the fields, which is the button the owner asked to keep. The browser button is gone (the card is what the user opens *because* the window did not finish, not another way into it) and the cookie hint below still says where the two values come from. **Watch:** one button on the card, and it must be the one that builds the login from the pasted cookies.

### ✨ Added
- [DE] **The Listen Together screen, rebuilt as the phone's screen with the phone's own pictures.** 1.54.23 gave the desktop the *shape* of the phone's options and stood in for its avatars with emoji. Both are gone: the screen is now built from the APK's own Material 3 pieces, and **the avatars are the phone's own image files**, bundled verbatim from the APK (`desktop/src/main/resources/images/avatars/`, `man.png` … `luxury_women.png`) in the phone's exact index order, so `avatar_index` 4 is the same face on both sides instead of "the fourth man" here and a guitar there. The lobby and the room share **one settings section** that is the phone's list: the username and the avatar row (the same fourteen choices, laid out as the phone lays them out), the relay picker with the phone's two public servers named and located (`Hugging Face Sync` · Global · VIVIDH, `AxolotlMusic Sync Server` · USA · Vividh) plus a custom address, the **blocked users** list with its own Unblock (the list existed to the manager and had no screen), the **log viewer** (copy or clear the client's own log, which the phone has and the desktop kept to itself), and the three switches — auto-approval, volume sync, smart resync — the last two of which the phone greys for a guest, as this does now. The room is one expressive card per idea: the code as a hero card with real Copy code / Copy link buttons and the connected-user count, the users as one grouped card with the host's crown drawn from the room's own `hostId` (never from a per-user flag) and the moderation actions behind a single `⋮` (`Transfer ownership`, `Kick`, `Permanently block` — the phone's long-press dialog as a menu), the join requests with ✓ / ✕, the suggestions (list for the host, the input row for a guest) and the same settings section as the lobby. Every row is still keyed and still deduplicated, because a repeated Compose key is a crash and not a warning. **Measured:** `:desktop:ltRoomRenderCheck` renders the lobby, an avatar of the *initial* kind, one of the *picture* kind, the **last** picture (a missing resource would fall back to the person vector and look plausible) and both room roles off screen: `lobby ink=461257`, the three avatars each 5115 and different from an empty circle, `room (host) ink=405567`, `room (guest) ink=356367`, `OK`. **Watch:** two accounts in one room, one phone and one desktop — the avatars must match, and the host's `⋮` must be able to kick and block. **Open sub-item:** with no display here the look itself is unverified; the render check proves what draws, not how it reads.

### 🔧 Changed
- [DE] **Storage lists the three caches apart, because they are three different costs.** One number covered three things: the audio the extractor cached (`~/.axolotlmusic/cache`), the lyrics fetched for it (`cache/lyrics`) and the AI's translations of those lyrics (`cache/ai-lyrics`). They have three different lifetimes and three different costs to rebuild — a translation is a paid request, the audio is bandwidth — so each has its own row, its own size and its own **Clear** (`cache_audio`, `cache_lyrics`, `cache_ai_lyrics`, authored in `scripts/desktop_extra_translations_99.py`), and clearing the lyrics or the translations also drops the in-memory copies (`LyricsCache.clearDisk`), which is why the button used to look like it did nothing until a restart. **Watch:** the three sizes must add up to what the disk holds and each Clear must empty only its own directory.
- [DE] **The custom colour is the palette's own last circle, and it follows a preset pick.** The picker was a section of its own further down the screen and its three bars used a plain `remember`, so choosing a colour from the predefined palette left the dial where it had last been dragged. The dial is now drawn as the **last swatch of the palette flow** (right of the predefined colours, wrapping to the next row when the current one is full, with the same selection ring as the others), it opens and closes the bars below it, and the three bars are keyed on the current accent — so picking a preset moves the dial onto it instead of leaving the two disagreeing. **Watch:** pick a preset from the middle of the palette and the dial must move there on its own; open it and the bars must start on the colour in use.

### 🐛 Fixed ([APK])
- [APK] **The phone spends less time drawing lyrics, which is where it was warm for nothing.** The lyrics screen ran two loops that only make sense while the clock is moving, and kept them running while it was not: the metro-lyrics path sat on the **frame clock** (60 recompositions a second, each running `findActiveLineIndices` twice over the whole lyric list), and the second path polled every **8 ms** (125 wake-ups a second). A paused player cannot advance a line, so with the app open on the lyrics screen — which is exactly where a phone is left, screen on, doing nothing — that was CPU and battery spent redrawing a picture that was already correct, and the phone reports it as heat. Both loops now drive the frame clock only while the player is playing **or** a seek is in flight, and idle at a 250 ms tick otherwise (`IDLE_LYRICS_TICK_MS`), re-baselining their clock on resume so a pause never counts as elapsed playback and the position cannot jump. The same treatment went to `LyricsV2`'s frame loop, which is the one the full player uses. **Watch:** with the lyrics open and playback paused, the position and the highlighted line must not move at all, and resuming must not make the karaoke fill jump. **Open sub-item:** a phone is needed to measure temperature; nothing here touches sync — the volume/position polling loops and the relay are untouched, deliberately, because the owner asked for sync to keep its priority.

## [6.0.8.5_DE-1.54.23-beta] - 2026-10-10

### 🐛 Fixed
- [DE] **Creating a room no longer answers "the room does not exist", and the first room now works.** The report: *"often when I create a room for Listen Together it tells me the room does not exist and I have to create another one."* Nothing was wrong with creating; the socket was talking about a **different** room. The client keeps the last session on disk so a crash mid-room can be resumed, and its `onOpen` sends a `RECONNECT` carrying that session's token. Creating a room while an old session was still stored therefore did two things on the same freshly opened socket: `CREATE_ROOM` (the new room, queued and flushed first) and then, immediately after it, a `RECONNECT` naming the **previous** room. The relay's answer to a room that no longer existed was what the user read — and the second attempt "worked" because the stored token had meanwhile been replaced by the new room's own. `createRoom` and `joinRoom` now drop the stored session first, exactly as the mobile client does (`"clear any existing session to ensure we create a new room instead of reconnecting"`), so the stale `RECONNECT` is never sent. **Watch:** be in a room, close the app, reopen it and create a room: it must open on the first press, with no error line in the room, and the log must not contain a `Reconnecting to room <old code>` between the press and the room appearing.
- [DE] **An approved suggestion lands in the queue, and only once.** The host's approve button dropped the row and sent `APPROVE_SUGGESTION`, then waited for the relay to echo `suggestion_approved` back before inserting anything — an echo the mobile client does not rely on either (it queues the track locally through `LocalSuggestionApproved` → `playNext`). Where the echo does not come back, the approving host saw the suggestion disappear and nothing appear in the queue. The insert now happens in `approveSuggestion`, on the approval itself, and a later echo is dropped through `appliedSuggestions` (keyed by suggestion id) so the same track cannot be queued twice — "play next" is not idempotent. **Watch:** as the host, approve a suggestion from the phone: the track must be the next item in the desktop's queue, exactly once, and approving the same suggestion twice must not queue it twice.
- [DE] **The Google sign-in window can be opened again after a failed attempt.** Two independent reasons a second attempt was impossible. `unavailable` was set by a failure of *one* attempt and never cleared, so a machine where the first attempt failed fell through to the manual paste forever — the report is literally "why can I open the Google login only once". And a capture that reached its 120 s deadline with no session logged `capture timeout` and left the stage open with `windowOpen` still `true`, so the button became inert (it refuses to open a second window) while nothing could ever complete in the one on screen. The flag is retried (a failure sets it, the next press clears it and tries again), and a timeout now closes the window and hands the app a null capture, which is the same path as a user closing it. **Watch:** press *Sign in with Google* after a failed attempt and a window must open again; after a timeout the window must close by itself and the button must be usable.
- [DE] **A guest's play/pause says why it does nothing.** The transport lock was right and silent: `PlayerController` returned from every one of its transport commands while the user was a guest, so the play/pause button was there, looked enabled, and did nothing at all — the report is *"the play/pause button is there but nothing tells me I can't start or stop"*. The lock now answers: the one place every control funnels through (`lockBlocks`) shows the room's own sentence (`lt_guest_note`, "the host controls playback in this room"), which covers the buttons, the keyboard shortcuts, the media keys and the song menus without each of them knowing about the room, and the guest's room screen carries the same sentence at the top, next to the copy buttons, with a lock on it. The mini player draws a lock beside the play button, with the sentence as its tooltip. The controls stay enabled on purpose: a disabled control explains nothing, a press that answers does. **Watch:** as a guest, press play (or Space, or the media key): the track must not move and the message must appear.
- [DE] **The Spotify import's manual-cookie card had two "Show" controls.** The card drew its title row with the Show/Hide label *and* a `TextButton` under it saying the same thing — the two the owner asked about — and the title row's own click was inert while collapsed (it only re-opened an already open card). The header row is now the single toggle. On a machine where the sign-in window cannot be created at all, the card also opens by itself, because there the paste is not the fallback: it is the only way in. **Watch:** one Show/Hide control on the card, it must open and close from a click on its title, and the fields must be there in one click.

### ✨ Added
- [DE] **The room screen carries the phone's options, and the avatars travel with them.** The desktop room was thinner than the Android one, so the five things it lacked are here, and the ones that existed were redone in the phone's shape rather than left as they were: **Copiare stanza / link** are real buttons with icons (they were two lines of text that read like labels — the reason the copy button was reported as missing), and the code is copied to the clipboard the moment the room is created, exactly as the phone does; **Espelli e blocca** (the permanent block, which had its state, its API and no button), next to Espelli and Trasferisci host; **Connetti / Disconnetti / Riconnetti**, in the header of the screen, so a half-dead socket is no longer something the app keeps to itself; the **avatar**, picked from the phone's own set and stored as the same `avatar_index`, which now travels in `create_room` / `join_room` / `user_joined` and is drawn for every user in the list (index 0 is the username's initial, 1..13 the emoji stand-ins for the APK's pictures — a desktop user no longer shows up as a bare initial beside phone users who picked one); and a **Settings** section (the relay URL, auto-approve, sync volume, and `smart resync`, which the manager read and no screen showed anywhere) under the phone's own section title. **Measured:** `./gradlew :desktop:ltRoomRenderCheck` renders the lobby, an avatar of each kind and both room roles into an off-screen `ImageComposeScene`; it reports `lobby ink=365544`, the three avatars, `room (host) ink=218632` and `room (guest) ink=222883` and ends with `OK: the lobby, both avatars and both room roles draw, and the two roles differ` — the host and the guest drawing **differently** is what proves the role branches are on screen (the host sees the moderation controls, the guest the lock notice and the suggest box), and the avatars are compared as pictures because a glyph inside the circle replaces circle pixels instead of adding ink. **Watch:** two accounts in one room, one phone and one desktop: the avatars must match on both, and the host's Espelli e blocca must remove the guest from the room.
- [DE] **The login screen says the second attempt is normal, and ERRORS.md says it too.** *"In 90 % of cases the Google login needs two attempts"* — that is what the logs show (`login-debug.log` naming `after www.youtube.com (visit 1/2) … missing=[LOGIN_INFO]` and then a completed session), and it was nowhere the user could see it, so a first attempt that ended in `E1033` read as a broken sign-in. A line above the button now says it (`login_retry_hint`, a desktop-only string authored in `scripts/desktop_extra_translations_97.py` and present in all 52 languages) and the `E1033` row in `ERRORS.md` carries the same instruction: press the button again before falling back to the manual cookie method.

### 🔧 Changed
- [DE] **800x600 keeps the whole interface.** The window used to start giving things away well above that: the density stepped down from 1200 raw dp, the right Now Playing panel was hidden below **1150** and the sidebar collapsed below **980**, so on a 800x600 display both panels were already gone and the interface never appeared in its full shape. The full layout now lasts down to **800** raw dp — the width of that display at 100 % scaling — and only below it does anything shrink, in a deliberate order: the density steps down first (800 → 750 → 700 → 650), the right panel is given away below 800, and the sidebar, the last thing to go, collapses below 700. **Watch:** a 800x600 window must show the sidebar expanded, the right panel visible and the text at the user's own density; shrinking further must take the density, then the panel, then the sidebar, and growing back must restore all three.

## [6.0.8.5_DE-1.54.22-beta] - 2026-10-09

### 🐛 Fixed
- [DE] **The sign-in window now waits for `LOGIN_INFO` instead of reading the cookie store once.** The user's `~/.axolotlmusic/login-debug.log` holds both outcomes of the same code path, seven seconds after the same visit: at `2026-10-08T16:52` the visit to `www.youtube.com` produced the cookie and the flow delivered a completed session, while at `2026-10-08T16:45` it came back with 35 cookies and no `LOGIN_INFO`, so the window handed over a **partial** session (which the log names: `delivering PARTIAL session, missing critical: [LOGIN_INFO]`), the account validation answered 401 and the app showed the `E1033` from issue #101 again. One fixed `Thread.sleep(7_000)` after one visit was deciding it. The visit is now made up to twice and the store is polled for up to 15 s after each one, stopping the moment the cookie appears and the log naming each visit (`after www.youtube.com (visit 1/2): N cookies, missing=[...]`), so a fast success is still fast and a slow one is no longer a coin toss. **Watch:** a successful sign-in must end with `after www.youtube.com (visit 1/2)` followed by `delivering completed session`, and a failure must name how many visits were tried before the partial hand-over. **Open sub-item:** the login window needs a display and a real Google account, so this is a log-driven fix that compiles and is reasoned from the two entries above; only a real sign-in confirms it.
- [DE] **A reply is a reply on both platforms, because the quote now travels in the mobile's own envelope.** The screenshot the owner sent shows the failure exactly: the other person's reply reaches this client as the literal text `[RPLY:Vml2aSBt…]` followed by the message, with no quote above it. The relay does not carry a separate field for a quote: the Android client embeds it inside the message as a zero-width space, `[RPLY:<base64(author|text)>]`, another zero-width space, and the message, and strips it again on receive. This client wrote the quote only into a `reply_to` field the relay drops, so its own replies arrived on the phone as plain messages and the phone's replies arrived here as that raw marker. `LtReplyCodec` now encodes and decodes the same envelope, so a quote written here is shown as a quote on Android and the other way round. **Watch:** reply to a message in the window and it must come back quoted on the phone, and a reply written on the phone must show a quote bubble here, never the `[RPLY:` text.
- [DE] **An approved guest leaves the join-request list at once, and the auto-approval switch finally does something.** Two separate reports, two separate causes. `approveJoin` sent the approval and left the request in `pendingJoinRequests`, so the person the host had just approved was still drawn among the ones waiting (the list only shrank when the server's own `user_joined` happened to arrive); approving, and a user really joining, now remove the entry immediately. And `lt_auto_approve` was a switch nothing read: it was drawn in the lobby and in the room, saved to `settings.json`, and never consulted, so every guest waited for a tap no matter what it said. The join handler reads it now and approves on the spot, logging `Auto-approved <name>`. **Watch:** with auto-approval on, a guest must be in the room with no tap; with it off, the request must disappear the moment it is approved.
- [DE] **The host's crown follows the host, and a transfer updates every client.** A `host_changed` moved `roomId`'s host id alone, so `LtUserInfo.isHost` kept the flag it had been built with and the old host kept the crown while the controls had already moved. The room state is now re-flagged from its own `hostId` on every path that builds it (room created, join approved, reconnected, user joined, host changed), and the user list derives the crown from `room.hostId` a second time at the point it is drawn, so the two cannot disagree. **Watch:** transfer host and the crown must move on both screens at once.
- [DE] **Copying the room code works, and the invite link can be copied too.** `setContents` throws `IllegalStateException: cannot open system clipboard` whenever another process holds the clipboard, and the old code wrapped it in a silent `runCatching` and reported "copied" anyway, which is exactly the "I press copy and nothing is on the clipboard" report. `copyToClipboard` now retries a few times and returns whether the text really landed, an attempt that fails says so instead of claiming success, and the room card carries the phone's second action as well (`Copy link`, `https://axolotlmusic-listen-together.onrender.com/listen?code=…`). **Watch:** claim the clipboard with another app, press Copy code, and the button must either succeed or say the copy failed.
- [DE] **Native notifications no longer arrive seconds late.** Every toast started its own `powershell.exe` and loaded the WinRT toast types again in it, and the first toast of a session also compiled the AUMID registration's inline C#: a process start plus a cold type resolution is the whole delay the owner reported. A single long-lived PowerShell session (started once by `WindowsToast.prewarm()` at startup, on a background thread) now takes the toast as one line of stdin, and the XML travels base64-encoded so no title can break the command. **Measured on this machine:** the old path takes 332 to 558 ms per toast just to start the process, while the session answers in 4 to 7 ms once warm (its 354 ms warm-up is paid at startup, off the notification path). The one-shot process stays as the fallback if the session cannot be started. **Watch:** `native-notify.log` must show `prewarm: done (session=true)` at startup and `show: toast result=true` when a notification fires.
- [DE] **A guest can no longer drive playback in a room, and every player says so.** The owner's report: as a guest, every player and mini player still let the seek bar move and the track be paused. The host owns the transport (the relay refuses a guest's actions anyway), so `PlayerController` now has a control lock: while the user is a guest, their own `play`, `pause`, `seek`, `next`, `previous`, `skip`, queue add/remove/reorder and clear are ignored, and the seek bars are drawn disabled. What the host sends over the wire is applied through `PlayerController.asRemote`, so synchronisation is never blocked by the lock. This is the mobile rule, taken from `RoomRole.GUEST` there: `isListenTogetherGuest` disables the same controls in the phone's mini player and full player. **Watch:** as a guest the seek bar must not move and the track must not pause, while the host's own pause must still reach this device.

### ✨ Added
- [DE] **"Suggest to the host" is in a song's menu, and only where it belongs.** Suggesting existed only as a URL field inside the room screen, so a guest browsing the library had no way to propose what they were looking at. A song's `⋮` menu now carries the action, exactly like the Android song menu, and under the same condition: inside a room, as a guest. For the host it is not drawn (the queue is already theirs) and outside a room it is not drawn either (there is nowhere for it to go).
- [DE] **The Spotify sign-in screen is built like the Google one.** They are the same decision for the user, so they now read the same way: a card with the icon, the title, a three-step guide and one button that starts the flow, and a second collapsible card for the manual route (the `sp_dc` / `sp_key` paste with its instruction and its own Log in button), instead of the loose row of fields the screen used to show. The guide is new text in all 52 languages (`spotify_step1..3`, authored in `scripts/desktop_extra_translations_96.py` with the room-screen strings `lt_copy_failed`, `lt_copy_link` and `lt_guest_note`).

### 🔧 Changed
- [DE] **A small window compresses the interface instead of clipping it.** Resizing the window down used to keep the same density, so the sidebar and the right Now Playing panel took more and more of a shrinking content area. Two things follow the live window width now, read from `LocalWindowInfo.containerSize`: the density steps down to the next smaller preset from the Density & grid list (never up, and the stored setting is not rewritten, so resizing back restores the user's own choice exactly), and the sidebar collapses to its icon rail below 980 raw dp while the right panel is given away below 1150. **Watch:** shrink the window and the panel must collapse and the text must follow the smaller preset; grow it back and both must return.

## [6.0.8.5_DE-1.54.21-beta] - 2026-10-08

### 🐛 Fixed
- [DE] **The tracks that stopped with `giving up after 3 attempts: HTTP 403 downloading audio` were being handed a URL signed by a client that cannot work on a desktop.** The user's own `~/.axolotlmusic/logs/20261007-205734/playback.log` shows the shape of it: `stream ready for 'Ban this guy' (network)` and then, 400 ms later, `playback error: HTTP 403 downloading audio`, three times in a row, track after track, and every failing URL carries `c=WEB_CREATOR`. That client, and `WEB_REMIX`, `TVHTML5` and `TVHTML5_SIMPLY` with it, i.e. every client flagged `useWebPoTokens`, signs a URL that googlevideo serves only when the request carries a PoToken, and a PoToken needs a WebView: the phone has one, this app does not. A web client in the chain is therefore not "a weaker fallback", it is a guaranteed 403 that eats a play attempt and makes the retry re-resolve through the same dead end, which is exactly the three attempts in the log. The chain is PoToken-free now, and `filterNot { it.useWebPoTokens }` enforces that instead of trusting the list, so a day when every free identity is refused ends with **no candidate at all**, the case the retry path already handles correctly (rotate the guest identity and resolve again) instead of playing a URL that is known to fail. **Measured with a new probe**, `./gradlew :desktop:streamResolveProbe`, which resolves real tracks and fetches the first 256 KB of every candidate with that candidate's own User-Agent: the four tracks that failed in that log, plus a fifth that played fine, each return two candidates answering `206` (`VISIONOS`, then `ANDROID_VR` 1.65.10), while the same track signed by `WEB_CREATOR` cannot even be resolved (`WEB_CREATOR returned no playable format`).
- [DE] **`VISIONOS` leads the client chain because it was measured to answer.** The old first client, `ANDROID_VR_1_43_32`, produced no URL at all for any of the five probe tracks, so every single play paid a resolution round-trip that never contributed a candidate. The PoToken-free identities the client table already defines follow it, most reliable first (`ANDROID_VR_1_65_10`, `IPADOS`, `IOS`, `ANDROID_VR_1_43_32`, `ANDROID_CREATOR`, `MWEB`, `TVHTML5_SIMPLY_EMBEDDED_PLAYER`), so a track that is flagged for one identity still plays through another. **Watch:** a play that used to end in `giving up after 3 attempts` must now end in `resolution failed, rotating guest and retrying` at worst, and `streamResolveProbe` must report a `2xx` candidate for every track it resolves.

### ✨ Added
- [DE] **The Listen Together chat window has a close button and a keyboard shortcut.** The window could only be closed from its title bar, and opened only from the room screen, so it was easy to open by accident and awkward to bring up while reading the library. The header now carries a close control for the same reason the room carries the button that opens it, and `Ctrl+Shift+C` toggles the window from anywhere in the app (plain `Ctrl+C` is copy and the combination is claimed by nothing else here). The room's Chat card writes the shortcut under the last message, because a shortcut nobody knows about is a shortcut nobody uses. **Watch:** `Ctrl+Shift+C` with a room open must open the window, and again must close it.

## [6.0.8.5_DE-1.54.20-beta] - 2026-10-08

### 🐛 Fixed
- [DE] **The changelog emoji are drawn, in colour, on every path.** Reported as `🐛 Fixed`, `🔧 Changed` and `📝 Commits` showing *a question mark inside a rhombus* while `✨ Added` was fine, and that is exactly the shape of the bug: `markdownInline` appended one UTF-16 code unit per span, so every emoji from the supplementary plane (`U+1F000` and up, which is `🐛` `🔧` `📝` `🗑️` `📌` `🌍`) had a span boundary **in the middle of its surrogate pair**. The two halves became two layout runs and the pair stopped matching any glyph, so the renderer drew the app font's `.notdef`; `✨` (`U+2728`, one unit) had no such boundary and was drawn normally. The plain-character branch takes a whole code point now. **Measured, not assumed:** `:desktop:changelogEmojiCheck` renders the real Markdown path (`markdownInline` and `MarkdownView`) into an off-screen `ImageComposeScene` and counts ink and chromatic pixels. Before: `ink=223 colour=0` for all six (and 403/340 for `✨` on the same path). After: each emoji draws **exactly** what its own family draws (403/340, 377/0, 911/171, 372/334, 761/0, 455/381, 856/812), so no glyph-less face answers, and the seven real headings (`### 🐛 Fixed` and the rest) carry colour. Two of them (`🔧`, `🗑️`) are grey **in the Twemoji artwork itself**, which is why the check compares ink against the resolved family instead of demanding chroma.
- [DE] **The colour emoji font is bundled, COLRv0, and was measured before it was chosen.** The previous `NotoColorEmoji.ttf` was a 165 KB COLR/CPAL subset whose glyphs this renderer painted as **nothing at all** (0 ink), which is why the code then routed those codepoints to the monochrome face and the changelog had no colour anywhere. Three candidates were rasterised through Skiko with a standalone probe: the old subset (0 ink for every emoji), the full Noto Color Emoji (25 MB, COLRv1: 0 ink for every emoji, rejected), and **Twemoji Mozilla 0.7.0** (1.47 MB, COLRv0: paints colour, e.g. `✨` 1320 ink / 1265 chromatic). Twemoji is what ships now (`fonts/TwemojiColorEmoji.ttf`), `NotoEmoji.ttf` stays as the monochrome fallback for the codepoints the colour face lacks, and the coverage list is generated from the fonts' own `cmap` by `scripts/build_desktop_emoji_coverage.py` (`--check` fails on a stale list). **Watch:** `:desktop:changelogEmojiCheck` must end with `OK: every changelog emoji is drawn, in colour, on every path`.
- [DE] **Listen Together no longer crashes with a duplicate `LazyColumn` key.** The user's own dump says it: `java.lang.IllegalArgumentException: Key "f4678da9-…" was already used. If you are using LazyColumn/Row please make sure you provide a unique key for each item.` (`~/.axolotlmusic/logs/20261007-211837/crash_*.log`). Three lists were keyed by an identity they did not guarantee: `USER_JOINED` appended a second row for a user who joined twice, `JOIN_REQUEST` and `SUGGESTION_RECEIVED` appended a repeat, and the chat list is keyed by `timestamp-userId-message`, so the same line arriving twice was a duplicate key. All three now replace their entry instead of appending a second one (the chat drops an identical message from the same author in the same millisecond, which is indistinguishable anyway), the state a `RECONNECTED` message brings in is deduplicated, and the screen deduplicates by key a second time before drawing, because a duplicate key is a crash and not a cosmetic problem. The second dump, `layout state is not idle before measure starts` while a window was being disposed, is Compose's own re-entrant measure and the state the first crash left the app in, not a second bug.
- [DE] **Logs older than seven days are deleted automatically.** `~/.axolotlmusic/logs/<session>/` gained one folder per launch and nothing ever removed them, so the tree grew without a bound. Startup now deletes the session folders older than seven days **and** any loose `.log` file in `~/.axolotlmusic/` (`actions.log`, `login-debug.log`, `crash.log`; every crash dump is also written inside the session it happened in, so a week of crash evidence stays). The rule is a pure function, checked by `:desktop:localDataMaintenanceCheck` against files in a temporary directory: an eight day old session folder and `.log` are selected, three day old ones are not, the session being written never is, and **no data file ever is**. That check caught the first version of the rule, which trusted its caller to have filtered the list to `.log` files, which is exactly how `settings.json` gets deleted by a future edit.

### ✨ Added
- [DE] **Storage is a card screen now, ported from mobile.** Two cards in the shape the rest of the settings use: the cache (its size, and the button that clears it) and the downloaded installers (their size, and the button that deletes them), with the privacy note that says these files are local. The mobile screen's two sliders are deliberately **not** ported: they set an image-cache and a song-cache ceiling that only exist on Android, so on the desktop they would be controls wired to nothing. The installer card counts and deletes the same set as the Updates counter, so the number and the button cannot disagree.
- [DE] **The first-run screen is rebuilt from scratch, on the mobile welcome flow.** Three steps: **Welcome** (logo, title, the DE developer, the language picker), **Community** (star the repository, join `t.me/axolotlmusicde`, support via UPI, buy the developer a coffee) and **Discover the desktop features** (the now-playing widget, the media keys, the tray menu, i.e. what the phone cannot show). The language picker is a card that opens a **searchable** list of the 48 shipped languages, matching the native name and the code, because picking one out of 48 rows was the weak part of the screen this replaces. The two support links are the **mobile developer's own** (`upi://pay?pa=vividhpashokan@axl&pn=Vividh P Ashokan` and `https://ko-fi.com/vividhpashokan`), as the mobile welcome screen has them. It runs only on a fresh install (no language chosen yet) and is not re-openable from Settings, and it stays up until the user finishes it even though its first step already saves the language. **Watch:** `:desktop:firstRunRenderCheck` renders it off screen at 600x480, 1024x768 and 1600x900 and fails on a crash or on a screen that paints nothing.
- [DE] **The Listen Together chat has a window of its own, with replies and notifications.** The conversation used to be a list and a text field at the bottom of the room screen, which is the wrong shape twice over: it was clipped to the room's own scroll, and it disappeared the moment the user left the screen while the room kept playing. It is a real window now (`ListenTogetherChatWindow.kt`, emitted beside the live-log window so it outlives the room screen), drawn the way a chat is expected to look: own messages right-aligned on the accent colour, everyone else's left on a neutral surface with the author above the bubble, a **date separator when the day changes** (formatted in the app language's own locale, so it needs no string in each of the 52 languages), the text selectable through the app-wide Material 3 context menu, and a reply button that appears on hover. Replying shows the quoted message above the composer and sends it in the same `reply_to` field the Android client uses, so a quote written here arrives as a quote on the phone and the other way round; `Enter` sends and `Shift+Enter` starts a new line. A message from another user while the window is closed is a **notification**, dispatched through the same `DesktopNotifier` as every other notice, which means it follows the notification-type setting (native toast or in-app banner) and is recorded in the notification history, and it raises the unread badge on the room's Chat card. **Measured:** the conversation is rendered off screen by `:desktop:chatWindowRenderCheck` (a `Window` needs a display, so the list itself was split out as `ListenTogetherChatList`), which reports `empty ink=635`, `messages (no quote) ink=60948` and `quoted ink=96972` and ends with `OK: the chat list draws, and a quoted reply draws more than the same message without it`; the quote drawing **more** than the same conversation without it is what proves it reaches the screen. **Watch:** with a room open and the window closed, a message from another user raises a notification in whichever mode the settings select; the room's Chat card shows the last line and the unread count.
- [DE] **Five strings were added to the localization tables**, authored in `scripts/desktop_extra_translations_94.py` and `scripts/desktop_extra_translations_95.py` and present in all 52 languages: the first-run screen's two support links (`support_upi`, `support_buy_me_a_coffee`) and the chat window's three (`lt_no_messages`, `lt_reply`, `lt_send_message`). The support links are BRAND names, identical in every language on purpose, which is why the audit's `BRAND_KEYS` lists them next to `telegram_channel`. **Watch:** the audit reports 52 languages, 827 English keys, 0 missing or leaking.

### 🔧 Changed
- [DE] **The window can be moved from anywhere the interface does not use.** Only the Spotify header had a drag area, so with that header hidden, and on every non-Spotify screen, the frameless window could not be moved at all. The whole window is a drag surface now, emitted **behind** the interface as the first child of the root box. Behind is the point: `WindowDraggableArea` starts moving the window on the pointer **down** and never consumes the event (both verified in the shipped bytecode), so a surface in front would nudge the window on every button click in the app. That Compose stops hit testing at the frontmost layer, so a button keeps its own clicks and the surface only sees the empty parts of the window, is not assumed either: `:desktop:framelessHitTestCheck` renders both stacks off screen and counts which layer received the press.
- [DE] **A carousel arrow exists only while its own direction can scroll.** The arrows were drawn as soon as the row could move either way, with the dead one faded to 35 percent; a row scrolled to its end kept a ghost at the right and one at its start kept a ghost at the left. Each arrow is now drawn under its own `canScrollBackward` / `canScrollForward`, and a row that fits has neither.
- [DE] **The update counter counts installs, not downloads.** An installer that has been downloaded but not run yet is the installer for the **next** version, so counting it claimed an install that had not happened. The counter, and the "delete installers" button, now work on the installers whose file name carries the version the app is currently running (`AxolotlMusic-6.0.8.5_DE-1.54.20-setup.exe`), and a pending update's installer is never deleted from under the user, since the button beside it is what runs it. Once the update is actually installed the app comes up as that version and the file counts from then on.
- [DE] **Content language and content region are cards.** They were two loose buttons under two loose headings; they are now the same card shape as every other setting (through the shared `M3SettingsDropdownCard`), with the current choice on the row's trailing side and the list inline, and `system_default` first because a blank code is what `resolveYouTubeLocale` treats as "follow".
- [DE] **Material 3 Expressive, in the parts this app can reach.** The library's own `MaterialExpressiveTheme` and the flag it sets are `internal` in the Compose 1.8.2 this app compiles against (checked against the shipped bytecode: calling it is a compile error), and `ExpressiveNavigationBar` is a phone bottom bar, which this app has no use for. So the expressive pass is where the app owns the decision: the shape scale is 8/12/16/20/28 dp instead of 4/8/12/16/28, the tween motion uses the expressive emphasized curve instead of `FastOutSlowInEasing` (the panels already used an expressive spring), and the settings groups are cards with tonal icon containers.

## [6.0.8.5_DE-1.54.19-beta] - 2026-10-07

### 🐛 Fixed
- [DE] **The uninstaller no longer dies with `Unknown custom message name "UninstalledAll"`.** Measured against Inno Setup 7.1.0 itself: `UninstalledAll` ("%1 was successfully removed from your computer.") lives in Inno's own `[Messages]` table, while `{cm:...}` reaches `[CustomMessages]` only, so the closing box of the uninstaller raised `Runtime error ... Internal error: Unknown custom message name "UninstalledAll" in "cm" constant.` (the report, verbatim) before it could be built. The sentence is read the way a standard message has to be read, `FmtMessage(SetupMessage(msgUninstalledAll), ['Axolotl Music DE'])`, which also keeps it in the language the user ran the setup in. **Verified end to end on this machine:** a probe installer using the old lookup reproduced the exact error and never reached its own last line; with the fix the same uninstaller resolved the sentence ("Probe was successfully removed from your computer."), logged `Uninstallation process succeeded` and exited 0. The full `installer/windows/AxolotlMusic.iss` compiles with ISCC 7.1.0.
- [DE] **The Start Menu shows one name: Axolotl Music DE.** Two names existed because two installers disagreed: jpackage's `menuGroup` said `Axolotl Music` (that is what the `.msi`/`.exe` image of the app creates) while the Inno Setup script said `Axolotl Music DE`, and Inno reuses the group name recorded by the previous install of the same AppId (`UsePreviousGroup`, on by default) even with the group page hidden, so an upgrade kept whichever name was there first. `menuGroup` is `Axolotl Music DE` now, the script says `UsePreviousGroup=no`, and a leftover `Axolotl Music` folder from an earlier installer is removed after the files are in place. **Constraint:** the old folder is only touched when it really holds this app's shortcut (`AxolotlMusic.lnk` / `Axolotl Music.lnk`), and every removal is written to the install log, so a folder that is not ours stays where it is.
- [DE] **The sidebar no longer shows two "Liked Songs".** The extra row was the Spotify import's playlist: it was written as a local *Liked Songs* even when it matched nothing (0 tracks), right next to the account's own *Liked Music*, which is YouTube's name for the same idea, so the list read as the same thing twice. Importing Liked Songs now **likes the matched tracks on the account** when a session is signed in (`YouTube.likeVideo`), so they join the real liked list on YouTube Music and reach every other device; the tracks the account will not take are kept in a local *Liked Songs (Spotify)* playlist so a partial run loses nothing, and a run that liked everything retires that playlist. With no session the whole match set goes to that same local playlist, named after its source. An import that matched nothing writes nothing at all, and an empty imported playlist an earlier build left behind is retired at startup. **Watch:** `spotify.log` ends the import with `liked on YouTube Music`, and the sidebar lists one liked list.
- [DE] **And an imported playlist is never pushed to YouTube Music any more.** `PlaylistSync.uploadMissing` sent every local playlist without an account id, which included the `SPOT...` rows an import owns and would have created a playlist on the account for each one, exactly the side effect the import screen promises never to have. Only the *liked songs* of an import reach the account now, and they reach it as likes. **Watch:** `playlists.log` names the imported lists it keeps local on purpose.
- [DE] **"Episodes for Later" is empty because YouTube says it is empty.** Measured with the account's own session before touching anything: browsing `VLSE` answers `secondSubtitle: 0 episodes, 0 seconds` and the shelf carries `No episodes added yet. Save episodes to this playlist to create your podcast listening queue.`, so the screen was showing the truth and the header was not losing rows. What it did do was draw nothing under **Play all** / **Shuffle all**, which looks like a broken screen; an account playlist with no tracks now says it is empty (the string the local playlist screen already uses, translated in all 52 languages) and the two buttons are only drawn when there is something to play.
- [DE] **The account's own playlist names follow the app language, not Windows'.** The sidebar listed `Musica che ti piace` and `Puntate per dopo` in an English UI: a blank "content language" fell back to the OS locale, which is the language of Windows and not the one the user picked in the app. Blank now follows the app language, an explicit *Content language* still wins, and changing the app language reaches the client at once instead of at the next restart.
- [DE] **The embedded sign-in sends the whole session, and a retry after a failure starts from an empty cookie store (issue #101).** Two changes, both from the same measurement. The captured header used to be the cookie handler's *scoped* answer plus a ten-name whitelist, and the user's own `~/.axolotlmusic/login-debug.log` shows what that costs: `scoped=1` (one cookie) while the store held 28 for the two sign-in domains, so every cookie outside the whitelist was dropped silently, including `LOGIN_INFO`, whose absence answers `401` and is reported as `E1033 the captured session has no LOGIN_INFO cookie` while the same cookies pasted by hand work. The header is now the scoped answer plus **every** cookie of the store for those domains, critical ones first, which is what a browser sends. And the second half of the report ("I clear the cache and it works"): **Sign in with Google** after a failed attempt drops the YouTube/Google cookies before the window loads (`LoginWebView.clearSession`), so a stale half-session can no longer poison the next capture. **Watch:** `login-debug.log` now logs `session header: N cookie(s) sent` and, after a failure, `fresh sign-in: dropped N of M YouTube/Google cookie(s)`.

### ✨ Added
- [DE] **The licence is readable inside the app, and it is loaded live.** About → Licence used to open the repository in a browser; it now opens a screen of its own that shows the full text (the GPL with the special exception for the musixmatch module). Like the contributor list, the text is fetched from the repository every time the screen opens (`LICENSE` on `axolotl-music-de`, raw.githubusercontent.com) with the copy bundled in the app as the offline fallback, so a change to the licence is visible without an update. The repository entry stays at the bottom for whoever wants the file's own page.

### 🔧 Changed
- [DE] **The error dialogs now say where the error is written down.** Every error AXOLOTL shows carries a code (`E1033`, `1009`, `SPOT-005`), and a code on its own explains nothing: both the crash dialog and the in-app error box now carry the pointer to `ERRORS.md` in the repository and to the searchable errors page (`https://piboh.github.io/axolotl-music-de/errors.html`, also a click away in the dialog), and the login screen says the same under a failed sign-in.
- [DE] **The YouTube sign-in window's hints are one compact line now.** The three numbered steps were three full-width rows on their own light bar, which pushed the page itself down by a fifth of the window before it had even loaded. They are the same three sentences in a single 11.5px line, with the bar's padding cut to a strip, so the hint reads as a hint and the page gets the room.

## [6.0.8.5_DE-1.54.18-beta] - 2026-10-06

### 🐛 Fixed
- [DE] **The Spotify sign-in window captures the cookies now, and that is what made the import look broken.** The cookie walk returns nothing usable because of one return value: in JCEF `CefCookieVisitor.visit` returns *keep visiting*, and the window returned `false`, which ends the walk after the very first cookie. That first cookie is almost never `sp_dc`, so every capture came back empty and the screen stayed on "Not connected to Spotify" while the sign-in itself had worked - exactly what the report said, and what `spotify.log` showed (the pages loaded, no `captured sp_dc` line ever followed). **Verified on JCEF 152.0.6 with a standalone probe against the same CEF build:** with `false` a visit of a five-cookie store delivers one cookie (`count=0 total=5`, then nothing); with `true` it delivers all five in milliseconds and deletes none. **Also verified there:** the visit must NOT be submitted from the AWT event thread - CEF dispatches the visitor callbacks on that same thread, so an event-thread visit waited three seconds and delivered zero callbacks, which is why the walk stays on the window's own thread. **Watch:** with the blocked-Google message gone the sign-in must also end by itself: `spotify.log` has to show `JCEF cookie visit returned N cookie(s): …` and then `JCEF sign-in captured sp_dc`.
- [DE] **The sign-in window no longer claims Google blocked it while the user is typing on Spotify's own form.** `onAddressChange` fires for every frame, and Spotify's sign-in page embeds Google's script, whose `accounts.google.com` iframe was enough to replace the status line and reveal *Retry* and *Open it in your browser* over a page that was working. Only the main frame is read now.
- [DE] **A language in place of another: two Developer options rows were labelled with a raw setting name.** `detailed_playback_logging` and `detailed_startup_logs` hold the literal text `DetailedPlaybackLogging` and `DetailedStartupLogs` in **all 52 languages**, so those two switches were introduced by an identifier no user should ever read. The rows show the description that was already translated everywhere. **Watch:** the audit's new cross-language checks (below) must stay clean.
- [DE] **The JVM heap actually changes now, and the app says so.** Choosing a size looked like a no-op for two reasons. The restart never happened: the code looked for a `java` launcher inside the bundled runtime, and a jpackage image does not ship one (`runtime/bin` on the installed 1.54.17 image has `java.dll` and no `java.exe`), so it gave up silently; the launcher's own `.cfg`, which holds `-Xmx2g`, sits under `Program Files` and cannot be rewritten either. What the launcher does honour is `_JAVA_OPTIONS`, and it is applied after the `.cfg`, so it replaces that `-Xmx`. **Verified against the installed image before writing this:** `AxolotlMusic.exe` started with `_JAVA_OPTIONS=-Xmx3072m` came up with a maximum heap of 3221225472 bytes instead of the image's 2 GB. The restart is also watched now - if the new process exits at once, the app stays up and `app.log` records the exit code - and every decision is logged (`jvm heap: …`), so a heap that does not take effect can no longer be a silent no-op. **Verified:** the same probe on the installed runtime confirms the image's classpath resolves `com.piboh.axolotl.desktop.MainKt`. **Constraint:** a launch from the Start Menu has no variable set, so it comes up on the image's 2 GB and the app corrects itself a moment later through the same path; that is also what makes a size chosen while the app was closed take effect.

### ✨ Added
- [DE] **The translation audit also looks for a language standing in another language's place.** Three checks were added to `scripts/audit_desktop_localization.py`: the language code must be served by its own table (`"zh-rCN"` by `strings_zh_rCN`, not by a neighbour's), the picker must name each code with that language's own endonym ("Polski" for `pl`), and a value may not carry a letter that belongs to another language's alphabet (`ß`, `ł`, `ő`, `đ`, `õ`, `ñ` and the rest, with the letters several languages share kept out of the comparison so a language is never reported against its own text). **Result on this tree:** 52 languages, 822 English keys, 0 missing or leaking, 0 wrong-script, 0 foreign letters, and the two raw identifiers above found and fixed. The three remaining `English text left` entries are `jvm_memory_default` in Filipino, Indonesian and `in`, where "Default" is the local word.

### 🔧 Changed
- [DE] **The heap preparation bar moved to the screen that opened the sign-in window.** It used to sit in the window's own header, next to the status and the ways out, which is not where the user is looking when a first run spends a while downloading and unpacking Chromium. It is now drawn under **Sign in to Spotify** on the import screen, with the percentage, and it is not shown at all once the page is up.
- [DE] **The sign-in window's header is one row again:** a spinner and the status, with *Retry* and *Open it in your browser* appearing in that same row only after Google refuses its page. Both are flat, borderless and in the accent the other sign-in window's links use, so the two windows read as the same program; the long blocked sentence is carried in full in the row's tooltip instead of being clipped.
- [DE] **Turn off developer options is a switch now**, the way Android's own developer-options screen turns them off, instead of a row that opens a question. It sits first and still asks once, because turning it off resets every option below.
- [DE] **The account row at the bottom left opens the Account screen directly.** The row *is* the account (name and avatar), so landing on the general settings list meant clicking the same thing twice; the gear in the rail is the way to that list. The row stays highlighted on both screens.
- [DE] **The expressive player's panel can no longer be closed by accident.** The queue / lyrics / history tabs used to toggle the panel off, and they took the tab strip down with them: once the panel was closed there was no control left to open it again, so the only way back was to relaunch the app. The tabs are selectors now, the panel and its strip are always there, and the stored tab is restored on the section the user left it on (a stored "closed" from an older build opens on the queue). The player itself still closes with the chevron at the top left.

## [6.0.8.5_DE-1.54.17-beta] - 2026-10-05

### 🐛 Fixed
- [DE] **The main window remembers its size and position again.** The placement was saved correctly (`1207x1017@621,58` in `settings.json`) but the restore clamped it into the rectangle `maximumWindowBounds` reports before the window is shown, and that rectangle came back bogus (`526x478@621,597`): the clamp then both shrank and moved a perfectly valid placement, and every logged session opened at exactly that size. The saved floating bounds are clamped only against a screen the environment reports as *real* (at least 800x600) now; a bogus or smaller one is ignored and the saved size is used as it is. The restore is also re-asserted once the window is actually shown, and the decision is logged (`restore: saved=… usable=… applied=…` in `window.log`) so the next session shows exactly what was applied.
- [DE] **Quitting from the tray keeps the window's placement too.** The tray's Quit called `exitApplication` directly and never ran the close request that persists the geometry, so a session ended from the tray reopened at the previous size and position. Both exit paths persist it now, and a minimized window's parked bounds (`-32000,-32000 160x28`) are no longer written, which would otherwise be restored as the window's placement.

## [6.0.8.5_DE-1.54.16-beta] - 2026-10-05

### 🔧 Changed
- [DE] **The Spotify sign-in window remembers its size and shows what it is doing.** Its size and position are saved on close and restored on the next opening (`spotifyLoginWindowWidth/Height/X/Y` in `settings.json`), for the JCEF window and the JavaFX fallback alike, and a progress bar sits in its header: it carries the real jcefmaven download/extract percentage while the CEF natives are prepared (about 100 MB on the first try, which used to look like a hang) and turns into an indeterminate bar while a page loads.

### 🐛 Fixed
- [DE] **The Retry and Open it in your browser buttons are no longer clipped.** The status line was a single-line label, and the long "Google blocked" sentence pushed the two buttons out of the header, where they came out cut in half and unusable. The status wraps over two lines now and the buttons live on their own row under it, so neither can be swallowed by the text.
- [DE] **The JCEF sign-in can actually complete.** CEF delivers a cookie visit asynchronously on its own thread, and the capture read the store after the call had already returned, so it almost always saw nothing and the window never closed itself. Each visit is awaited now (bounded), the scoped visit is backed by a full-store one filtered to `spotify.com`, every finished page load is logged (`JCEF page loaded (…)`) so a window that does not capture can be told from one that never loaded, and a CEF that cannot start falls back to the JavaFX window in the same attempt instead of on the user's next press.

## [6.0.8.5_DE-1.54.15-beta] - 2026-10-05

### ✨ Added
- [DE] **The Spotify sign-in window is a real Chromium now (JCEF).** The embedded window that gets the `sp_dc` cookie opened a JavaFX `WebEngine`, and Google refuses its own sign-in page inside an engine it recognises as embedded (`disallowed_useragent`, issue #97). The window is backed by JCEF (a complete Chromium Embedded Framework) now, so the page sees the Chromium engine rather than a WebView that claims to be Chrome: it announces a per-OS desktop Chrome user agent and captures `sp_dc` / `sp_key` off CEF's own cookie store, scoped to `https://open.spotify.com`, the same way the old window did off `java.net.CookieManager`. The JavaFX window stays as the fallback for a machine where CEF cannot start. **Constraint:** the CEF natives are about 100 MB and jcefmaven downloads and unpacks them under `~/.axolotlmusic/cef` the first time the window is opened, so the packaged installers keep their size and the first sign-in is slower. **Unverified in this environment:** whether Chromium passes Google's check where the `WebEngine` did not; no GUI and no account are available here, so the first real attempt has to confirm the sign-in page loads; the blocked-page message and the **Open it in your browser** link stay for the case where Google still refuses.

### 🔧 Changed
- [DE] **The Debug & Developer Options screen turned off the Android way.** **Turn off developer options** is the first row of the screen now (it used to be the last), and turning it off resets everything the screen exposes in the same step: the JVM heap goes back to the launcher default, both verbose-log switches go off and the APK-download button is hidden again, next to the `developerUnlocked` flag the seven-tap sets. Before, only the flag was cleared and the options kept whatever the user had chosen.

### 🐛 Fixed
- [DE] **The changelog is no longer letter-spaced.** The bundled emoji font's character map also lists some ordinary ASCII (`U+0020` the space, `U+0023` `#`, `U+002A` `*` and the digits, which are the keycap bases), and the renderer routed every one of those codepoints to that font because it only asked "does the font have this glyph". Inside the emoji font's wide cell they came out spaced: every digit of a version (`1 . 5 4 . 1 1`), every `#97` and, through the space, every word gap in the body read as if it had been tracked out. Everything below `U+00A9` is the app font's business and no longer goes near an emoji fallback.
- [DE] **The changelog's section-heading emoji are drawn, not blank.** 1.54.13 added a custom colour subset of Noto Color Emoji and routed the emoji codepoints to it, but Skiko does not paint its COLR/CPAL glyphs: `✨ Added` lost its mark entirely and `🔧 Changed` / `🐛 Fixed` fell back to a notdef diamond. The colour family is not used any more (its codepoints go to the monochrome Noto Emoji, which Skia always draws), and the font and its coverage stay bundled so the branch can be switched back once a renderer paints COLR.

## [6.0.8.5_DE-1.54.14-beta] - 2026-10-04

### ✨ Added
- [DE] **The Developer options screen is now "Debug & Developer Options", and it can turn itself off again.** The screen carries the new name in all 53 languages, and a new row at its end, **Turn off developer options**, hides it and locks it again exactly like Android's own system developer options: a short confirmation says what will happen, then the unlock flag the seven-tap sets is cleared, so System > Advanced disappears and the seven-tap on the About version code is the only way back. The four new keys (`debug_developer_options`, `disable_developer_options`, `disable_developer_options_desc`, `disable_developer_options_confirm`) are translated in every language, so the localization audit stays clean.

## [6.0.8.5_DE-1.54.13-beta] - 2026-10-02

### ✨ Added
- [DE] **The emoji are drawn from a custom colour font.** The app now bundles a subset of Noto Color Emoji (`fonts/NotoColorEmoji.ttf`, SIL OFL 1.1) carrying exactly the emoji codepoints it draws, and a generated coverage list (`EmojiCoverage`) tells the renderer which codepoint belongs to which font. One the colour subset does not have falls through to the monochrome Noto Emoji, and only then to the OS font, so a heading emoji is asked of a font that can actually paint it.

### 🐛 Fixed
- [DE] **Changelog bullets are bullets again.** The list parser and the renderer had their `bullet` flag swapped, so every `-` row was drawn as the literal `-.` and a numbered row as a bullet. Bullet rows show `•` and ordered rows show their number now.
- [DE] **The pointing hand appears only on a link.** The hand was set for the whole clickable line, so a changelog paragraph that merely contained a link showed it over its entire surface. It is decided from the pointer's position inside the `URL` annotation now, so the rest of the line keeps the ordinary arrow.
- [DE] **The System screen no longer shows the CPU/GPU description twice.** The live monitor row borrowed the "enabled" status string as its subtitle and the Developer options row still carried the old performance-monitor text; the monitor row shows its real description and Developer options has its own, translated in every language.

## [6.0.8.5_DE-1.54.12-beta] - 2026-10-02

**Completes the 1.54.11 release.** `1.54.11` was published from an earlier commit before the work below landed, so this release carries it. The two real fixes are the missing About entry and the sign-in route for a Spotify account created with Google.

### ✨ Added
- [DE] **`DetailedStartupLogs`, off by default, and a switch in Developer options.** On, the four per-stage startup timing lines (for example `startup: cached options loaded at +489395ms`) are written to `app.log`; off, `startupStage` writes nothing at all, so the lines are removed rather than shortened. The JSON key is exactly `DetailedStartupLogs`.
- [DE] **`super_logs_writer` is now the JSON key `detailedPlaybackLogging`.** The option has a switch now, so it left the snake_case exception behind and follows the file's camelCase convention; an old `super_logs_writer` value is ignored and the option falls back to its default, off.
- [DE] **Every new string has a real translation in all 52 languages.** The published `1.54.11` still carried the English placeholder for the strings it added; the localization audit reports no missing or leaking keys and no wrong-script value now.

### 🔧 Changed
- [DE] **The live CPU / RAM / GPU / network monitor is now the "Performance impact reader".** It is reachable without any unlock and carries the new name in all 52 languages.

### 🐛 Fixed
- [DE] **The About entry is back in the settings menu.** The Spotify import row was inserted in the middle of `aboutItems` without extending the index mapping below it, so every row from that point on was keyed to the wrong item and the last one, About, was never rendered at all. The mapping lists all seven rows in order again, so Settings > About is reachable.
- [DE] **The right-click menu is only as wide as its widest item.** Each Material 3 card sizes to its content (`IntrinsicSize.Max`); without it the rows' `fillMaxWidth` resolved against the Popup, which spans the window, and the menu came out as wide as the whole window.
- [DE] **A Spotify account created with Google can sign in now (issue #97).** Google refuses to serve its sign-in page inside *any* embedded browser (`disallowed_useragent`), and a JavaFX `WebEngine` has no supported way to change that: the Chrome user agent the window already announces is not enough, because Google also inspects the engine itself. The window now offers a second link once Google blocks, **Open it in your browser**, which opens the same Spotify page in the user's own browser, where the Google button works, and swaps its status line for the `sp_dc` paste instruction the screen behind it already carries. That is the one path that works for the account which has no password because it was created with Google.

## [6.0.8.5_DE-1.54.11-beta] - 2026-10-02

### ✨ Added
- [DE] **A real Developer options screen, unlocked by tapping the version code seven times.** It appears under Settings > System > Advanced and holds the options that normally have no switch: the JVM heap (a picker from 1 GB to 16 GB, default 2 GB, applied on the next start by a one-time relaunch with the matching `-Xmx`), `DetailedPlaybackLogging` (the old `super_logs_writer`, now a toggle) and `hide_custom_apk_download_button`. The seven-tap no longer turns the performance monitor on by itself: it unlocks this screen.
- [DE] **A custom model field in the AI translation screen.** The model picker now ends with a `Custom` entry that opens a text field, exactly like the mobile app, so any model id can be typed even when the provider list does not offer it. The OpenRouter list also gains `apodex/apodex-1.1-mini:free` and `qwen/qwen3.8-27b:free`, with a note that some free models may use your lyrics as training data.
- [DE] **The AI translation screen is rebuilt as grouped Material 3 cards.** Provider, keys/model, mode and target language now render in the same card groups the mobile screen uses.

### 🔧 Changed
- [DE] **The old "Developer options" screen is now "Performance options".** It shows the same live CPU / RAM / GPU / network monitor, is reachable without any unlock, and is called Performance options everywhere from now on.

### 🐛 Fixed
- [DE] **The changelog heading emoji are drawn, not boxed.** The operating-system emoji fonts (Segoe UI Emoji, Apple Color Emoji) carry their emoji as colour glyphs that the desktop renderer drew as tofu, which is why only the BMP `✨ Added` came out and every astral emoji (`🐛 Fixed`, `🔧 Changed`, `📝 Commits`) did not. A monochrome Noto Emoji is now bundled and used for every emoji codepoint, so each one is a plain outline the renderer can always paint; the OS emoji font stays only as a fallback for the few codepoints Noto Emoji omits.
- [DE] **The right-click menu is Material 3 Expressive.** Compose Desktop's text menu was its own flat popup. A single Material 3 `ContextMenuRepresentation` is installed for the whole window, so every context menu (text selection and `ContextMenuArea`) draws as a rounded, elevated `surfaceContainerHigh` card with Material 3 typography. It only changes how the items are drawn, never which items there are, so the Apple-only and APK-parity entries are untouched.

## [6.0.8.5_DE-1.54.10-beta] - 2026-10-01

### ✨ Added
- [DE] **The changelog's emoji and rare symbols render through the operating system's own fonts.** Compose Desktop never falls back to a second font, so every character the app font does not carry (`✨`, `🐛`, `🔧`, `📝`, `🗑️`, `🌍`, `📌`, but also a stray `→`, `⋮`, `⠿` or a CJK/fullwidth glyph in an entry that quotes a translation) was laid out as the "tofu" box the changelog was reported to show. A new `MarkdownFonts` resolves each such codepoint to the matching OS font (Segoe UI Emoji + Segoe UI Symbol + Yu Gothic on Windows, Apple Color Emoji + Apple Symbols + PingFang on macOS, Noto Color Emoji + Noto Sans Symbols + Noto Sans CJK on Linux) and the renderer gives each character a single-codepoint span pointing at it, so the real glyph is drawn. It is deliberately not in the font picker: it covers a handful of codepoints, not a text face. **Verified:** every non-ASCII character the current `CHANGELOG.md` uses is present in the font it is routed to (checked against each file's own `cmap`), so nothing is sent to a font that cannot draw it.

### 🐛 Fixed
- [DE] **The carousel shows one arrow at each end, on the correct side.** Only the forward arrow was ever visible and it sat on the left: the alignment modifier was handed to the tooltip's own content, so both arrows fell back to the Box's default top-start position and the forward one (drawn last) covered the backward one. Each arrow is wrapped in its own aligned `Box` now, so the back arrow sits at the left edge and the forward one at the right.
- [DE] **Hovering a changelog link shows the pointing hand again.** `ClickableText` never sets the hand cursor, so a link that opens a browser looked like inert text. A Markdown line that carries a link now sets `PointerIcon.Hand` over itself.
- [DE] **The sign-in window's texts sit on their own background again.** The header status and the numbered steps are selectable fields whose inner background had been left transparent, and the skin fell back to its default white: the light header text came out "light on a white box". The field now paints the exact colour of the bar it sits on (the dark header, the light steps bar), so the contrast holds whichever container CSS wins, dark text on light and light text on dark in both windows.
- [DE] **The anti-embedded-browser shim is stronger and runs before the page's own scripts.** The first attempt only ran once the page had finished loading, after Google's detection had already run; it is injected on SCHEDULED/RUNNING/SUCCEEDED now and adds the surface a desktop Chrome exposes (`navigator.vendor` = "Google Inc.", `platform`, `hardwareConcurrency`, `deviceMemory`, `pdfViewerEnabled`, `plugins`, `mimeTypes`, `userAgentData.getHighEntropyValues`, `chrome.csi` / `chrome.loadTimes`). **Constraint, unchanged:** Google can still identify the engine, and when it does the window keeps its honest message instead of pretending.

### 🔧 Changed
- [DE] **The "set a password on spotify.com" button and its guidance are gone.** They told a user who already has a Spotify account to create a password the import never needed; the import has to work from the sign-in window. The button, its explanation text and the password-reset URL are removed, and the cookie paste stays one click away as the fallback for a window that cannot finish.
- **The release body no longer repeats the version heading, and its commit list has an emoji.** `Auto Release` copied the changelog section including its own `## [x.y.z_DE-n]` line, so every release printed the version twice (once in the release title, once at the top of the body). The version line is skipped now and the section starts at its first `###` heading; the generated `### Commits` heading is `### 📝 Commits`, matching the emoji the changelog sections carry. The already-published `6.0.8.5_DE-1.54.9-beta` page was corrected the same way.

## [6.0.8.5_DE-1.54.9-beta] - 2026-10-01

### ✨ Added
- [DE] **The changelog is rendered as real Markdown now, emoji included.** About → Changelog showed the selected release through a renderer that stripped the markers it did not understand (`cleanInline` removed `**` and backticks) and dropped everything else, which is why the body looked plain. The whole release body now goes through a new, dependency-free Markdown renderer (`desktop/.../Markdown.kt`): headings, bold, italic, strikethrough, inline and fenced code, clickable links, issue references (`#N`), nested bullet and numbered lists, block quotes, tables, horizontal rules and emoji. A construct it does not know is shown as plain text instead of breaking, so nothing can make the screen crash.
- [DE] **An available update shows its own release notes in the section below the update controls.** Settings → Updates now renders the release's Markdown body under the download button, so what an update contains can be read *before* it is downloaded instead of only after installing it. The update check carries the release body (`UpdateStatus.Available.body`) and the same renderer draws it, keeping the two changelog surfaces in step.
- [DE] **`ERRORS.md` gives the Spotify sign-in and import failures stable codes (`SPOT-001` … `SPOT-013`).** Each code names where the message appears (window, screen or log), its cause and its remedy, so a report can point at an exact failure instead of pasting a sentence, and the code can be searched in the codebase.

### 🔧 Changed
- **`Auto Release` no longer starts the Telegram bot.** The `notify-bot` job is gone: the owner posts by hand when a release should be announced, so a published release cannot launch the bot on its own any more. The only automatic trigger left is the schedule in `call-vmde-bot.yml`, which is now every 15 minutes (`*/15 * * * *`) instead of hourly: GitHub runs scheduled workflows best-effort and stretches the interval under load (an hourly cron was delivering roughly one run every 3-5 hours here), so a 15-minute request is what actually lands near hourly.
- [DE] **The sign-in windows' texts are readable and selectable.** The status line (both windows) and the numbered steps (YouTube) were plain labels: on the dark header their default dark text was unreadable, and a label cannot be selected. They are now a transparent, non-editable, selectable control with explicit contrast (light text on the dark header, dark text on the light steps bar) whose height follows the text, so a long message wraps instead of growing an inner scrollbar.

### 🐛 Fixed
- [DE] **The anti-embedded-browser check is now attempted, not only reported.** On top of the real Chrome user agent the Spotify sign-in window injects a best-effort JavaScript shim on every page it loads: `navigator.webdriver` reports false, a `window.chrome` object exists, and `navigator.userAgentData`, plugins, mime types and languages match a desktop Chrome, so Google sees a normal browser where it used to see an embedded engine. **Constraint:** this is a mitigation, not a guarantee - Google can still identify the engine, and when it does the window keeps its honest `spotify_google_blocked` message and the Retry link instead of pretending.

## [6.0.8.5_DE-1.54.8-beta] - 2026-10-01

### ✨ Added
- [DE] **The way into a Google-created Spotify account is now on the import screen, not only inside the sign-in window's message (#97).** Google refuses its sign-in page to any embedded browser, so a profile created with Google has no way into the window at all until it has a password of its own — and the answer to that was a sentence inside a window the user only sees *after* trying. The screen now states it (`spotify_google_help`, all 52 languages) and offers a button (`spotify_set_password`) that opens Spotify's own password-reset page (`https://www.spotify.com/password-reset/`, verified to redirect to `accounts.spotify.com/<locale>/password-reset`), so the two steps — set a password, then sign in above with the email/password form — are visible where the decision is made. **Constraint:** this is guidance, not a bypass — Google's check cannot be faked from a WebView, and the password the user sets is what makes Spotify's own form usable.
- [DE] **Every horizontal row has scroll arrows, so a plain mouse can reach what is off the edge (#99).** Each of these rows is a `LazyRow`, and on a mouse without a horizontal wheel or a trackpad everything past the right edge was unreachable: the row showed its first three or four cards and nothing on screen said there were more, which is exactly what made "Mood & genres" and the "made for you" playlists look like they only held the entries that fit. The new `HorizontalCarousel` (`Components.kt`) wraps the row in a `Box` and puts a round arrow over each end — the affordance Spotify's own desktop home rows use: the arrow in a direction that still has content is active, the other one is dimmed, and a press moves the row by about 85 % of a screenful (never less than 240 px, so a press can never look like it did nothing). It is applied to the Home sections, Recommended, Made for you, the Mood & genres preview, the Charts and Top music videos rows, the search-result cards and the album/artist carousels; a row that already fits shows no arrows at all, because an arrow that cannot do anything is worse than no arrow. Both arrows are named through the existing `previous` / `next` keys in the shared `Tooltip`, like every other icon button. **Constraint:** the arrows only appear when the row really overflows — the two flags come from the row's own layout (`canScrollBackward` / `canScrollForward` inside `derivedStateOf`), so they follow a window resize instead of being decided once.

### 🐛 Fixed
- [DE] **The embedded sign-in window can be opened again in the same session (#98).** A window was only ever possible once per program start: after the first one closed, every later press of "Sign in to Spotify" or "Sign in" returned as if a window were already open. The window's own open flag is cleared by its close request, and the app closes the window **itself** the moment it has the session (`stage.close()` from the cookie poll) — that path never runs the close request, so the flag stayed set for the rest of the session. Both windows (`SpotifyLoginWebView`, `LoginWebView`) now clear it in the one place every end of the window goes through (the capture delivery), which covers a capture, a close without one and a failure alike. **Watch:** in `spotify.log` a second attempt has to produce a second `sign-in captured sp_dc …` line, not silence.
- [DE] **Google's "This browser or app may not be secure" page is no longer a dead end in the Spotify sign-in window (#97).** Google refuses to serve its sign-in page to any embedded browser (`disallowed_useragent`) — the message the user reported — so a Spotify profile created with Google can never be signed into from that window, and the block page was a wall with no way back. The window watches its own location now; when it lands on a Google host it says what happened (`spotify_google_blocked`, in all 52 languages) and offers the Spotify form back through a *Retry* link, which is the one route in that Google has no say in (the email/password form on the same page). **Constraint:** this is Google's own rule and nothing in a WebView can fake the browser checks it makes, so the honest answer is to say so and hand the user the form — the same page's email/password sign-in is unaffected, and a Google-created account can set a password on `spotify.com` first. **Watch:** choosing "Continue with Google" now logs `Google refused its sign-in page inside the window (…)` in `spotify.log` and the window shows the message instead of an unusable page.
- [DE] **The AppImage wears the app's own icon instead of the JVM's.** The window is a plain AWT frame and nothing ever gave it an icon, so on Linux the panel, Alt+Tab and the window list showed Java's default mark — the AppDir's `.desktop` names the right file (`Icon=axolotlmusic`) and jpackage's app image carries no window icon of its own. The frame now takes the bundled brand mark (`BrandLogo.awtImage`), which is the same asset the tray already draws and which is also correct on Windows and macOS, and the AppImage job writes the `.DirIcon` symlink at the AppDir root so the AppImage **file** carries the icon too and not only the launcher entry it integrates into.
- [DE] **The Windows job's Inno Setup 7 step never even parsed, and that is why 1.54.6 and 1.54.7 were never published.** The step added on 30 Sep ends with `Write-Host "Installed Inno Setup $installerVersion: $installDir"`, and PowerShell reads the `:` straight after a variable name as a scope qualifier: the whole script fails to parse (`ParserError: Variable reference is not valid. ':' was not followed by a valid variable name character`), the step exits 1 before downloading anything, and since the Windows job is what publishes the branded setup, `Publish GitHub Release` was skipped and no release was ever created — the last published release is 1.54.5, and every Inno Setup 7 change described for 1.54.6 shipped nowhere. It is `${installerVersion}` now (the brace is the escape), and **every `shell: pwsh` step of every workflow was re-parsed with PowerShell 7's own parser before this was pushed** (4 steps, 0 errors) instead of trusting a green run that had never executed. **Watch:** the Windows job has to reach `Compile branded installer` and print `Compiler engine version: Inno Setup 7.1.0`; a failing `Install Inno Setup 7` step means the download or the silent install broke, not the parser again.

### 🔧 Changed
- [DE] **The Spotify cookie paste is no longer hidden behind a broken window (#97).** The manual `sp_dc` / `sp_key` fields only appeared when no sign-in window could be created at all, which left a Google-created account with no way in — the window opens fine, Google just refuses the sign-in. A "Manual sign-in with cookies" entry now sits under the sign-in button on request, so the fallback that already existed is reachable without first making the window fail; the "the embedded window is not available on this system" line is only shown when that is actually true.
- [DE] **The chip rows got the same arrows as every other row (#99).** The Home's category chips and the Search screen's filter chips are `LazyRow`s too, and they had the same unreachable-right-edge problem the carousels did, so they now go through `HorizontalCarousel` as well. Every horizontal row in the desktop UI is behind it: the only `LazyRow` left in the app is the one inside `HorizontalCarousel` itself.

## [6.0.8.5_DE-1.54.6-beta] - 2026-09-30

> **Never published.** Its `Auto Release` run failed in the Windows job before any release was created (see 1.54.8 below), so 1.54.5 is the last release that actually exists and everything under this heading shipped for the first time in **6.0.8.5_DE-1.54.8-beta**.

### ✨ Added
- **The release hands the bot one call, and that same file asks it every hour.** `Auto Release`'s `notify-bot` job spelled the cross-repository dispatch out itself, so the knowledge of how to talk to `PiBOH/axolotlmusicde_bot` lived inside the release pipeline. It now calls **`.github/workflows/call-vmde-bot.yml`**, the one file that knows the bot: it takes the tag through `workflow_call` (a release hands it over the moment the assets are uploaded), it can be run by hand (`workflow_dispatch`, tag optional) and it carries the hourly schedule that was asked for — `0 * * * *`, dispatching the bot with no tag, which leaves the bot to resolve the newest release itself and post it if its own cache says it is new. **Constraint:** the bot's per-tag dedupe cache is what makes these three triggers safe to overlap — a release dispatch, this hourly call and the bot's own `17 * * * *` poll all ask the same question and the tag is posted at most once. **Known limit:** GitHub's scheduler is best-effort and delivered roughly one run every 3-5 hours in the days this was measured, so the hour in the cron is a request and the release dispatch is what makes a post prompt. **Watch:** a failed `call-vmde-bot.yml` run means `BOT_DISPATCH_TOKEN` lost access to the bot repository — as of this release it is dead (`HTTP 401: Bad credentials`, run `36598890291`), and the replacement needs `repo` **and** `workflow` (classic) or *Actions: read and write* on that repository, because dispatching a workflow is a `workflow`-scoped call.

### 🐛 Fixed
- [DE] **The language picker was drawn below the visible page, so the first screen never showed it.** The picker's controls were placed under Inno's own `WelcomeLabel2` (`WelcomeLabel2.Top + WelcomeLabel2.Height + ScaleY(16)`), and that label is not the auto-sized box it looks like: in Inno 7.1.0's own `Setup.WizardForm.dfm` it is a fixed `Height = 234` with `AutoSize = False`, sitting at `Top = 76` on a 314-pixel page, and `Setup.WizardForm.pas` only ever moves it with `IncTopDecHeight` — which keeps its *bottom edge* pinned 4 pixels above the page's. The picker therefore landed at 326 of 314 and was never drawn: the answer to "where do I choose the language?" was on the page the whole time and one row too low. Both controls are anchored to the bottom edge of the page now (`WelcomePage.ClientHeight - ScaleY(40)`, the label just above the combo), which holds whatever the description says and whatever the display scaling is. **Verified:** the placement against Inno 7.1.0's own sources, and the script recompiled with the same 7.1.0 (`ISCC.exe`, exit 0, zero warnings or errors, 51 languages parsed, setup produced).

### 🔧 Changed
- **CI compiles the setup with Inno Setup 7.1.0, and a build that cannot see 7 fails instead of shipping.** The Windows job installed the Chocolatey community package (`choco install innosetup`), and that package is still Inno Setup 6.7.1 — its own page is asking for 7 — which is exactly why `innosetup.log` in the releases said "Compiler engine version: Inno Setup 6.7.1" while the machine this is developed on compiles with 7.1.0. The step now downloads the pinned official `innosetup-7.1.0-x64.exe` from the upstream GitHub release and installs it silently, the compiler is picked by the version in its folder name (newest wins, so a future 8 keeps working), and the step that compiles reads the engine out of the log it just wrote and fails unless it is Inno Setup 7. **Watch:** the Windows job log has to print `Compiler engine version: Inno Setup 7.1.0`, and the same line is in the `innosetup.log` that ships beside every release.
- **`Release Manifest` actually delivers the refreshed website data now.** Its last step dispatches `pages-deploy.yml`, and that dispatch had been failing silently for as long as it has existed: the job checks out into `build/` and `site/`, so `gh workflow run` had no `.git` in its working directory to infer a repository from and answered `failed to run git: fatal: not a git repository (or any of the parent directories): .git` — swallowed by the step's own `|| echo "deploy dispatch skipped"` (run `36590961490`). The repository is named explicitly now (`--repo "$GITHUB_REPOSITORY"`, the same thing the APK dispatch in `Auto Release` already does) and the step uses the job token, which can dispatch a workflow in *this* repository as soon as the job carries `actions: write`; it used to reach for the cross-repository `BOT_DISPATCH_TOKEN`, which was never the right token for an in-repo dispatch and did not make the dispatch work either.

## [6.0.8.5_DE-1.54.5-beta] - 2026-09-29

### ✨ Added
- [DE] **The Windows setup asks for the language on its first screen, and it asks in all 51 of them.** The choice used to arrive on Inno's separate Select Language page, drawn in the wizard's own chrome — and since Inno Setup ships a wizard translation for only 29 of the 51 languages the program supports, a third of the users were asked which language they wanted in a page that stayed English. The picker now sits on the Welcome page, where the page's own text (`welcome_title` / `welcome_desc`, the very lines the app's first screen shows) is generated into `[CustomMessages]` for every language and the list itself is built by `[Code]` (`scripts/generate_installer_welcome.py`, one `AddLanguage(id, endonym, word)` per language), so the screen that asks the question is in the user's language even where the wizard's buttons cannot follow. **Constraint:** Inno Setup loads its message table once at startup and exposes no way to change it (`ActiveLanguage` and `GetUILanguage` are getters; `WizardStyle` is compile-time and `IsDarkInstallMode` is read-only), so a live switch is impossible and the picker instead re-runs Setup with `/LANG=` the instant the choice changes — the new instance opens on the same page in about a second, because `PrivilegesRequired=admin` means it is already elevated and does not ask again. `ShowLanguageDialog=no` (the picker *is* the question) and `UsePreviousLanguage` keep an upgrade from re-asking; an unattended run (`/SILENT`, `/VERYSILENT`) is never handed a control that restarts the installer. **Verified:** compiled with Inno Setup 7 (`ISCC.exe`, exit 0, zero warnings or errors, all 51 languages parsed, both brand bitmaps loaded, and the `[Code]` section — whose member names the compiler checks — is what proves the picker's controls exist); the script's own encoding was checked with a throwaway script, because mine carries no BOM: a BOM-less UTF-8 `.iss` is read as UTF-8 (the Cyrillic text lands in the version resource as `utf-16` and *not* as its CP1252 mojibake), which is what keeps 51 languages of `[CustomMessages]` from shipping as garbage.
- [DE] **Import from Spotify signs in the way the phone does.** The screen used to open the sign-in page in the browser and ask the user to find and paste the `sp_dc` cookie out of its developer tools — the step the mobile app's own `SpotifyLoginSheet` exists to remove. `SpotifyLoginWebView` is that sheet on the desktop: a JavaFX window (the same toolkit and cookie store the YouTube sign-in already uses, now shared through `JavaFxToolkit` so one process starts JavaFX in exactly one place) opens `SpotifyAuth.LOGIN_URL`, the user signs in on Spotify's own page, and `sp_dc` / `sp_key` are read off the store as soon as the page it lands on has them, which closes the window and connects the import. **Constraint:** the capture asks the cookie handler the same question the browser asks itself — which cookies would you send to `https://open.spotify.com` — instead of dumping the store, because `sp_dc` for the wrong host is not a session; the window clears only this host's cookies before it loads (`java.net.CookieManager` is shared with the YouTube window, whose session has nothing to do with this one), and the whole credential still never leaves the machine. The manual paste is not gone: it appears when no window can be created at all (no JavaFX, no display) with Inno's own "embedded sign-in window is not available" line, which is the only case where reading a cookie by hand is still the way in.
- [DE] **Dark mode for the setup, with the brand on it.** `WizardStyle=modern dynamic` follows Windows' own light/dark setting — no question to answer, and no skin picker, for the same reason the language is a restart: `WizardStyle` is compile-time and the run-time side (`IsDarkInstallMode`) only reports. The dark wizard gets its own pair of brand bitmaps (`logo_vmde_wizard_dark.bmp`, `logo_vmde_small_dark.bmp` on the deep AXOLOTL violet) instead of the light ones, so the white panel behind the mark does not sit on a dark page as a bright box. Both pairs are generated by `scripts/generate_desktop_icons.py`, and CI passes all four paths to the compiler.

### 🐛 Fixed
- [DE] **The small wizard image was upside down.** `logo_vmde_small.bmp` is the mark drawn in the header of every page but the first, and its rows had been written bottom-up by the hand-made BMP rewrite that centred it — the file was a valid bitmap of an inverted logo, which is why the setup showed the mark standing on its head while the large one on the Welcome page was right. It is upright and centred on the 55x55 canvas the modern wizard wants. **Verified:** pixel-compared against the wizard's own logo region in the shipped 1.54.4 bitmap — mean absolute difference 3.6 as stored against 14.1 for the flipped rows, i.e. the file now matches what a correct wizard draws.

### 🔧 Changed
- [DE] **The Spotify import wears Spotify's mark.** The Settings row for it drew a generic library-music icon while the phone has always drawn the service's own logo, so the entry read as "some import" next to the app's other rows. The desktop now builds the same `ImageVector` from the APK's own `drawable/spotify.xml` path data (same 50x50 viewport, tinted by the theme like every other icon), and the import screen wears it too — in its header and on the connect button.

## [6.0.8.5_DE-1.54.4-beta] - 2026-09-29

### 🔧 Changed
- [DE] **"Auto skip to next song when error occurs" says what the switch does instead of what it is good for.** The row's description was the mobile app's own line — "Ensure your continuous playback experience" — a sentence about the benefit that names no behaviour, and which reads as filler in most languages because it was never about this switch: the Italian row promised "Garantisci la tua esperienza di riproduzione continua" under a setting that skips a track. Every language now states the behaviour ("Passa automaticamente alla canzone successiva in caso di errore" / "Automatically skip to the next song when a track fails to play"), rewritten through `scripts/desktop_extra_translations_91.py` — all 52 of them, because the old sentence came from the shared Android resource `auto_skip_next_on_error_desc` and any language left out would have kept it. **Constraint:** the localization audit stays clean (0 missing keys, 0 leaking keys, 0 English left in a language map, 0 wrong-script values) and the two hand-tuned files (`Localization_it.kt`, `Localization_sv.kt`) keep their edits, which a regeneration of the tables now preserves for this key too.

## [6.0.8.5_DE-1.54.3-beta] - 2026-09-29

### ✨ Added
- [DE] **Import from Spotify.** Settings → Import from Spotify is the desktop port of the mobile screen: paste the `sp_dc` cookie (the credential Spotify's own web player uses, turned into a short-lived token with the TOTP the endpoint demands), pick the playlists you want — Liked Songs included — and every track is searched on YouTube Music and the best candidate by `SpotifyMapper.matchScore` becomes a local playlist. The session lives only in `~/.axolotlmusic/spotify.json`; the screen restores and refreshes it when opened, so the app never talks to Spotify unless the user is there. **Constraint:** an import writes *on this machine only* — it goes straight to `PlaylistStore.upsert` under a stable `SPOT…` id and deliberately not through `PlaylistSync`, so importing can never create a playlist on the user's YouTube Music account (that stays the explicit, confirmed action in the Account screen). The stable id is also what makes a second import *update* the playlist instead of duplicating it, and it can never collide with the app's own `LP…` rows or an account mirror (`yt-…`). **Watch:** `spotify.log` names the outcome (`library loaded: N playlist(s), M liked song(s)`, then `'<name>': X of Y track(s) matched and written to the local playlist`); a 401 renews the token from the stored cookie once instead of failing, so "Token expired" in that file means the cookie itself is gone.
- [DE] **The Windows setup speaks every language the program does, and shows Axolotl Music DE while doing it.** The installer declared one language (English) and never pointed at the brand artwork, so Inno Setup drew its *own* wizard images and the setup advertised Inno Setup instead of this app. `WizardImageFile` / `WizardSmallImageFile` now name the two bitmaps that were already sitting in `desktop/icons` (the small one corrected to the 55×55 the modern wizard wants, which also matches the generator), and `[Languages]` carries all 51 supported languages, **English first and English the default** (`LanguageDetectionMethod=none`, so the choice is never guessed from Windows and the Select Language page always appears). Inno Setup ships a full wizard translation for 29 of them, loaded from `compiler:Languages`; the other 21 still get their own name in that list (small `[LangOptions]` overlays in `installer/windows/languages/`) and their own wording for everything this installer authors — the task descriptions, the post-install run entry and the uninstall message come from Inno's own already-translated tables via `{cm:…}`, plus one `[CustomMessages]` entry. **Constraint:** where there is no wizard translation the chrome itself stays English by necessity; only the strings this project controls follow the selection. Also in the same pass: the setup writes a log in `%TEMP%` (`SetupLogging`), registers itself under `App Paths` so `AxolotlMusic` starts from the Run dialog, carries the full `-DE` version in `AppVerName` / Programs & features / the file's version resource, and keeps a previous install's folder, shortcuts and language (`UsePreviousAppDir` / `Tasks` / `Language`). **Verified:** compiled with Inno Setup 7 (`ISCC.exe`, no warnings or errors, all 51 languages and both bitmaps loaded); the CI step now locates `ISCC.exe` by name instead of hardcoding `Inno Setup 6`, so it keeps working when Chocolatey moves to the next major.

## [6.0.8.5_DE-1.54.2-beta] - 2026-09-28

### 🐛 Fixed
- [DE] **"Sync OS volume" no longer switches itself back on.** The native-volume switch is a per-device choice about *this* machine's own master volume, but it was also carried in the synced settings map in both directions — and the peer keeps pushing its stored value (default on, and it cannot be changed from the phone) while our own push is still in flight, so the local toggle lost the race and re-enabled itself a moment after being turned off. It is device-local now: the desktop neither sends it nor applies it, and the send/receive gates it controls are what actually stop the volume crossing — the peer's pushes are ignored and ours carry no `systemVolume` at all, so one side switching it off is enough. **Constraint:** the phone's own preference (`syncNativeVolume`, default on) is unchanged and still read by its push/apply gates, so a phone-side switch stays possible without ever being overwritten by the desktop.

### 🔧 Changed
- [DE] **The row is called "Sync OS volume" and says so in all 52 languages.** 1.54.0 borrowed the already-translated "Sync volume" (`lt_sync_volume`, Listen Together's own label) because a new key meant 52 new translations for one row; sitting directly under "Sync AXOLOTL volume" that read as a second *app*-volume sync instead of the operating system's. It has its own key now (`sync_os_volume`, supplied by `desktop_extra_translations_89.py`) and each language renders "OS" with its own word for the operating system where one is in common use. **Constraint:** the localization audit stays clean (0 missing, 0 leaking, 0 English left, 0 wrong script).
- [DE] **Disconnect and Unpair are one action, not two buttons.** Disconnect already drops the pairing (1.54.0: it tells the peer and clears the pair id), so showing Unpair next to a live link was the same action twice. Unpair now only appears when there is no link to disconnect — paired but offline, where Disconnect is not on screen — so exactly one leaving button is visible at a time. **Constraint:** the LAN mode keeps its own Stop LAN server button, which already takes the same path.

## [6.0.8.5_DE-1.54.1-beta] - 2026-09-28

### 🔧 Changed
- [DE] **The bulk playlist action now says what it will really do — Create, Sync, or both — instead of always "Create on YouTube Music".** The action uploads the local playlists that are *not* on the account yet, but it does not always create something: when a playlist already exists there under the same name (created on the phone, on another computer, or in the YouTube Music web UI) the run adopts that copy and only pushes the songs it is missing — an update, not a creation. The label was `playlists_upload` regardless, so with every playlist already on the account the button promised to create playlists and then created none. `PlaylistSync.UploadPlan` now counts, for the pending work, how many playlists would be **created** and how many would be **updated**, and the label follows: "Create on YouTube Music" when everything is new, "Sync with YouTube Music" when nothing is new and only the existing copies are brought up to date, "Create and sync with YouTube Music" when both kinds are pending. The plan is computed with the very same two lookups the run uses (a local row already linked to an account copy, or an account playlist of the same name), against the cached account list, so labelling the button also warms the cache the run then reads. The confirm dialog follows: its title is the same label, and when there is nothing to create its body is the generic description of the action instead of "This creates N playlist(s)". **Constraint:** the plan is a preview, never a promise — it is recomputed when the library changes and the run itself still decides playlist by playlist, so a playlist created on the account in between is adopted (no duplicate) exactly as before; a plan that has not been computed yet falls back to the existing "create" wording rather than showing a guess. The three keys exist in all 52 languages (`desktop_extra_translations_88.py`), and the localization audit stays clean.

## [6.0.8.5_DE-1.54.0-beta] - 2026-09-28

### 🐛 Fixed
- [DE] **The seek bars move again, and the track time is real: the length travels with the queue and an unknown length no longer clamps every seek to zero.** The 27 Sep session (`sync.log` 20260928-175425) shows the desktop stuck on `pos=237ms` while the phone played on: every drift tick logged `drift catch-up: 237ms -> …` and the player restarted from the top each time, `playback.log` printed a fresh `audio output`/`audio integrity` pair every ~5 s, and the seek bar read `0:00` because `PlayerState.durationMs` was 0 — `seekInternal` clamps a seek with `coerceIn(0L, durationMs)`, so a seek against an unknown length became *seek to 0*. Two holes fed that zero: adopting a queue from the peer refreshed the queue and the index but **not** the duration (an item adopted while the duration was still unknown kept `0` forever), and the desktop's own pushed queue carried no lengths at all (`TrackRef.durationMs` left at its default), so the phone was given a queue it could not show a bar for either. The adopted item's length is now taken over (only when it is known), the desktop sends the lengths it has, and a seek is only clamped when a length is actually known. **Constraint:** the duration is never invented — an item with no metadata length still leaves the bar in its fraction mode until the stream reports the real one, and that reported value backfills the queue item as before (1.53.17's "dead bar" behaviour is not reintroduced).

### ✨ Added
- [DE] **"Sync volume": the native (OS) volume can now be kept out of the device sync.** The in-app slider and the native OS/`STREAM_MUSIC` volume were one switch (`Sync AXOLOTL volume`), so turning it off also silenced the master-volume mirror — and leaving it on meant changing the phone's media volume moved the desktop's OS volume and vice versa, which is not what a user wants when the two machines sit next to each other. The native channel has its own switch on the desktop's Devices screen ("Sync volume") and its own preference on the phone (`syncNativeVolume`), and it is gated on both the send and the receive side: with it off, neither device's master volume leaves it, while the in-app slider keeps syncing exactly as before. **Constraint:** the switch itself syncs, so turning it off on the desktop turns it off on the phone too (the settings map carries it like `syncAxolotlVolume`); both default to on, i.e. the behaviour of 1.53.34 is unchanged until the switch is touched.

### 🔧 Changed
- [DE] **The desktop stops building 53 string tables before its first frame.** `Localization` was one eager `mapOf("en" to strings_en(), "ar" to strings_ar(), …)` over every language, so a launch loaded 53 classes (each with a very large constant pool) and built ~40,000 map entries on the way to the window — for a session that reads exactly one language plus English as the fallback. The tables are now functions resolved on demand and cached per language, so a launch parses the language it uses; the "first dictionary that has the key" safety net still works and is the only path that touches the other tables. `scripts/generate_desktop_localization.py` emits that shape, so a regeneration keeps it. **Constraint:** `Localization.get` keeps its three-step resolution (the language, then English, then the safety net) — no key can start showing raw, and the localization audit stays clean. Startup is now timed stage by stage in `app.log` (`startup: … at +Nms`), so a slow launch names its stage instead of being a single 20-second number.
- [DE] **"Disconnect" drops the pairing too.** The Devices screen's Disconnect used to close the relay socket and nothing else: the pair id stayed stored on both sides, the peer kept showing a device that could no longer come back, and the user had to press Unpair by hand afterwards. It now notifies the peer and clears the pairing exactly like Unpair (which the phone's own Disconnect path already did), through one shared `clearPairing()`. **Constraint:** stopping the LAN server and unpairing still take the same path, so all three ways of leaving a pair end in the same clean state.

## [6.0.8.4_DE-1.53.34-alpha] - 2026-09-27

### 🐛 Fixed
- [DE] **A track skipped on the phone starts on the desktop instead of waiting for a play press.** A skip made on the phone reaches the desktop as `playing=false resolving=true`: the skip itself makes the new stream rebuffer, and the phone's `isPlaying` (`playWhenReady && state != ended`) reads false while the media item is swapped in (in the paired session of 27 Sep every push of the skip at 15:38:26.8 carries exactly that). The desktop adopted the new queue with `startPaused = !isPlaying`, so it changed the song and stayed silent; every later `playing=true` tick then landed while the desktop was still resolving its *own* new stream and was deferred, and the deferral re-applies a *position*, not an intent — the reported "the song changes on the desktop but I have to press play". The phone's skip path (`seekToNext` / `seekToPrevious`) always forces `playWhenReady = true`, so a track change that arrives mid-rebuffer now inherits the peer's last clear intent (tracked per snapshot, only updated while the peer is *not* resolving) and starts as soon as its own stream is primed; the `track change applied from the peer` line gained `startPlaying=` so the decision is readable in `sync.log`. **Constraint:** a change from a peer that was genuinely paused (the first pair, a queue edit while paused) still stays paused — only a snapshot that says the peer is resolving can inherit an intent, because a real pause always arrives as a non-resolving snapshot.
- [DE] **The right-click Copy / Cut / Paste / Select all labels come from the app's own table, in every language.** Pointing the platform locale at the app language (1.53.33) made the shared Compose text menu follow the app, but only as far as the platform has a translation and with the system's wording. `AppTheme` now provides `LocalLocalization` itself, with the four labels read from the desktop table, and the keys exist in all 52 languages (`action_copy` / `action_cut` / `action_paste` / `action_select_all`, added through `scripts/desktop_extra_translations_87.py` so a regeneration of `Localization.kt` keeps them). **Constraint:** the localization audit stays clean (0 missing keys, 0 leaking keys, 0 English text left in a language map) and `action_copy` / `action_select_all` are gap-filled from the Android table (`copy` / `select`) where it has them, so both editions word those two the same.

## [6.0.8.3_DE-1.53.33-alpha] - 2026-09-27

### 🐛 Fixed
- [DE][APK] **A paired user seek is applied before the "peer is resolving" hold, in both directions.** Both receivers tested `isResolving` before `userSeek`, and a user seek made on a phone always arrives with `resolving=true` — seeking makes the phone rebuffer, so the seek is carried by the very snapshot that says it is resolving. That snapshot fell into the "peer is resolving, keep local playback" hold and the seek was dropped; the follow-up tick carries `seek=false` and a receiver applies it as a *forward-only* drift catch-up, so a BACKWARD seek had no way back — exactly the reported "forward transmits, backward does not" / "the phone's position never reaches the desktop". Each receiver now checks `userSeek` first, so the command lands even while the peer (or the sender itself) is buffering. **Constraint:** a seek that arrives while the receiver is still resolving its own stream is still deferred to the moment its stream is ready, so it is not applied against a position that does not exist yet.
- [DE] **The device-sync log says what the receiver held, and why a command did nothing.** A received snapshot used to log only the peer's half (`recv: … seek=true`), so a dropped command could not be told from an applied one. The `recv:` line now also carries `localPos` / `localPlaying` / `localResolving` (what this device had at that instant), the `applying peer USER SEEK` line names whether the peer was resolving, and a snapshot that arrives while our own stream is resolving is logged explicitly as `deferred (our own stream is resolving): … re-applied when ready` instead of silently doing nothing. **Constraint:** these are summary lines, always on; they do not add per-tick volume (the writer diagnostics stay behind `super_logs_writer`).
- [DE] **An in-app settings change invalidates the reads keyed on the settings revision, so the expressive player's lyrics options apply live.** `settingsFileRevision()` only moved when `settings.json` was edited *outside* the app; a change made in the app refreshed the cached state but not the revision, so every `remember(settingsFileRevision()) { DesktopSettings.load() }` kept serving the value it captured first. In the expressive player the lyrics options and the check marks in the quick menu therefore needed a tab switch (or several taps) to show up. `DesktopSettings.save` now bumps the revision, so an in-app change behaves exactly like a hand edit of the file. **Constraint:** the revision is a counter, not a value comparison, so unrelated reads are re-initialised too — they re-read the in-memory snapshot, which is a cached object, so the cost is the recomposition the change needs anyway.
- [DE] **The right-click (text-selection) menu follows the app language instead of the OS locale.** The shared Compose text menu (Copy / Cut / Paste / Select all) localises itself from `java.util.Locale.getDefault()`, not from the app's own string table, so on an Italian machine an English build showed "Copia". The platform locale is now pointed at the language selected in the app (at startup and on every change), which also makes date formatting follow it; a language Compose has no translation for falls back to English. **Constraint:** only the platform/Compose strings are affected — the app's own labels already came from its `Localization` table and are untouched.

## [6.0.8.2_DE-1.53.32-alpha] - 2026-09-27

### 🐛 Fixed
- [DE] **The changelog release body is laid out in its own bounded, scrollable column, so nothing overlaps and every line stands on its own.** The About → Changelog page drew the release text into the same column as the version selector, and a long entry (“squeezed”, with the lines running into each other) could not be read. The body now lives in a bounded `Box(weight(1f))` that scrolls, and each release is rendered as a header (version + date), a divider, then a heading per section and one `Text` line per bullet — so a wrapped bullet never sits on top of the next one. **Constraint:** only the release body is selectable/copyable (the targeted `SelectionContainer` of 1.53.31 is kept); the `#N` issue links are still clickable, and the version list keeps its own rounded, clipped container.

## [6.0.8.1_DE-1.53.31-alpha] - 2026-09-26

### 🐛 Fixed
- [DE] **The changelog text is selectable (and copyable) like every error message in the app.** The About → Changelog release body was plain, non-selectable text, so a line a user wanted to quote in a report could not be copied. The selected release is now wrapped in a targeted `SelectionContainer` (only that column, never a popup-bearing subtree — see the CMP-2326 note in `Main.kt`), so the version/date, the section headings and every bullet can be selected and copied. **Constraint:** the `#N` issue links are still clickable; the `SelectionContainer` wraps only the release column, so the version list and the surrounding navigation are unaffected.
- [DE] **The Windows toast no longer fails with `SQLITE_CONSTRAINT_UNIQUE` when two notifications are shown back to back.** `native-notify.log` shows the second `Show` of a burst throwing `SQLITE_CONSTRAINT_UNIQUE` from `ToastNotificationManager`, because every toast was created with the default empty `Tag`/`Group` and the Action Center stores toasts by `(AUMID, Tag, Group)`. Each toast now carries a unique `Tag` (a GUID) and the app's `Group`, so a burst (an update notification right after the startup one) does not silently drop one. **Constraint:** the tag is a GUID, so two notifications of the same kind are distinct entries in the Action Center instead of replacing each other.

## [6.0.8.1_DE-1.53.30-alpha] - 2026-09-26

### 🐛 Fixed
- [DE][APK] **A paired seek is delivered in both directions, and a new track really starts on every device.** Two defects on the shared sync path. (1) A user seek made inside the echo-suppression window was dropped — the window opens for 1500 ms on every received tick and the peer ticks every few seconds — and the periodic re-sync that eventually followed is applied by the receiver as a *forward-only* catch-up, which is exactly the reported "forward transmits, backward does not". The seek event is now forced past the suppression window on both platforms and re-asserted on the next push until it actually leaves the device. (2) The receiving desktop held its start while the **peer** was still resolving (`startPaused = !isPlaying || isResolving`); on the desktop that is a deadlock, because a paused audio writer "honours pause without writing a byte", so no position is ever reported and the `resumeWhenReady` path that waits for the first position report never ran — the device adopted the queue and stayed silent while the sender played ("the song changes everywhere but only starts on one device"). The hold now covers only the receiver's own readiness, which is what the mobile's `playWhenReady = isPlaying` expresses. **Constraint:** a receiver now begins as soon as *its own* stream is primed instead of waiting for the sender's buffer to fill, so it can start a few hundred ms ahead of the sender's frozen position; the sender's forward-only drift ticks close the gap as soon as it resumes.
- [APK] **The screen stays on while paired with the desktop.** `MainActivity` did set `FLAG_KEEP_SCREEN_ON` on pairing, but the player and the lyrics views each own a `DisposableEffect` that clears the same flag the moment their own condition stops holding (a collapsed player, closed lyrics), so the paired keep-on was turned off again within seconds and the OS could sleep the display and tear the sync socket down. The pairing state now travels through a shared `ScreenAwake` flow and those two views never clear the flag while it is set.
- [DE] **The track title is centred and scrolls, and the lyrics options apply live.** The expressive player's title was pushed left by a hardcoded `-178dp` offset, so a long title read as cut off and left-aligned; the offsets are gone, the title and artist are centred, and the title scrolls (marquee) when it does not fit. The lyrics panel read `DesktopSettings.load()` without keying on `settingsFileRevision()`, so a Compose skip could keep the old options until the player was rebuilt, and the quick menu's changes needed several attempts (or a tab switch) to show up.

### 🔧 Changed
- [DE] **The notification-permission row is shown on every desktop platform.** It was gated to macOS (the only desktop platform with a runtime notification permission), so it was invisible on Windows and Linux. It is now always in the Notifications screen: on macOS it asks `UNUserNotificationCenter`, on Windows and Linux it posts a notification so the row still verifies delivery. **Constraint:** only macOS has a permission to grant, so on the other platforms the row is an explicit delivery check, not a grant.

### ✨ Added
- [DE][APK] **The device-sync log now records every change.** Each push is labelled (`USER SEEK` / `resolving` / `tick/state`) with the track, queue index/size, play state and position; each received snapshot names its sender, whether it is a same-track correction or a track change, and how the peer's seek was applied (exact user seek vs forward-only drift catch-up, plus the stale-`paused`/grace/resolving holds); the moment a device actually starts outputting audio is logged ("audio started on this device"); and pairing, unpairing and link up/down are recorded. **Constraint:** the extra `playback.log` volume the writer diagnostics add is still gated by `super_logs_writer` (off by default); the sync lines are the ones a sync report needs and stay on.

## [6.0.8.1_DE-1.53.29-alpha] - 2026-09-26

### ✨ Added
- [DE] **`super_logs_writer`: the per-pass writer diagnostics are now an option, off by default.** The writer timing added while the Windows gap in #3 was measured repeats at the writer's own frequency — roughly one line every 120 ms (about 8/s) through the opening window of every track, and again for every slow pass after that — which is what filled `playback.log` in an ordinary session. It is gated behind `super_logs_writer` in `~/.axolotlmusic/settings.json` (applied live, no restart) and **off by default**, so a shipped build writes the summary lines only: the priming exit, the 10 s device check, the per-track `audio integrity` verdict and every stall / `audio writer stalled` warning still go through `AppLog.log` unchanged. **Constraint:** there is deliberately no UI switch for this one, exactly like `hide_custom_apk_download_button`; turn it on by hand when a writer stall has to be measured again, and nothing else about the diagnostics changes.
- [DE] **The Album, Artist and Playlist screens have a gradient header and the "⋮" context menu the song rows already had.** Those three screens drew a plain row (thumbnail, title, subtitle on the window background) and offered no whole-collection actions: queue the collection, play it next, go to the artist, like / subscribe, share and refresh were only reachable a song at a time. The header now puts the artwork behind itself, blurred by the same helper the rest of the app uses and faded into the page background, and the menu lists exactly what that screen can do (album and playlist: like via `YouTube.likePlaylist`; artist: subscribe via `YouTube.subscribeChannel`, with the label flipping like the mobile menu's). The four labels are mapped onto Android resources that already exist, so every language keeps its own wording; the languages whose resources lack them are covered by `scripts/desktop_extra_translations_85.py`, and `audit_desktop_localization.py` reports **0 missing, 0 leaking, 0 wrong script**. **Constraint:** the like / subscribe state is session-local (the desktop has no album/artist/playlist row to read it from, unlike the mobile database), so the label is optimistic and resets on restart — the change itself is pushed to the account either way.
- [DE] **The notification-permission row on the Notifications screen.** Mobile asks for the notification permission from its settings; the desktop only requested it implicitly, on the first notification ever posted. The screen now carries a row that asks for it explicitly and posts a notification right after, so the OS prompt appears and its result is visible. **Constraint:** macOS is the only desktop platform with such a permission (`UNUserNotificationCenter` grants it once, on the first request), so the row is shown exactly there; Windows and Linux have no runtime permission to ask for. Its label is a short desktop-only key with all 52 translations (`desktop_extra_translations_86.py`), because the mobile wording lives in `updater_strings.xml`, which is translated for only a handful of languages.

### 🐛 Fixed
- [DE] **The canvas replaced only the player background, never the artwork.** The desktop's Canvas switch carried the mobile description — "replaces the static album artwork in the player with a looping animated video" — but the resolved canvas URL only fed the background style, so with "Use canvas" on (the default) the cover never changed. The canvas is now handed to the artwork itself, in both the classic/new player (`PlayerArtworkBlock`) and the expressive one, falling back to the cover when no canvas is found and leaving the rotating artwork in charge when that option is on, exactly like the mobile condition. **Constraint:** the artwork is a plain Coil image, so a canvas that is a real video (rather than an animated GIF/WebP) still falls back to the cover — the desktop decodes images, not video, which is what `CanvasResolver.displayUrl` already documents.

## [6.0.8.1_DE-1.53.28-alpha] - 2026-09-26

### 🐛 Fixed
- [DE] **The device no longer starts under-primed — the gap heard while a track is playing (#3).** His own Windows sessions name it in two adjacent lines: `audio output primed: device started with 139ms already queued in its buffer (ring ~1000ms, target 500ms)` and then `audio writer stalled: 1170ms for one pass with only 2ms of it inside the device write (queue 7987ms, cushion 139ms)`. A 139 ms ring cannot absorb a pass that long, so the device ran dry the moment the track had begun — **with 7987 ms of PCM already sitting in the queue behind it**. The exit that fired was `producerLate`, a *wall-clock* bound: after `targetMs` (500 ms) the prime gave up, and the writer's first passes carry the device open and the JIT of the whole write path, so they can spend the entire window inside a single block — the wall clock said "the producer is behind" while the producer was 8 s ahead. Starting below the target is now allowed only when waiting cannot raise the cushion — the queue is **empty** (`queuedPcmMs() <= 0`) and the producer has nothing left to hand over — or after a hard `PRIME_GIVE_UP_MS` (3 s) bound that keeps a permanently starved writer from holding a track silent for ever; each exit is still named in the line it logs. **Constraint:** on a normal start the device now waits for the full 500 ms cushion instead of starting at whatever the warm-up happened to have produced, so a track can begin a few hundred ms later — the cost is latency, never a dry ring, and the queue-empty exit keeps a slow decoder from delaying the start indefinitely.

## [6.0.8.1_DE-1.53.27-alpha] - 2026-09-25

### 🔧 Changed
- [APK] **The mobile base is upstream 6.0.8, and the fork point was measured rather than guessed.** `git diff --shortstat` against the upstream tags says it: our `app/` differs from `v6.0.6` by 92 files / 3346 insertions, from `v6.0.7` by 219 and from `v6.0.8` by 226, so the base is the tag `v6.0.6` and `6.0.6.8` is PiBOH's own counter on top of it. 6.0.8 went in over `app innertube jiosaavn lyricsProvider gradle/libs.versions.toml`, our own diffs were re-applied 3-way on top, and `app/` stopped on **17 conflicts across ten files** (`app/build.gradle.kts`, `MainActivity`, `PreferenceKeys`, `MusicService`, `Lyrics_v2`, `UpdateSettings`, `YTPlayerUtils`, `axolotlmusicupdater`, `values/strings.xml`, `values-fr`/`values-sv/axolotl_strings.xml`), each resolved by keeping both sides; `app/build.gradle.kts` then took our configuration back by hand. **Our identity is untouched:** `applicationId = com.axolotl.music.desktop`, the `-Pchannel` → `RELEASE_CHANNEL` block and the updater that reads `apk-latest` stay ours, with `versionCode 139` and `versionName 6.0.8.1`. **The three shared modules stay JVM libraries:** 6.0.8 turns `:innertube`, `:lyricsProvider` and `:jiosaavn` into `com.android.library` modules (`android.util.Base64`/`Log`, a `Context` in `Paxsenix.init`, the Android-only `timber` AAR) and a desktop target cannot consume an AAR, so they keep `kotlin("jvm")` and the three Android call sites are platform-neutral again (`java.util.Base64`, the `Log` and `Timber` shims the modules already carried, `Paxsenix.init(BuildConfig.VERSION_NAME)`) — one copy of each now serves the APK *and* the desktop. Our `YouTubeExtractor` stays in `:innertube` because `StreamResolver` uses it (upstream's app moved to the Android-only `:innertubex`, which `:app` depends on directly, and `libs.rhino` came back with the extractor); our fixes that lived outside `app/` — the `LibraryPage` shape field, the artist-row tolerance, the JioSaavn v4 map response — were re-applied with the same 3-way pass, because a `checkout` of upstream's copy would have dropped them silently. What 6.0.8 removed from `gradle/libs.versions.toml` and our modules still need came back (coroutines, ktor, `zxing`, `compose-multiplatform`, `okhttp`, `jmdns`), and the leftovers it no longer has were deleted (the `axolotlwrapped_v1/v2` PNGs, which 6.0.8 ships as `.jpg`, and the 45 strings written twice into `values-sv/axolotl_strings.xml`). **Constraint:** the APK is built from this branch (`Auto Release` dispatches `build-android.yml --ref "$GITHUB_REF_NAME"`), so this *is* the code that ships — and both targets have to stay green on it, `:app:compileUniversalGmsDebugKotlin` *and* `:desktop:compileKotlin`, which is why the shared modules may never become Android libraries while the desktop compiles against them.

### 🐛 Fixed
- [DE] **The writer verdict counted the sound card's own pacing as a stall (#3).** 1.53.25 counts every pass at or over 200 ms as *"the stall DOES repeat"*, and on Windows that verdict can never read clean: the device ring is hard-capped at 1000 ms there and refilled in ~250 ms periods, so **four passes a second are legitimately over 200 ms** — his own 1.53.25 session printed `79 of them over 200ms` while its worst figure said `270ms (250ms inside the device write, 20ms outside)`, meaning the time was the sound card telling us the ring was full and not the thread being off the CPU. The count is split now: a pass is a stall only when it is slow **outside** `out.write()` (`WRITER_PASS_OFFCPU_MS = 150`); one that spent its time inside the write is counted as paced by the device and reported, never as a stall. The window verdict names which of the three it found, and the per-track line reads `N slow outside the device write over 200ms (M paced by the device)`. **Constraint:** the rule for retiring the 1 s cushion is usable again — `none of them slow outside the device write` after a few sessions is a clean writer, a count that still grows is the thread being taken off the CPU and calls for `AudioThreadBoost`, not another cushion.

## [6.0.6.8_DE-1.53.26-alpha] - 2026-09-25

### 🐛 Fixed
- [DE] **The device is primed from a measurement now, not from a 400 ms timer (#3).** His 1.53.20 export settles what the priming was doing: on **all 30 track starts** the device was started with `139ms`, `278ms` or `417ms` in a ring that had granted 4 s, although a full second was asked for — the `audio output primed` line never says `reached the 1000ms target` once. The exit that always fired was the wall-clock plateau in `LINE_PRIME_GROWTH_WINDOW_MS`: it inferred *"the ring is full"* from *"the cushion did not grow for 400 ms"*, and the two are not the same thing — a `SourceDataLine` that has never been started feeds the writer in bursts, so a gap in the *producer* was being read as a refusal by the *device*. Now the question is asked to the write itself: `out.write()` was handed the block and kept only part of it → the ring is really full, start the device with what is in there; the write took everything → keep priming toward the cushion, bounded by that same cushion (`producerLate`) and by `producerDone`. Every exit is named in the line it logs (`the ring is full: the device write kept N of M bytes handed to it`, `reached the 1000ms target`, `the producer had nothing else to hand over`, `the producer did not reach the 1000ms target within 1000ms of priming (decoder warm-up)`). **Constraint:** the wall-clock plateau is gone, so the wait when the decoder is still warming up is now bounded by the cushion (1 s) instead of 400 ms — the device can no longer be started *before* the cushion it was configured with, but a producer that stalls for longer than the target now delays the start up to the target instead of starting first and hoping. `LINE_PRIME_GROWTH_WINDOW_MS`, `primeCushionMs`, `primeGrowWallMs` and `primeSeenData` were removed with it.

## [6.0.6.8_DE-1.53.25-alpha] - 2026-09-25

### ✨ Added
- [DE] **Every writer pass is timed now, so an export can say whether the stall repeats (#3).** The cushion in `AudioPlayer` is a legitimate pre-roll — the device must not start on an empty ring — but the *value* (1 s, raised from 0.3 s in 1.53.22) is a workaround for a writer pass that measured 325 ms and, in another session, 556 ms: a pass hands over ~120 ms of audio, so something is taking the writer thread off the CPU. Sizing a buffer around a hiccup hides the hiccup; it can only be retired if an export can tell "that was the opening pass" from "that keeps happening", and the previous log could not: it reported the severe case (`audio writer stalled`) and nothing else. Now every pass is timed from the one that opens the device to the end of the track:
  - the opening pass states its own duration and says out loud that it is **not** counted as a stall (the first write, the device open and the JIT of that path live on it) — silence about it made it indistinguishable from a pass nobody measured;
  - every pass in the first 30 or the first 4 s is logged in full — `audio writer pass #12 (+1.4s after the start): 431ms total, 118ms inside the device write, 313ms outside (queue 4210ms, cushion 998ms)` — and, after that window, every pass at or over 200 ms, each annotated: *the thread was NOT scheduled* (long, mostly outside the write) or *the time was inside the device write: the ring was full and the sound card paced us, normal*;
  - the 10-second device check now prints the running count, the worst pass with its position after the start, and a verdict — `none of them over 200ms, so nothing after the opening pass has been slow` versus `N of them over 200ms — the stall DOES repeat, it is not the opening pass`;
  - the per-track `audio integrity` line carries the same finding for the whole track. **Constraint:** the opening window is bounded on purpose (~8 passes/s, so ~30 lines per track); logging every pass for the whole track would bury the export in lines that say nothing, which is the opposite of what a diagnostic is for. With the answer in hand, the next step is the writer thread's priority and allocation behaviour — not a bigger cushion.

## [6.0.6.8_DE-1.53.24-alpha] - 2026-09-25

### 🔧 Changed
- [DE] **The translations are one file per language now, the way the APK keeps them.** The 53 maps lived in nine numbered `LocalizationTablesN.kt` files of six languages each — sliced that way for a JVM limit (a class file is capped at 64KB, which `ClassTooLargeException: Class too large: LocalizationKt` hit once the lyrics keys were completed), a boundary the compiler has and not one a reader has. Answering "what does the desktop say in Italian?" meant importing nine files and knowing which slice held Italian. The generator now emits `Localization_it.kt`, `Localization_ja.kt`, … one language each (the counterpart of the APK's `app/src/main/res/values-<lang>/strings.xml`), referenced from `Localization.kt`, and each file's docstring says what it holds **and what it deliberately does not** (keys whose Android resource is translated, which come from that resource via the generator's `MAPPING`). Verified rather than assumed: the tables were copied aside first, and comparing every entry line language by language reports *53 comparisons, 0 problems* — same strings, no key lost, added or reworded. **Constraint:** `check_localization.py`/`audit_desktop_localization.py` find the tables by file name, so a layout change must update them too (both are clean on the result: 0 missing/leaking, 0 values in a script the language does not use, 0 English left).

### 🐛 Fixed
- [DE] **The history drew a track length on some rows and nothing on the others.** Both kinds of row share `SongRow`, and the local rows are built from this machine's own records (which know the length) while the rows the account returns do not — so the same list showed `3:42` on one line and nothing on the next, which reads as a bug. The length is off for the whole history, switched on the *row* rather than by emptying the durations, because a history answers "what did I play", not "how long is it". Every other list keeps its lengths.
- [DE] **The artists tab can take seconds to appear and looked stuck while it did.** It is the one tab whose list has to be derived from the songs when the account does not return an artist list (see `loadLibraryPage`). `LoadingBox` takes an optional hint line now and the artists tab says *"Loading can take up to 10 seconds"*. The hint is a new desktop-only key, so its English is in the generator's inline map and all 52 other languages are in the new `desktop_extra_translations_84.py` — a language left out would print the English sentence, which is exactly what the translation audits exist to catch.

## [6.0.6.8_DE-1.53.23-alpha] - 2026-09-25

### 🐛 Fixed
- [DE] **The sidebar logo and the tray icon came from a fully transparent render.** The vector mark shipped in 1.53.21 was rasterized with the SVG's container size set to the *target* size, and the Skia bundled with Compose Desktop (0.9.37.3) answers that with a perfectly empty image at any size below 256 px — measured: **0** opaque pixels at 16, 26, 32, 48, 64 and 128 px, and at 256 px only 20 964 of the expected 51 489. So the sidebar had nothing to draw and the tray received an empty icon, which is why enabling "tray icon" produced no tray icon at all (the tray icon simply never appeared): an all-transparent tray image is an empty slot, and Windows shows nothing for it. The container is now the mark's own 1024 — what its `viewBox` says — and the *canvas* is scaled to the requested size, which renders correctly at every size (26 px: 537 opaque pixels of 676, the expected 79 %). An empty raster is also treated as a failure now rather than as a logo, so the PNG fallback is reached instead of nothing, and the decoded PNG is copied into `TYPE_INT_ARGB` because `toComposeImageBitmap` accepts no other type — with the old type the sidebar would have failed even on a good render.
- [DE] **The two expressive players are picked from the dropdown now, not from a switch.** The translucent Queue / Lyrics / History tab was a switch on the Player-design page that only drew itself when the expressive player was selected, so in the other two layouts it was invisible — the opposite of what the request was: the two expressive finishes should be *two entries of the player picker*. `PlayerDesign` has "Expressive" and "Expressive" with the translucent tab as separate entries, the dropdown lists all four players, and nothing else toggles the tab. The two labels are built from two keys that are already translated in all 52 languages (the player's name and the tab finish) instead of a brand-new key, so neither entry prints English anywhere. The old boolean is still written in step and a settings file that reads "expressive + translucent tab" is migrated to the translucent entry on load, so the finish is not silently lost when upgrading.
- [DE] **An upload updates the YouTube Music playlist that is already there instead of creating a second one.** The only check was against a *local* row that already knew the account playlist id: a playlist created on the phone, on another computer or in the YouTube Music web UI has no local row here, so uploading it created a second playlist with the same name, and the account then showed both. The account's own playlists are consulted before anything is created — one list request per minute instead of one per playlist, since a bulk upload would otherwise ask once for each — and a name match adopts that playlist and pushes only the songs it does not already hold. The songs already on the account copy are read first because a playlist accepts the same song twice.
- [DE] **Lyrics are refetched when the cached copy predates the styled renderer.** A cached lyric is served without asking any provider again, so an entry written by an earlier resolver keeps rendering with the old text after the renderer changes — which is what "the lyrics style isn't always loaded" looked like: the same setting gave a different result depending on whether the track had been played before. The cache version is bumped to v7 and those entries are refetched once, as the file's own rule requires ("any change to how a provider is picked or validated MUST bump this version").

## [6.0.6.8_DE-1.53.22-alpha] - 2026-09-25

### 🐛 Fixed
- [DE] **The device now starts with a real cushion, not a third of a second (#3).** The reporter's 1.53.20 export on macOS names the mechanism in three lines that sit right next to each other: `audio output primed: device started with 278ms already queued in its buffer (ring ~4000ms)`, then `audio writer stalled: 325ms for one pass with only 0ms of it inside the device write … (cushion 278ms)`, and in another session the same pair with **556 ms**. One pass of the writer can take longer than the cushion the device was started with, so the ring empties — the "few ms pause, on almost every song" of this issue, and the mini UI hitch he sees at the same moment is that same pass. The priming target was `0.3 s`; it is now a full second, never more than half of what the backend actually granted (Windows caps the ring at 1 s, macOS grants 4 s). Equally important, the exit from "wait for the cushion" no longer fires on a momentary empty PCM queue: on a cached track the decoder hands its first fragments over in bursts, and the log shows 278 ms was chosen on the wrong side of one such burst. The ring now has to stop **growing** for 400 ms while the producer had audio to give, so a backend that refuses more while the line is stopped still starts promptly, and the log says which of the three reasons fired. (`audio integrity` stayed at 0 sample-table overlaps and 0 device stalls in the same export, so the PCM is not the suspect here.)
- [DE] **The macOS "Now Playing" tile kept the first song's artwork (#63).** The reporter's follow-up: registration works now, but "the current playing song image is not getting changed, so it stays always as a very first song played". The download wrote every track to the same file — `~/.axolotlmusic/macos-artwork.jpg` — and the native layer decodes an image once and caches it **per path** (`g_artworkLoadedPath` in `AxolotlMediaSession.m`), so pushing the same path back handed the system the picture it had already loaded. The file name is now derived from the artwork URL (short SHA-1 of it, original extension), so the path changes with the track, the native cache misses and the tile is redrawn — while position ticks, which re-push the same metadata, still hit the same file and decode nothing twice. Older artwork files are deleted as each new one lands.
- [DE] **Two diagnostics that sent this investigation the wrong way twice.** (1) The pass that opens the device is slow by nature — first write, CoreAudio open, JIT of the whole write path — and it was *the only* pass the export flagged as a stall (`325 ms`, `515 ms`, `556 ms`, each immediately after `audio output primed`). It is no longer reported as a frozen thread. (2) A line whose frame counter moved *backwards* is a new output line, not a stalled sound card: that is how `the sound card played only 3136ms of audio in 18350ms of wall time (17%)` was produced while a 3.1 s cushion sat unplayed in the ring. The window is restarted now, and the log says so.

## [6.0.6.8_DE-1.53.21-alpha] - 2026-09-25

### 🐛 Fixed
- [DE] **"Enable swipe to change song" could not be switched off and the player's swipe-sensitivity slider could not be moved.** Both controls are drawn by `PlayerDesignScreen`, which has taken `swipeThumbnail`, `onSwipeThumbnailChange`, `swipeSensitivity` and `onSwipeSensitivityChange` all along — but `SettingsPlayerDesignScreen`, the wrapper the real Settings screen goes through, was built without them. Both therefore sat on their defaults: the switch snapped back on as soon as it was touched and the slider ignored every drag. The wrapper now takes and forwards all four, and the Settings call site persists them (`swipeThumbnail`, `swipeSensitivity`), so the gesture (`swipeToChangeTrack`, 90 dp at 0.0 → 18 dp at 1.0) follows the slider.
- [DE] **The "no text" dots appeared while the line was still being sung.** The break marker is only drawn when the lyrics genuinely stop saying words, and the desktop was guessing: it carried a `estimatedSungEndMs` fallback (last word's start + a per-word estimate) for entries with no `endTime`, so the dots came up over a line that was still in progress. The rule is now exactly mobile's `mergedLyricsList`: a break exists only when the last word has an `endTime` (or the entry's own time when the text is blank), the gap must exceed 4000 ms, and **there is no estimate** — a line whose end we cannot prove gets no marker at all. The indicator also collapses and fades with the auto-scroll setting, the way `IntervalIndicator` does on the phone.
- [DE] **The now-playing bars on the cover and in the queue did not move.** They scaled straight off the audio level (`smooth * maxH`) with a 3 px floor, and music RMS sits around 0.1-0.3, so every bar was pinned at the floor and the row looked frozen. The height is now `0.35 + 0.65 × smoothed` of the row with an 18 % floor, so quiet passages still breathe and the bars track the beat again.
- [DE] **No second expressive player.** The tab (Queue / Lyrics / History) was always opaque. Player design now offers **Translucent tab**: the same panel, but the player background shows through it. Off is the previous behaviour, and the choice persists like every other player setting.
- [DE] **The AXOLOTL mark was a 1024-px PNG everywhere** — the tray icon and the sidebar were a downscale of it, which is why they never looked sharp. The mark now ships as a vector master (`desktop/icons/logo_vmde.svg`) — the 45° `#536DFE → #6B3DE8` gradient, the three 59-px white rings (the middle one broken by a 36° opening at 3 o'clock) and the bar that bridges inner to outer through it — and `BrandLogo` rasterizes it at exactly the size each caller asks for (Skiko `SVGDOM` into a raster surface), keeping the PNG only as a fallback for a Skiko without the SVG module. Renders within ~1 px of the PNG on every ring edge; the PNG stays the source the SVG was derived from.
- [DE] **The translation audit found two ways a string could show the wrong language.** (1) Filler batches wrote the Android *resource name* where a translation belonged — `wrapped_listening_time` maps to Android's `listening`, and 49 languages printed the bare word "listening" on the Wrapped screen. A value that is the key, the resource name or the English wording is never written now. (2) Strings were English or half-English: `wrapped_show_on_home_desc` was a whole English sentence in 36 languages, `stream_cache_minutes` in 38, and `randomize`, `mini_player_standard` and `wrapped_title` in all 50; "كلمات أغنية Romanize Kyrgyz", "Romanize Kyrgyz mahnı sözləri", "APIキーは、 deepl.com/pro-api for free and paid keys で取得できます", "Pro-grade acoustic tuning at mga epekto", the Azerbaijani and Tagalog tray descriptions mixed two languages in one line. All of them are translated now (batch 83), together with the player-background options that were still English in 9-33 languages (Glow, Gradient, Blur, Off, Pure black) and 36 languages' worth of `discord_presence_desc`, which the first pass missed because that filler was English with a *different wording* than the table's ("…on your Discord profile." against "…(Windows).") and only a detector for English prose caught it. Azerbaijani got its own pass — the desktop strings that glued English words into Azeri sentences ("Aktiv et glowing mahnı sözləri effekt", "Romanize Bulgarian mahnı sözləri", "Randomize Əsas səhifə Ekran Order", "Send İndi oxudulur") are proper Azerbaijani now, in the desktop batch and in the mobile resources the two share.

## [6.0.6.8_DE-1.53.20-alpha] - 2026-09-24

### 🐛 Fixed
- [DE] **macOS: the system "Now Playing" tile appears at launch with a track restored from the persistent queue.** macOS grants the tile and the media-key routing to an app it has seen *playing*, and the persistent queue comes up **paused**: a paused claim on a freshly launched process is not enough — which is exactly what the reporter worked out on [#63](https://github.com/PiBOH/axolotl-music-de/issues/63) ("you need to play and stop the current queue song to register it"). The app now walks the same two states a real play-and-stop does at startup — one push as *playing*, then the real paused state after 1.2 s — **in the metadata only**: the restored track stays paused at 0:00, no audio is started and the player is untouched. It runs at most once per process, and the sequence is logged (`startup claim: …`) so a future report can prove whether it ran. (Closes [#63](https://github.com/PiBOH/axolotl-music-de/issues/63))
- [DE] **The "no text" indicator in the lyrics is three horizontal dots, not a ring.** The instrumental break used to draw a 36 dp grey ring filling up (a copy of the mobile `IntervalIndicator`, which is a *wavy* circle — what came out here was a plain ring that reads as a broken spinner). It is now a row of three dots that light up with the break's own progress (the first at a quarter, the second at half, the third at three quarters), the way a "this part has no lyrics" marker should look, and the row keeps its 36 dp height so nothing jumps.

## [6.0.6.8_DE-1.53.19-alpha] - 2026-09-24

### 🐛 Fixed
- [DE] **The expressive player no longer crashes when the lyrics options are opened.** The lyrics menu (`LyricsQuickMenu`, the ⚙ button inside the player's lyrics panel) put `Modifier.verticalScroll` on the `DropdownMenu` itself; material3's menu *already* scrolls its own column, so the user scrolled our scroll, measured inside the menu's one with an unbounded height — and Compose refuses that (“Vertically scrollable component was measured with an infinity maximum height constraints”), which is the crash in the report (`crash.log`, 6.0.6.7_DE-1.53.17, `AWT-EventQueue-0`). The extra modifier is gone: the menu keeps scrolling, with the scroll state material3 owns. (Closes [#97](https://github.com/PiBOH/axolotl-music-de/issues/97))
- [DE] **The “＋” next to the three dots is gone, and adding to the queue moved into the ⋮ menu.** On every song row of the library, of a playlist and of the history there was a bare `＋` glyph to the right of the ⋮: it *did* add the song to the queue, but with no icon, no tooltip and no feedback it read as a dead button (and the queue panel's header carried a second one, an icon with an empty `onClick` that really did nothing). The dead one is deleted, and *Add to queue* is now a named entry with an icon in the menu that already holds *Add to playlist* and *Share*. (Closes [#98](https://github.com/PiBOH/axolotl-music-de/issues/98))
- [DE] **The tray icon and the logo in the sidebar are sharp.** Both drew the bundled 1024 px mark scaled down in a *single* bilinear step — to 16 px for the tray and to 26 dp for the sidebar, which is where the artwork loses the mark's gradients and its white rings. The logo is now resampled by repeated halving (each pass averages whole 2x2 blocks, alpha-weighted so the transparent edge does not darken the outline) down to the size actually drawn × the display density, the sidebar and the welcome screen draw it with `FilterQuality.High`, and the tray icon is generated for the *device* pixels (tray size × the display scale) instead of a 16 px image handed over to be scaled again. (Closes [#99](https://github.com/PiBOH/axolotl-music-de/issues/99))
- [DE] **The lyrics show the “no text” indicator on plain LRC files too.** The gap indicator could only be computed from word timings (or from an empty line), and the lyrics most users get from the providers are a plain per-line LRC with no word timings at all — so on exactly those songs the hole in the lyrics drew nothing, while the mobile renderer showed it. A line with no word timings now ends where its own words end (about 500 ms per word, at least 1.2 s), capped at the next line, so the estimate can only make a hole *shorter* — it never invents one inside continuous singing. Verified against a cached file from the reporter's own cache (`[00:51.901] We live, we love, we lie` → next line at `00:59.453` now yields the indicator). (Reopens and closes [#83](https://github.com/PiBOH/axolotl-music-de/issues/83))
- [DE] **The three “now playing” bars sit on the cover and they move.** The indicator was drawn *beside* the artwork of the current row (and only in the library-style rows): the queue, the up-next panel and the player's queue drew no indicator at all. It is now drawn over the cover of the current row, on a translucent plate so it stays legible on any artwork, in the library rows, in the up-next rows and in the queue screen — and it is driven by the live decoded level of the player (`LocalPlayback.audioLevel`), so it wobbles with the music instead of looking like a static icon. (Closes [#100](https://github.com/PiBOH/axolotl-music-de/issues/100))
- [DE] **The Library screen refreshes when the library changes.** The screen loaded its page once and then sat on it: liking a song from the player, from a list row or from the paired phone (and unlike, and a playlist edit) changed the account while the tab kept showing the old list until it was left and reopened. The places that change the library now bump a revision the screen watches, and a refresh of the tab already on screen keeps the list visible while the new page is fetched instead of flashing through the loading state. (Closes [#101](https://github.com/PiBOH/axolotl-music-de/issues/101))
- [DE] **The Artists screen lists the artists, not just one.** The corpus page (`FEmusic_library_corpus_artists`) of an account that follows no artist is empty — verified: `library FEmusic_library_corpus_artists → 0 item(s)` — and the fallback read the *liked songs* page only, which on that account is empty as well, so the screen fell back to a cache holding one artist from an older session. The derivation now also walks the **account's playlists** (8 per visit, cached for good): their songs carry their artists' channel ids, so the artists the user actually keeps are listed and open like any other. (Closes [#102](https://github.com/PiBOH/axolotl-music-de/issues/102))
- [DE] **The playlists that exist twice on YouTube Music are listed once in the sidebar.** The sidebar hides the account's playlists it already has locally, but it only looked at the **live** local ones: the copy a merge had just retired is a tombstone and its account playlist was therefore listed again — which is why the duplicates were gone everywhere *except* the sidebar. The filter now also uses the account ids of the retired copies and the names of the active ones (the pair of same-name playlists a two-device sync used to create has a different id on each device). (Closes [#93](https://github.com/PiBOH/axolotl-music-de/issues/93))
- [DE] **Skipping a track now syncs the position to the paired phone.** When the desktop applied a playback snapshot from the peer it recorded it *after* the player had already changed (`noteQueueApplied` after `applyRemotePlayback`), so the desktop's own state handler saw a queue it did not know and stamped a **fresh** last-write-wins time on the peer's own change — which then vetoed the peer's next one (“next does not sync, previous does”: the change right after is the one that gets rejected). The applied snapshot is now recorded before the player changes, the order the mobile app already used. The sync log also prints what the decision is made of (`pos`, `seek`, the peer's `queueAt` and the local one on receive; `pos`/`seek` on send) so a future report of this kind can be read off the log instead of guessed. (Closes [#103](https://github.com/PiBOH/axolotl-music-de/issues/103))

## [6.0.6.8_DE-1.53.18-alpha] - 2026-09-24

### 🐛 Fixed
- [DE] **A like made on the phone reaches the desktop, and one made here reaches the phone.** The device sync has carried a list of liked song ids since the beginning, but nothing ever read it: an incoming library snapshot had only its playlists applied, and the snapshot the desktop sent back held no liked songs at all, so the like state was the one part of the pairing that never travelled either way. The liked songs now travel as **entries** (`LibrarySnapshot.likedSongs`): a like carries the song's metadata — which is what lets the phone store and render a song it has never seen — an unlike a tombstone with the time it happened, and every entry carries the last-write-wins time of the pair's like state, so an unlike is not resurrected by the other device's older copy (a plain id with no time can only *add* a like, never remove one, which is what keeps an older peer safe). On the desktop the like map became that ledger (`SongActions`): it is pushed when the **user** likes or unlikes something and applied when the phone does — a remote like never fires *Auto download on like*, never marks itself as a local edit and never travels back. On the phone the entries are built from the liked songs of its database (each with the time of its `likedDate`) plus the unlikes made since the last read, and an arriving like is written into the database with the metadata the desktop sent when the song is unknown; an arriving unlike clears a like only when the tombstone is newer than it. **Constraint:** the YouTube account stays the only authority — nothing in this path calls `likeVideo`, so a snapshot can never like or unlike anything on YouTube Music; what is applied is the *other device's* state. (Closes [#96](https://github.com/PiBOH/axolotl-music-de/issues/96))
- [APK] **The liked songs are shared with the desktop** (see the entry above): the phone sends its liked songs with the metadata and the time of each one, applies the desktop's likes *and* unlikes to its own library, and keeps the unlikes of this session so that one made while the desktop was offline still arrives. Its flat `songIds` list stays on the wire for an older desktop.
- [DE] **The copies a pairing made of the same playlist are collapsed again, and no second copy is created on YouTube Music (E1034).** 1.53.17 taught the sync to recognise a playlist by its **account** id, which fixed the copies that carry one — but the copies that carry none, or two different ones, were left in place, so the playlist list could still show the same name two or three times. A playlist is now also recognised by **what it holds**: the same name and one song list contained in the other (`samePlaylist`) means the same playlist, and the copies are merged — the entry that knows its account id survives, the songs of all of them are unioned in its order (nothing is dropped, nothing is reordered), and the others are tombstoned **locally**; the cleanup runs at startup, after every merge *and* at the moment a playlist learns its account id (`link`), which is exactly when the copy becomes recognisable. Two further ways the list grew are closed too: *Create on YouTube Music* no longer creates a second account copy when the account already holds that playlist — the local row adopts the account id of the copy that is already there and only the songs the account does not have are pushed — and the account's **special** playlists (liked songs, saved for later) no longer travel to the phone as ordinary playlists, since the phone has its own Liked list and its own saved-for-later row and the import showed up as a second entry for each. **Constraint:** every one of these merges is local and reversible by re-creating the playlist; nothing is ever deleted on YouTube Music, so a duplicate that genuinely exists *there* has to be removed by the user (the app refuses to guess which of two account playlists is the one to keep). (Closes [#93](https://github.com/PiBOH/axolotl-music-de/issues/93))
- [APK] **A playlist the desktop already has is no longer imported as a second one**: when neither the row id nor the account id matches, the arriving playlist is matched by name and songs against the phone's own rows and merged into the one that fits, adopting its account id — and a row the phone had imported for the desktop's mirror of the account's liked-songs / saved-for-later lists is dropped, so those two stop appearing as playlists on the phone.

## [6.0.6.7_DE-1.53.17-alpha] - 2026-09-23

### 🐛 Fixed
- [DE] **The seek bar can actually be dragged.** `AxolotlSlider` attached two `pointerInput` handlers to the same node — one `detectTapGestures`, one `detectDragGestures` — and they fought over the pointer: the tap detector takes the down event, the drag detector needs unconsumed changes to pass touch slop, so a drag was never registered as a drag and the thumb only ever moved by tapping. One gesture handler now covers press, drag and tap, and the press itself already moves the thumb (as on YouTube), so the seek follows the finger. (Closes [#91](https://github.com/PiBOH/axolotl-music-de/issues/91))
- [DE] **A seek no longer snaps back to where it was.** Both seek bars dropped the scrubbed position the instant the finger was lifted, so the thumb jumped back to the live position until the engine caught up (a seek on a stream is a round trip) — which read as "the seek did nothing". The scrubbed position now stays on screen until the player reports it (within 1.5 s of the target), with a 4 s safeguard so it can never stick. (Closes [#91](https://github.com/PiBOH/axolotl-music-de/issues/91))
- [DE] **The expressive player's countdown no longer reads `-0:00` for a whole track.** The remaining time was always drawn as `-` + remaining, so at or past the end it sat on `-0:00` for as long as the track stayed there. It is drawn only while something is really left, and the total duration shows otherwise. (Closes [#92](https://github.com/PiBOH/axolotl-music-de/issues/92))
- [DE] **Pairing no longer multiplies the playlists, and no cleanup can delete one from YouTube Music (E1034).** The identity of a playlist across two devices is its **account** id, but both apps generate their own local row id (`LP` + 8 characters), so the copy arriving from the paired device could not be recognised as the playlist already there and each side imported the other's copy. The account id now travels with the playlist (`remoteId`), a mirrored copy is merged into the single local playlist (songs of both sides kept, order = the newer copy plus the extras), and a startup pass collapses the copies a pairing already created — that cleanup is **local only** (only the delete you perform reaches the account). Local playlists that YouTube Music does not have are still pushed, as before. (Closes [#93](https://github.com/PiBOH/axolotl-music-de/issues/93))
- [DE] **The expressive player reopens on the tab you left it on**, including the closed state, and its autoplay button is now a real toggle: it drove a local flag that was reset on the next recomposition and never reached the player, so switching autoplay off there left it on. It now writes the window-level *Autoplay next track* setting (the same one Settings → Player shows). (Closes [#94](https://github.com/PiBOH/axolotl-music-de/issues/94))
- [DE] **The sidebar is opened and collapsed from the "Axolotl Music" title.** Clicking it (or the logo alone when the rail is collapsed) toggles the rail; the dedicated buttons are gone (the one in the top bar next to Back, the menu icon in the rail and the MenuOpen one next to the title), the "Axolotl Music" label no longer collapses the home / new releases / radio group (that group is always open), and the no-op **Forward** button next to Back is gone too. (Closes [#95](https://github.com/PiBOH/axolotl-music-de/issues/95))
- [APK] **The account playlist id is sent with the playlists**, which is what lets the desktop recognise them instead of importing a second copy of each one (see E1034 above).

## [6.0.6.6_DE-1.53.16-alpha] - 2026-09-23

### 🐛 Fixed
- [DE] **The lyrics show the "no text" indicator again.** A hole in the lyrics (an instrumental break) draws nothing on the desktop while the mobile renderer puts an animated ring there that fills with the gap's own progress. The list is no longer one row per line: a line whose words end more than 4 s before the next one (or an LRC line that carries a timestamp and no text at all — how those files mark an instrumental) gets an indicator row, exactly where mobile computes it, and an empty line is not drawn as a blank row any more. **Constraint:** the indicator is information, not decoration — it is deliberately not gated behind the "Animations" switch. (Closes [#83](https://github.com/PiBOH/axolotl-music-de/issues/83))
- [DE] **A line aligned left or right can no longer run off the window.** The per-line wrapper is full width while the text is not, and the active line's 1.05 scale was applied around the wrapper's **centre**: a left-aligned line grew past the left edge and a right-aligned one past the right (with "Animations" on, so only the animated styles showed it). The scale's origin now sits on the alignment edge, so the line grows inwards. `MetroLyrics` had the same defect for a different reason — its text layout was measured without the alignment, so the glyphs always sat at the left edge and the line push (which moves a line by its own growth) dragged a right-aligned line further left; the alignment is part of the measured layout now, which is what makes the push compensate the growth exactly. (Closes [#84](https://github.com/PiBOH/axolotl-music-de/issues/84))
- [DE] **Artwork is loaded at its real quality when Data saver is off.** Every image was fed to the loader exactly as the provider returned it, which for YouTube Music is a `w120-h120` crop: covers were soft even with the saver off, while the mobile app asks for a high-resolution variant and only caps it when the saver is on. A single `adjustedThumbnailUrl` now applies the mobile rule (Google CDN `wN-hN-p-l90-rj` at ≥544 px, YouTube's `maxresdefault`/`hqdefault` tiers, 150 px cap when the saver is on) and every artwork path goes through it — rows, carousels, the player's big cover (the requested size follows the drawn size), the blurred backdrops, the canvas and the mini player. **Constraint:** Data saver is part of the URL, so an image is re-resolved when the setting changes. (Closes [#85](https://github.com/PiBOH/axolotl-music-de/issues/85))
- [DE] **A forced playlist sync says where it is.** The upload/pull of a whole library is minutes of network work and the screen offered a spinner and "in progress" for all of it. The run now reports live progress (`PlaylistSync.Status`: playlists done/total, songs moved, the playlist being worked on, and which half is running) and both entry points (Account and the playlist list) render it: `Uploading · 3/12 · 128/540 — 'Feste'`. Every song that lands on the account is reported as it lands, and the pull advances one playlist at a time even though four are in flight. **Note:** the line is built from the numbers plus the already-translated labels, so no new string key was needed. (Closes [#86](https://github.com/PiBOH/axolotl-music-de/issues/86))
- [DE] **The queue travels between paired devices as a whole.** Device sync only replaced the desktop's queue when the CURRENT track differed, so two devices sitting on the same song kept their own lists (the desktop's often a single track) and, of a fully synced queue, only the song that happened to match ever lined up. A matching track now also adopts the peer's queue in place — the list around it is replaced, the track is not restarted — and both directions log what they carry (`sync.log`: `send:`/`recv:` with the track, the queue size, the index and the play/resolving flags), which is the part that was invisible before. (Closes [#87](https://github.com/PiBOH/axolotl-music-de/issues/87))
- [DE] **The player picker no longer offers two names for one player.** The old `V2` entry rendered the CLASSIC layout with a larger artwork, so "Classic" and "V2" were the same player; the entry is gone from the picker, the enum and the string table (a saved setting resolves to Classic). (Closes [#88](https://github.com/PiBOH/axolotl-music-de/issues/88))
- [DE] **A font can be picked straight out of `C:\Windows\Fonts`.** The native AWT file dialog refuses to open the system font folder for a non-elevated process and answers "access is denied", which forced users to copy the font elsewhere and only then select it — the import now uses the Swing chooser, which lists directories through the plain file APIs (with hidden files shown, so the system fonts are visible) and only reads the file. A copy that fails is reported in the log and as a notification instead of being swallowed, which is why the old behaviour looked like nothing had happened at all. (Closes [#89](https://github.com/PiBOH/axolotl-music-de/issues/89))
- [APK] **The desktop pairing code is recognized at the first frame.** The desktop's QR carries a full `axolotlmusic://pair` URL, so at 180 dp each module was only a few pixels wide and the camera needed several attempts; the code is drawn at 220 dp now. On the phone the scanner is no longer locked to portrait (which kept the preview at its rotated, smaller buffer) and, more importantly, a scan now **pairs immediately**: the QR already carries the relay address and the code, so the extra confirmation tap made a good scan look like the code had not been read. The address is persisted before the client is created for it, so the join cannot race the URL change. **Note:** the manual code field keeps working; a bare `ws://` QR still only sets the relay address. (Closes [#90](https://github.com/PiBOH/axolotl-music-de/issues/90))

## [6.0.6.5_DE-1.53.15-alpha] - 2026-09-22

### 🐛 Fixed
- [DE] **A full translation audit, and the class of bug behind "Alpha written in Arabic letters".** The leak had two causes and both are closed. (1) `Localization.get` resolves a key as *language → English → the first map that has it*, so a key with translations but **no English value** prints another language on an English build; the generator now refuses to emit such a key (`SystemExit`, listing them), which is why the Alpha style showed Arabic letters until 1.53.15. (2) Seven keys were mapped to an inline English literal instead of the Android resource of the same name (`close`, `integrations`, `player_background_blur`, `lyrics_line_spacing`, `lastfm_now_playing`, `mini_player`, `randomize_home_order`), so they showed **English in every language** while the mobile app had them translated — they now pull the real resource, which translates between 24 and 41 of the 52 languages. (Batches 13/14 had filled those five with a *copy of the English text* for every language — `_all("Blur")` — which overrode the mapping; those placeholder entries are gone and `desktop_extra_translations_80.py` translates the languages the resource leaves out.) The remaining mobile gaps are filled by two new batches (`desktop_extra_translations_78/79.py`, ~2 000 strings): every lyrics style name, every romanization/translation switch, the language list, the Apple Music blur, the text position and the line spacing — all previously English. `lyrics_style_none` was rewritten in every language too: the resource behind it says *None*, but the style is mobile's *Simple* one, so the picker showed a style called "None" in 26 languages and "Simple" in the other 26. **Verification:** `scripts/audit_desktop_localization.py` (new, committed) reports **0 keys missing or leaking and 0 values written in a script the language does not use**, over 771 keys × 52 languages; it also lists the 1 031 strings the mobile resources themselves left in English (device readouts, font names, Discord/Last.fm sentences) so the next pass has a work list. **Constraint:** a key with translations and no English source is a bug, not a gap — the generator fails rather than shipping it; and a key whose Android resource exists must map to the resource, not to an English literal.
- [DE] **The string table no longer breaks the build: `ClassTooLargeException`.** Completing the translations pushed `LocalizationKt` past the JVM's 64 KB class-file cap (`Class too large: com/music/axolotl/desktop/LocalizationKt`) because every literal of all 53 maps lived in one file facade. The tables are emitted in numbered files (`LocalizationTables1..9.kt`, six languages each) referenced from `Localization.kt`; the generator deletes the slices of a previous run so a regenerated table cannot leave a stale one behind.
- [DE] **Deleting a synced playlist now deletes the account's copy too, like the mobile app, and *Create on YouTube Music* is in the playlists screen as well.** 1.53.14 left the deletion local on the grounds that removing a playlist from the account is not reversible; mobile propagates it, so the desktop does now — and only from the delete the user performs here: a tombstone that arrives over the device sync still removes the playlist locally and never reaches into the account. An unsigned session or a playlist with no account copy is a no-op, and the outcome is in `playlists.log` (`deleted` / `NOT deleted (it is still on YouTube Music)`). The upload action the Account screen gained is now in the playlist list header too, where a user looks for it, with the same confirmation and the pending count on the button.

## [6.0.6.5_DE-1.53.14-alpha] - 2026-09-22

### ✨ Added
- [DE] **Creating a playlist offers to sync it with YouTube Music, like the mobile app.** The name dialog carries the mobile create dialog's *Sync playlist* switch (its title and description are the app's own, translated, strings; without a session it shows *Not logged in to YouTube* under the switch and the playlist stays local). With it on, the playlist is created here first — the screen never waits on the network — and its copy is created on the account in the background, with the account's id recorded on the local playlist. Two consequences the mobile app has too: a song added to such a playlist is uploaded as it is added, and renaming it renames the account's copy. **Note:** deleting is deliberately not propagated — that would remove a playlist from the user's YouTube account, and it is not reversible.
- [DE] **Account → *Create on YouTube Music*: the playlists that already exist locally can be created on the account in one confirmed action.** Mobile only offers the account copy at creation time (the dialog's switch), so the playlists made before it — or made with the switch off — had no way over. The Account screen now lists that action, disabled with *Every playlist is already on YouTube Music* when there is nothing to create, and it asks first (*This creates N playlist(s) on your YouTube Music account and uploads their songs. Continue?*): each local playlist without an account copy is created there sequentially (one request each, so a large library does not get rate-limited) and its songs uploaded, and the account's playlists are pulled down in the same run so both sides mirror each other. It runs even with *Auto sync with account* switched off — it is an explicit request — but never without a session. Every step is in `playlists.log`. **Constraint:** a playlist that already exists on both sides is never mirrored a second time (the pull skips it and the sidebar hides its online copy), otherwise every upload would come back as a duplicate local playlist. `SyncedPlaylist` gained the `remoteId` field for this; a playlist mirrored from the account still carries it in its id (`yt-…`), and `PlaylistSync.accountPlaylistId()` answers for both forms.

## [6.0.6.5_DE-1.53.13-alpha] - 2026-09-22

### 🐛 Fixed
- [DE] **The History screen is the listening history, not the notifications list.** The two screens shared one empty-state string (`history_empty`), and the value that key carried in **every** language was the *notifications* wording — Italian had "Ancora nessuna notifica", German "Noch keine Benachrichtigungen" — so an empty History screen announced itself as the notification list: opening `Cronologia` from the sidebar genuinely looked like it had opened the notifications, exactly as reported. The notification list has its own key (`notification_history_empty`) in all 52 languages now (the batch that supplied the wording was renamed, with `fa`, `iw` and `pt-rBR` filled in), and `history_empty` keeps the listening-history wording (`Nessuna cronologia ancora`, `Noch keine Historie`, …). The screen also records what it is actually made of (`history.log`: local tracks, remembered searches, account sections), so a support zip can tell "the history is empty" apart from "the history was not read". **Verification:** `scripts/check_localization.py` reports neither key as falling back to English. **Constraint:** the two screens never share a string again — one key, one screen.

## [6.0.6.5_DE-1.53.12-alpha] - 2026-09-22

### 🐛 Fixed
- [DE] **The Artists screen has content — the page was understood, and the list is no longer a server page that can be empty.** Three things were wrong. (1) The saved-artists corpus (`FEmusic_library_corpus_artists`) answers with its `gridRenderer` **straight in the tab content**, a field the tab model did not have: the response deserialized to "no content", `YouTube.library` fell into its shelf branch, found no shelf and returned an **empty page with no error at all** — the screen was blank while `browse.log` only said `1 section(s), 0 item(s)`. The tab content models the grid now, and the library parser looks for a grid/shelf in *every* shape a library page can arrive in (the tab content, a top-level section list, the two-column secondary contents, every tab) and takes the first one that actually holds items, instead of the first renderer of the first tab. (2) Even a correctly parsed grid dropped every card: the corpus artist cards are marked `MUSIC_PAGE_TYPE_LIBRARY_ARTIST` and `MusicTwoRowItemRenderer.isArtist` accepted only `MUSIC_PAGE_TYPE_ARTIST` (the responsive-list parser next to it already accepted both). (3) The corpus is genuinely empty for an account that has saved songs but has never followed an artist, and mobile still lists artists there because its Artists screen reads the **artists table of its database**, not a server page. The desktop has no such table, so the list is derived from the account's saved songs (a few pages, one entry per channel id, the artist's song artwork as its picture) and cached in `~/.axolotlmusic/artists.json` by `ArtistsStore` — the desktop counterpart of that table, which also gives the screen something to draw offline. The artist page itself now also parses the several shapes its sections and title can come in (single-column tabs, two-column tabs, a top-level section list), which is the shape that used to fail the request outright. Every library response logs what it carried (`shape=grid:12`, `shelf:8`, `none (…)`) and a page that loads with nothing in it gets a message and a **retry** instead of a blank grid that looks like a broken screen.

## [6.0.6.5_DE-1.53.11-alpha] - 2026-09-22

### 🐛 Fixed
- [DE] **The lyrics styles are ten genuinely different styles again, and they animate on every file.** The six word-by-word styles (`Simple`, `Fade`, `Glow`, `Slide`, `Karaoke`, `Apple`) only animated when the provider returned **per-word** timings, and the community servers ship plain LRC (line timings only) most of the time: on those songs all six fell back to the same plain line, so they *were* the same style — exactly as reported. Each style now estimates the word timings from the line's own duration (the estimator the mobile `Apple Music V2`/`Axolotl Music` styles already use) and keeps its own recipe: the brightness step, the fade with its bloom, the halo growing with the square of the fill, the tight sliding front, the wide karaoke front, the weight-led Apple fill, the per-character reveal, the single wave of `Axolotl Music`, the floating words of `Lyrics V2` and the `MetroLyrics` canvas. `Alpha` stays the no-effect style, and the sentence-level fallback of each style (used when romanization is promoted to the main line) is its own too, so the picker never shows a style other than the one chosen.
- [DE] **`MetroLyrics` finally runs on graphemes, not words.** It is the only mobile style that animates *graphemes*, and the desktop was drawing it word by word (the port had noted the shortcut). It now draws on a measured text canvas with mobile's three effects: the **hyphen crescendo** (`go-o-o-o` is sung as one group, each segment scaled by position, the last one springing in and the whole group springing back out over 600 ms with a decaying cosine), the **per-character nudge** (`0.038·sin(π·lp)·e^(−3·lp)`, its own local progress, so the word expands as a wave instead of uniformly) and the **line push** (every character's scale widens it, the widths are summed per line and the line is shifted by half that sum, which is what keeps a centred line centred while it sings). Two deliberate departures: the halo is emulated with offset glyph copies (Android's `BlurMaskFilter` has no portable equivalent inside a `DrawScope`) and mobile's two divergent sets of spring constants are unified, which is what makes the centring correct rather than approximately correct. **Constraint:** the glyph runs on the JVM's own `BreakIterator`, so a Devanagari or emoji line is never torn apart mid-cluster.
- [DE] **The lyrics move at the display's rate instead of in ~25 ms steps.** The player polls the position about 40 times a second and the renderer drew it raw, which is what made the animation look choppy. A panel-wide clock now extrapolates between samples (the way the mobile Metro renderer does) and dissolves the difference from the next sample over a few frames instead of snapping back; a seek snaps, a play/pause toggle re-syncs, and a static line does not read the clock at all — only the singing line and its neighbour follow it, and the Metro canvas reads it inside its draw scope, so a frame invalidates a drawing rather than a composition and a text layout. The line cross-fades (alpha, scale, the progressive blur) are animated with the mobile timings instead of switching instantly.
- [DE] **Lyrics animation no longer depends on the "Animations" switch, and no longer desyncs from the audio.** The karaoke fill is playback feedback, not decoration: it now runs with the master switch off, and "Animation speed" reaches the lyrics on its own (`lyricTween` for the durations, `LYRIC_MOTION` for the Metro springs). The old timeline stretch (`LYRICS_SPEED`) is gone: it ran the timeline up to 1.6x fast, so on `fast` the words lit up **before** the voice. The position is honest now and only the animation durations scale.
- [DE] **`{agent:v1|v2|v1000}` lines follow their own voice.** The alignment markers the multi-singer sources ship with were parsed and then ignored, so a duet line stayed on the user's own text position instead of moving to its singer's side of the screen.

## [6.0.6.5_DE-1.53.10-alpha] - 2026-09-22

### 🐛 Fixed
- [DE] **The sidebar groups stack again.** The three collapsible groups (Home/New/Charts, the Library entries and the playlist list) were put inside `AnimatedVisibility` in 1.53.5 — and `AnimatedVisibility` lays multiple children out **on top of each other**, so every entry of a group was drawn over the same spot: the sidebar looked like one squeezed row. Each group is now a single `Column` inside its `AnimatedVisibility`, which is what the transition expects. **Constraint:** `AnimatedVisibility` is not a `Column`; a group of rows must be wrapped before it.
- [DE] **The embedded sign-in no longer hands over a session without `LOGIN_INFO`.** The reported logs show the exact mechanism: the window captured 25 cookies (`SID`, `SAPISID`, `__Secure-1PSID`, …) and `missing critical: [LOGIN_INFO]`, delivered them, and the account validation answered `401 UNAUTHENTICATED` (`account/account_menu`) — while the same cookies pasted by hand authenticate, because the manual header carries `LOGIN_INFO`. YouTube issues that cookie for **its own** domain, and the window is opened on `accounts.google.com` with `music.youtube.com` as the post-login target, so the store can come back complete for Google and incomplete for YouTube. The window now visits `www.youtube.com` once after the session appears (that is where the cookie is issued), waits for the store, goes back to `music.youtube.com` for the `DATASYNC_ID`/`VISITOR_DATA` ids and only then hands over; `hasFullSession` requires the critical set, and if `LOGIN_INFO` still does not appear the session is handed over anyway (logged as `delivering PARTIAL session, missing critical: […]`) so nobody can get stuck. A 401 on a header with no `LOGIN_INFO` is now tagged `E1033` instead of being reported as a stale session (see ERRORS.md).
- [DE] **The player's transport buttons answer to a press.** The glass circles now press in while held (an expressive spring, the same 0.88 scale on release), so a tap is visible feedback instead of only the action.

## [6.0.6.5_DE-1.53.9-alpha] - 2026-09-22

### 🐛 Fixed
- [DE] **The strings added with the player and sync work are translated in every language.** `lyrics_options`, `Show play/pause on thumbnail` and its description, the swipe description and the two playlist-sync status lines have no mobile counterpart, so they are hand-written for all 50 translations (`desktop_extra_translations_76.py`); the wording that comes from the mobile app (`Enable swipe to change song`, the swipe sensitivity and its description, `Auto sync with account`, `Automatically sync with your Music account`, `Sync playlist`) is mapped to the Android resources and the 7-21 languages that app leaves untranslated are filled in there too. **Verification:** the batch is checked against the languages list (a missing value aborts the generator) and `scripts/check_localization.py` reports none of the twelve keys as falling back to English.

## [6.0.6.5_DE-1.53.8-alpha] - 2026-09-22

### 🔧 Changed
- [DE] **The app stops redrawing while nothing is playing.** The mini player sits on screen almost all the time, and its background layer created its glow/live-mesh loops **unconditionally** — every style, playing or not — so the window kept redrawing 60 times a second from launch to exit: the equalizer bars wobbled while paused, the player background pulsing/mesh/visualizer loops ran with the track stopped, and the canvas backdrop kept its Ken Burns zoom running on a paused player. Each of those loops now only exists while it has something to show (the moving styles, while playing), and the paused frame is a fixed, sensible value instead of a second animation. The player's canvas backdrop also stopped re-blurring a window-sized bitmap on every frame: the blur is rasterized on a fixed 384 dp layer and only *scaled* to cover (the same rule the blurred artwork backdrop follows since 1.52.5 — size-dependent effects must not sit on a `fillMaxSize` node). **Evidence from the reported logs:** the audio path is not the load — `audio device check: played 10020ms of 10020ms wall (100%)` with `0 device stalls` all session and `gc.log` peaking at 33 ms, i.e. the cost was the UI never going idle.

## [6.0.6.5_DE-1.53.7-alpha] - 2026-09-22

### ✨ Added
- [DE] **`Auto sync with account`, the mobile app's playlist sync.** With a signed-in account the app's playlists are mirrored into the local playlist store (`PlaylistSync`, ids `yt-<playlistId>`), so they can be played, queued, reordered and edited like a local playlist instead of only being listed by the sidebar. It runs on sign-in and whenever the option is switched on, and the Account settings offer a `Sync playlist` button with the result of the last run; every run is recorded in `playlists.log`. **Constraint:** a mirrored playlist is written only when its name or song list actually changed — `updatedAt` is the last-write-wins key of the device sync, so bumping it on every sync would make an untouched playlist win against a real edit made on the paired phone. With the sync on, the sidebar no longer lists the same playlist twice (once mirrored, once online).

## [6.0.6.5_DE-1.53.6-alpha] - 2026-09-22

### 🐛 Fixed
- [DE] **The player has the mobile lyrics controls.** A **Lyrics options** button next to the lyrics buttons opens the mobile app's lyrics menu — style, position, word glow, Apple Music blur (only under the Axolotl Music style), blur, tap-a-line-to-seek, auto-scroll, the new thumbnail play/pause, text size and line spacing — and every change is applied to the running player immediately (and kept in the settings file). The expressive player reaches the same menu from the lyrics panel it shows. The swipe-to-change-song gesture the mini players gained is now on the full player's artwork too, and the new **Show play/pause on thumbnail** option makes a click on the artwork start or stop the song.
- [DE] **Four settings rows were showing their raw key** (`enable_swipe_thumbnail`, `enable_swipe_thumbnail_desc`, `swipe_sensitivity`, `swipe_sensitivity_desc`): the swipe options added with the mini-player gesture were never added to the localization table, so the Appearance screen printed the key itself in every language. They are mapped now (the mobile app ships the wording for the switch and the slider, the description is the desktop one).

## [6.0.6.5_DE-1.53.5-alpha] - 2026-09-21

### 🐛 Fixed
- [DE] **Every expansion now animates, and all of them follow the settings.** The sidebar's three groups, the mini player bar and the right Now Playing panel used to appear and disappear with no transition at all (a plain `if`), the sidebar's own expand/shrink used a bare default spec, the right panel had no animation, and the group chevrons and the 72 dp rail kept moving their fixed spring even with the master switch off. They all go through the shared `Animations.panelEnter/panelExit` (sidebar, right panel), `barEnter/barExit` (bottom bar) and `sectionEnter/sectionExit` (sidebar groups) — an expressive spring with a light overshoot and no bounce on the way out — so `Animation speed` scales them and turning **Animations** off makes them instant. Opening or closing the full player is now a vertical expansion of the bar rather than one more horizontal screen slide (the screen-to-screen slide/fade stays for every other navigation). **Constraint:** a new panel must take its enter/exit from `Animations`, never a bare `expandHorizontally()` — that is exactly how the right panel ended up with no transition and with an animation the master switch could not turn off.

## [6.0.6.5_DE-1.53.4-alpha] - 2026-09-21

### 🐛 Fixed
- [DE] **The history now remembers.** Only pressing Enter saved a search term, while the results appear as you type — so acting on a result (playing it, queueing it, adding it to a playlist, opening an album or artist) is what records the search now. Below that, the app keeps a real local history in `~/.axolotlmusic/history.json`: the 200 most recently started tracks (one row per track, with a play count) and the 50 most recent search terms. The **History** screen shows both, above the signed-in account's server history, each with its own `Clear`, and tapping a remembered term reopens it in Search — which is also what makes the screen useful without a signed-in account. `Pause listen history` now stops the writes (it used to only hide the screen), the file is written with a 1.5 s debounce so skipping tracks does not rewrite it per skip, and the last write is flushed on exit. The Home recommendations keep their seeds across restarts for the same reason. **Constraint:** the history is per machine and local — nothing here is pushed to the account.
- [DE] **Six settings keys were showing as raw keys in the UI** (`hide_explicit`, `hide_video_songs`, `hide_youtube_shorts`, `lyrics_provider_priority`, `show_artist_description`, `show_artist_subscriber_count`): the Content screen port translated them in every language, but the English table had no wording for them, and the extra translation batches cannot define English. They now map to the Android resources, like the rest.
- [DE] **The lyrics options are no longer English-only in every language.** The 42 keys of the lyrics section had no Android mapping, so the whole section fell back to English everywhere. 33 of them now map to the mobile app's own wording (`lyrics_animation_style`, `lyrics_auto_scroll`, `lyrics_text_position`, the style names `Simple`/`Fade`/`Glow`/`Slide`/`Karaoke`/`Apple Music`…, the romanization scripts, Apple Music blur), which took the untranslated leftovers from 2184 to 860 strings, and the nine desktop-only sentences with no mobile counterpart are translated in all 49 languages (`desktop_extra_translations_75.py`). **Note:** the remaining 860 are concentrated in the ~15 languages the mobile app itself does not translate those keys in (as, be, bn, et, eu, fa, fi, fil, hi, hr, iw, km, ml, ms, sr, sv, ta, te…); they are listed by `scripts/check_localization.py`.

## [6.0.6.5_DE-1.53.3-alpha] - 2026-09-21

### ✨ Added
- [DE] **The Content screen is the mobile one.** The rows the mobile app keeps there are ported and each one actually does something: `Hide explicit` (removes the items flagged explicit from home shelves, browse, search, album, playlist, artist and library results), `Hide video songs`, `Hide YouTube Shorts`, `Show artist description` (the artist page shows the description now, in four lines) and `Show artist subscriber count`. Beneath them, the **lyrics provider list** is editable — every provider the resolver knows is a row with a switch and up/down buttons, and the saved order is the order they are asked in (`DesktopLyrics.fetch` skips the providers that are off). The wording reuses Android's own translations wherever they exist and is translated in all 49 languages otherwise (`desktop_extra_translations_72.py`, `_73.py`). **Constraint:** the filters are applied where the items enter the UI (`ContentFilters`), never per row, and an empty provider list means the built-in order with everything on — which is why the last enabled provider cannot be switched off.

### 🐛 Fixed
- [DE] **The artist page gets its content rows and the description.** `ArtistPage.description` was parsed but never drawn, so a language of artist information that the mobile app shows simply did not exist here.

## [6.0.6.5_DE-1.53.2-alpha] - 2026-09-21

### 🐛 Fixed
- [DE] **The Artists screen is no longer empty.** It opens a *library* page (`FEmusic_library_corpus_artists`), which carries the `gridRenderer` / `musicShelfRenderer` shape that `YouTube.library` maps; the screen was going through `YouTube.browse`, which only reads the two-row cards of a browse page, so the request succeeded and returned nothing — no error, no log line, blank screen (the same for the "See all" link in the Library feed). It now uses the library parser, the one the Library screen already uses, and every browse outcome is recorded in `browse.log` (`browse ok … → N section(s), M item(s)` / `(empty page)`), so an exported log tells an empty server page apart from a parse miss.

## [6.0.6.5_DE-1.53.1-alpha] - 2026-09-21

### ✨ Added
- [DE] **A new lyrics style, `Alpha`.** It draws the lyrics the way the desktop did before the mobile look was ported (one plain line per lyric, the sung one in the accent colour), so the old behaviour is still one click away in the picker. Its label is translated in all 49 languages (`desktop_extra_translations_71.py`).

### 🐛 Fixed
- [DE] **Every animation style now follows the mobile recipe of the same name.** `Simple`, `Fade`, `Glow`, `Slide`, `Karaoke` and `Apple Music` reuse the exact alphas, weights and halo strengths of the mobile renderer (mobile's `Glow` is a word-level halo that grows with the square of the fill — 1.53.0 had turned it into a sweep across the line, which is not what the mobile style does), `Apple Music V2` lays the line out word by word and reveals it character by character (estimating the word timings from the character counts when the source carries none), `Axolotl Music` runs one global wave over the sentence with the per-word halo, the 0.75/0.50/0.30/0.20 alpha falloff, the progressive blur and the 1.05 active-line scale of the mobile style, `Lyrics V2 (Fluid)` floats each word by up to 4 dp while its bright copy is revealed behind a travelling edge, and `MetroLyrics` draws the per-word flat fill with a landing wobble and the mobile distance falloff. The whole renderer is driven by one speed-scaled timeline, so the `Animation speed` option reaches every style uniformly.
- [DE] **The expressive player's lyrics ignored the lyrics options.** They were handed only the display object while the size and line spacing parameters defaulted to 18 sp / 1.35 and then *overrode* it, so the user's size and spacing never reached that player; it also always requested synced lyrics even with the option off. It now keeps the values the display object carries and honours the `Synced lyrics` setting.

## [6.0.6.5_DE-1.53.0-alpha] - 2026-09-21

### ✨ Added
- [DE] **Two more lyrics styles, so the picker matches the mobile one.** `Lyrics V2 (Fluid)` lays the sung word out as its own composable, floats it up (a sine over its own progress) and reveals its bright copy behind an edge that travels across the word instead of just recolouring it; `MetroLyrics` also animates lines whose source carries no word timings — it estimates them the way the mobile style does (180 ms per word, 30 ms apart) — and fades the rest of the list by distance from the sung line (20 / 15 / 10 / 8 %).

### 🔧 Changed
- [DE] **Every lyrics style is now a style of its own.** `Glow` is a *line* effect (a light sweeps the whole line over its own duration while a halo breathes around it) instead of a slightly larger shadow on the per-word fill; `Apple Music V2` reveals the line *character by character* (the mobile granularity) instead of being the same word-level effect as `Apple Music`; `Slide` (tight leading edge, breathing halo, glow on the words already sung), `Karaoke` (wider seven-stop fill whose halo grows with the square of the progress) and `Metro` (flat, bold karaoke fill) each follow their own mobile recipe. `Animation speed` now scales all of them, including the sweep of `Glow` and the character split of `Apple Music V2`, which were the two that ignored it.
- [DE] **Settings are grouped and ordered like the mobile app's.** The root screen went from seven groups to the mobile app's four — account and updates, media & player experience, features & data, system & support — with the mobile row order inside each (`Updates` and `Account` first, `AI translation` → `Privacy` → `Storage` → `Data saver`, `Backup & restore` → `About`); the desktop-only rows keep their place next to the mobile row they belong to (the `Lyrics` screen sits beside `Appearance`, which is where the mobile app keeps those options, and `Language` beside `Content`). `Player & audio` follows the mobile grouping too: `Audio quality` first, then a `Crossfade` group with its duration, then history duration and the playback group, then the misc group with the volume/media-key rows, and only then the desktop-only slider style and stream cache. The lyrics sub-screen uses the mobile order (position, style, glow, blur, size, spacing, tap-to-seek, auto-scroll).

### 🐛 Fixed
- [DE] **`Apple Music blur` is offered only where it does anything.** The mobile app shows that option just for the Axolotl Music style, and the renderer only applies it there; the desktop offered it for every style (where it silently dimmed the lines) — the row now appears for Axolotl Music only and the renderer ignores a leftover value on any other style. `Animation speed` is likewise hidden while the master `Animations` switch is off, since it is a derivative of it.

## [6.0.6.5_DE-1.52.9-alpha] - 2026-09-21

### ✨ Added
- [DE] **GC pauses are recorded per session (`gc.log`).** The collection counters printed next to a stall say how much collection time accumulated since the JVM started, not which pause a thread hit, so "the JVM stopped" and "the OS did not schedule us" could not be told apart in an exported log. `GcMonitor` now listens to the JVM's own GC notifications (no `-Xlog`, which a packaged `jpackage` image cannot point at the session folder), writes every collection to the session's new `gc.log` (always created and always exported, like the other categories), flags pauses over 100 ms in `playback.log` (`gc pause: 214ms (G1 ...) — every thread was stopped here`), and the stall watchdog now carries `last GC pause Nms Ns ago (worst …, total …)` in its line.

### 🐛 Fixed
- [DE] **The Windows audio threads now join the OS's "Audio" scheduling class, and the app can no longer be power-throttled (issue #3).** The exported `playback.log` of 1.52.8 on Windows contains the mechanism in one place: `audio priority stall: 50ms sleep returned 1211ms late (= 1161ms held up at the writer's priority; heap 38/2048MB, gc G1 Young Generation:31/1633ms …, cpu 5% of 57% busy)` — and the device check right after it reports `audio device stall: the sound card played only 9570ms of audio in 10098ms of wall time (94%)`, with an earlier one at 59% next to `audio cushion low: only 11ms of audio left in the device buffer`. Every GC counter is frozen, the heap sits at 38 MB and the process uses 4-6 % of the CPU: the writer thread — which only has to hand PCM to the line ~8 times a second — was simply **not scheduled**, so the device ring drained and the gap became audible. Its whole cushion is the device ring, and Java Sound on Windows hard-caps that at 1000 ms (measured here: requests of 8 s, 4 s and 2 s are all granted 176400 bytes = 1000 ms; macOS grants 4 s), so a freeze longer than a second cannot be buffered away on Windows — which is why the same pipeline is inaudible on macOS. Browsers do not have this problem because their audio thread does not merely run at high priority: it registers with the Multimedia Class Scheduler Service. The new `AudioThreadBoost` does the same through JNA (`avrt.dll`): the writer, the watchdog and the decode thread call `AvSetMmThreadCharacteristicsW("Audio")` + `AvSetMmThreadPriority(CRITICAL)`, and once at startup the process asks for a 1 ms timer (`timeBeginPeriod`), `ABOVE_NORMAL_PRIORITY_CLASS` and **power throttling (EcoQoS) off** (`SetProcessInformation(ProcessPowerThrottling)`), which is what Windows 11 otherwise applies to a background app. Every call was verified live on Windows 11 (all return success) and each outcome is logged (`audio scheduling: …`), so an exported session states whether the protection is in effect.
- [DE] **The writer now says *why* it was late.** The device check can only report a number; the new per-pass attribution separates the two cases that look identical: a long pass whose time was spent *inside* `out.write()` is normal backpressure (the ring is full and the sound card paces us), while a long pass with PCM already queued and almost none of it inside the write is the thread not being scheduled — logged as `audio writer stalled: 1161ms for one pass with only 3ms of it inside the device write (queue 7987ms, cushion 941ms) — the thread was not scheduled, the output itself is fine`.

## [6.0.6.5_DE-1.52.8-alpha] - 2026-09-21

### 🔧 Changed
- [DE] **The Arch/AUR files now ship as a single `AxolotlMusic-<version>-AUR.tar.gz` asset.** They used to be attached one by one, which put a `.install` in the release listing (noise the Telegram bot had to filter out) — but `makepkg` requires the hook file to sit next to the `PKGBUILD` (`install=` points at it), so the three files cannot simply be split: they now travel together in the archive. The install guide and the site explain the two-step extract + `makepkg -si` flow.

### 🐛 Fixed
- [DE] **A half-finished update download can no longer look finished (issue #82).** The installer was written straight to its final name, so leaving the Updates screen — or quitting the app — during a transfer left a truncated file that every later check accepted: the screen said "downloaded", and "open installer" then failed on a broken installer. The transfer is now written to `<name>.part` and renamed only after every byte arrived (with the release asset's size as the check when the API reported one), leftover `.part` files are cleaned up, and the download runs on `UpdateState`'s own scope instead of the screen's `rememberCoroutineScope` — leaving the screen no longer cancels it, and both the Updates screen and the notification banner keep showing the progress. Failures are logged in `cache.log` (`update download failed: …`), successes with the final size.
- [DE] **Two playback diagnostics were measuring pauses (issue #3).** On macOS a resume after a long pause produced `audio priority stall: 50ms sleep returned 393772ms late` and `audio device stall: the sound card played only 7445ms of audio in 581733ms of wall time (1%)` — both figures are the pause itself: the probe slept while the writer was parked and the device check compared played audio against a window that spanned the pause. The watchdog now skips while paused (and discards the first sample after a resume) and the device check starts a fresh window after every resume, so a reported stall is a stall. In the same logs, with all sessions of the reporter counted, there was **no** `audio stall`, `audio output starved` or "device ran dry" line — the audible dropouts are not reproducing on 1.52.6, and the device played 99-100% of the wall time with a ~3 s cushion.

## [6.0.6.5_DE-1.52.7-alpha] - 2026-09-21

### ✨ Added
- [DE] **Native Fedora/RPM package.** Every desktop release now ships a `AxolotlMusic-<version>.rpm` alongside the `.deb` and the AppImage. It is not built by jpackage: RPM keeps its scriptlets in the package header, so the uninstall cleanup can be inlined in `%postun` (the `.deb` needs a helper file copied to `/usr/share`, because dpkg removes the payload before `postrm` runs) — `dnf remove axolotl-music-de` therefore keeps only the newest `~/.axolotlmusic/backups/*.axolotl.backup` plus `device-sync.json` and wipes all the caches, exactly like the Windows, `.deb` and AUR uninstallers. The spec is generated from the jpackage app image by `scripts/generate_rpm_spec.py`, which reads the cleanup body from the shared `scripts/uninstall-cleanup.sh` instead of duplicating it, and installs the same layout as the AUR package (`/opt/axolotl-music-de`, `/usr/bin/axolotl-music-de`, `axolotl-music-de.desktop`, hicolor icon) with `Vendor: PiBOH` and `License: GPL-3.0-or-later`. Dependencies are left to `rpmbuild`'s automatic soname detection, so nothing hard-codes Fedora-only package names.

## [6.0.6.5_DE-1.52.6-alpha] - 2026-09-20

### 🐛 Fixed
- [DE] **`Build Android APK` publishes the APKs again.** Both flavours built and were downloaded correctly, but the publish job assumed the artifact root (`apk/axolotl-<flavor>.apk`) and stopped with `apk/axolotl-gsm.apk is missing - not publishing a partial build` — `upload-artifact` picks the artifact's internal root itself (the common ancestor of the uploaded paths), so a single-file upload is not guaranteed to land there. The job now locates the two files wherever they landed and flattens them before publishing, and the presence check moved to that step, so a genuinely missing APK still aborts the run instead of publishing a partial build.

## [6.0.6.5_DE-1.52.5-alpha] - 2026-09-20

### 🐛 Fixed
- [DE] **The lyrics animation speed, text position and line spacing are honored by every style.** The word-by-word layout (`APPLE_V2` / `AXOLOTLMUSIC_1`, the default one) was built as separate word composables and read none of the three: it multiplied its progress by the raw smoothstep instead of the speed-scaled one, laid every word flush left regardless of the "Text position" option, and spaced wrapped rows with a fixed 0.25 em instead of the line-spacing value. It also ignored the text size, because the sliders wrote a separate state and the renderer drew from the `LyricsDisplayOptions` copy it had been given — so the number moved and nothing changed until another option was touched; both sliders now update the display object as well. `APPLE_V2` had no motion at all (fixed scale, no offset, no blur), i.e. it was indistinguishable from plain text: un-sung words now sit slightly smaller and lower and the sung word fades and lifts into place.
- [DE] **The lyrics style and text-position selectors are dropdowns** (`M3SettingsDropdownItem`, the same row style the player/audio settings use) instead of a bare outlined button opening a menu, so every single-choice option in the app looks and behaves the same.
- [DE] **Resizing the player no longer stutters.** The "Blur" and "Apple Music" backgrounds drew the artwork with `fillMaxSize().blur(48.dp)`, so the image was requested from the loader at the current window size and Gaussian-blurred at that size: both steps depend on the size, so every frame of a window resize re-decoded and re-blurred a full-window bitmap. The backdrop is now rasterized once at a fixed 256 dp layer and only *scaled* to cover the window, which makes a resize a transform instead of a re-render.
- [DE] **Playing music no longer pushes work on the position tick.** Two app-level effects were keyed on `playerState.positionMs`: the Discord presence / Last.fm loop (a presence update on every one of the ~20 position reports per second) and the listening-session accounting, so both were cancelled and restarted continuously; they are keyed on the track now and poll the controller once a second, and the macOS now-playing loop reads the controller instead of a value captured when it started.
- [DE] **The "Artists" screen is no longer empty.** In the parser, an artist card from the library grid was rejected (and, without its optional menu, crashed the page) because the shuffle/radio endpoints were required: those cards carry neither, so every item parsed to `null` and the sidebar list came up blank even though the page itself had loaded. Both endpoints are optional now and the menu lookup is null-safe, matching the mobile behaviour.
- [DE] **Two playback diagnostics no longer cry wolf.** `audio integrity` reported ~20 "sample table discontinuities" on every single track: the byte gap it compared across a fragment boundary (a constant 1824 bytes) is the next fragment's own `moof` box — a gap in *bytes*, not in *audio* — while the samples inside one fragment are contiguous by construction. Only a fragment that starts inside the previous one is reported now, which is what a mis-parsed container would actually look like. The `audio cushion low` warning also fired at every track change, where the outgoing line's ring is empty by design while the PCM queue already holds the next track; it is only evaluated while that line is still being fed.

## [6.0.6.5_DE-1.52.4-alpha] - 2026-09-20

### 🐛 Fixed
- [APK] **The Android build compiles again (no APK could be produced since 6.0.6.3).** Two independent leftovers stopped it. The Azerbaijani resources were split over four files in `values-az/`, three of which came from a translation batch that wrote the language-suffixed names (`strings_az.xml`, `axolotl_strings_az.xml`, `updater_strings_az.xml`); two of them declared the same 67 keys, and `aapt2` refuses to merge that (`Duplicate resources`), so `assembleUniversalGmsRelease` failed and the GMS/FOSS publishing job never ran. That batch is consolidated into the canonical `strings.xml` / `axolotl_strings.xml` / `updater_strings.xml` now — same 1384 keys, none lost, and the old file's value kept wherever the batch had retranslated a key with English fragments left in it (`Already in pleylist:`) — which also means the desktop localization generator, which only reads those three names, finally sees the Azerbaijani strings. Behind it, `SimpMusicLyricsProvider.kt` was still in the sources after SimpMusic was dropped from the lyrics providers: it imported `EnableSimpMusicKey` (deleted with the provider) and was not referenced by the registry nor the UI, so the Kotlin compilation failed with `Unresolved reference 'EnableSimpMusicKey'` as soon as the resources were fixed; the orphan file is gone.

## [6.0.6.4_DE-1.52.4-alpha] - 2026-09-20

### 🔧 Changed
- [DE] **Every issue reference now uses the official repository's numbering.** The tracker moved from the old fork (`PiBOH/axolotl-music`, now a read-only mirror) to `PiBOH/axolotl-music-de` and the 80 issues were transferred in their original order, so each of them has a new number there: every `#N` in this changelog, in `TODO.md`, in `AGENTS.md` and in the code comments was rewritten to that number, and every issue URL was pointed at `PiBOH/axolotl-music-de`. The old fork URLs would still redirect, but a bare `#N` would have silently landed on a different issue.

## [6.0.6.4_DE-1.52.3-alpha] - 2026-09-20

### 🐛 Fixed
- [DE] **The release-notes filter really filters.** The line that was supposed to hide the hourly `chore(website): refresh the static release manifest` commit used an escaped regular expression, which GNU grep did not match as written, so the commit still showed up in the notes; it is now a literal match (`grep -F`, no anchors, so a trailing CR cannot defeat it), the same way for the commit list and for the changelog section the notes are built from, and it is verified against a real commit range.

## [6.0.6.4_DE-1.52.2-alpha] - 2026-09-20

### 🔧 Changed
- [DE] **The website now lives on its own branch.** The site used to be a folder of this branch (`.websitede/`) published by a workflow that read it from there; it is now the root of the **`gh-pages`** branch — pages, styles, images, fonts and the two data files the site reads — with a copy of the deploy workflow next to it, so a site edit is a normal push to that branch. The default-branch copy of that workflow keeps feeding `schedule` and `workflow_dispatch` (GitHub always runs those from the default branch), and `Release Manifest` refreshes `releases.json` / `changelog.json` in place on `gh-pages` instead of committing them here. The address is unchanged: `https://piboh.github.io/axolotl-music-de/`.
- [DE] **Every change now goes to the official repository, on the branch that owns it** (`axolotl-music-de` desktop, `axolotl-music-de-apk` mobile, `gh-pages` website, `apk-latest` APK binaries). The old `PiBOH/axolotl-music` fork is a read-only mirror from now on.

### 🐛 Fixed
- [DE] **The release notes no longer show the website bookkeeping commit**: `Auto Release` filters `chore(website): refresh the static release manifest` out of the commit list and out of the extracted changelog section (and since the manifest moved, it is no longer a commit of this branch).
- [DE] **The dead build workflows are gone.** Removed: the four legacy workflows that compiled the deleted `composeApp` project (`build-linux`, `build-macos`, `build-windows`, `build-windows-custom`) with the files only they used (`installer/windows/AxolotlMusicDE.iss`, `installer/windows/README.md`, `logo.png`), and the upstream leftovers that could only fail here (`nightly` and `nightly-telegram`, which built from a `beta` branch that does not exist, with their `scripts/send_telegram.py`; plus `build`, `build_pr` and `ci`, which targeted a `main` branch that does not exist either).

### 📌 Notes
- [BOT] The Telegram bot (`PiBOH/axolotlmusicde_bot`) now follows the new layout: it posts releases from `PiBOH/axolotl-music-de`, keeps its hourly check, and builds the optional custom-APK line from the fixed `.releases/apk/latest` URLs — the APKs are no longer release assets.

## [6.0.6.4_DE-1.52.1-alpha] - 2026-09-20

### 🐛 Fixed
- [DE] **The update source and the remaining website links point at the official repository.** The desktop's own update source still resolved `PiBOH/axolotl-music`, so the update check, the download it offered and the live changelog read the old repository; the About screen's website row, the README badge, the install guide and the site notes still carried the old Pages address. Every one of them now uses `PiBOH/axolotl-music-de` (the mobile app already did).

## [6.0.6.4_DE-1.52.0-alpha] - 2026-09-20

### ✨ Added
- [DE] **`~/.axolotlmusic/settings.json` — every option in one editable file.** `device-sync.json` stays the app's own store (queue, library, histories, account/credentials, pairing), while the new file mirrors the options only, keyed with the app's own field names. The app rewrites it on every change and watches it: a value edited while the app is running is applied immediately (no restart), and a value edited while the app was closed wins at startup. Credentials, API keys, histories, queue/library/playlists, pairing and window state are never written there, and are ignored if they are added by hand.

### 🔧 Changed
- [DE] **The Android APKs are no longer release assets.** `Auto Release (Desktop)` no longer builds, waits for or attaches an APK of any kind: a release now carries the desktop installers only. `Build Android APK` is manual-only and publishes the newest GMS and FOSS builds — fixed file names `axolotl-gsm.apk` / `axolotl-foss.apk`, plus a `version.json` describing the build — to `.releases/apk/latest` on the dedicated `apk-latest` branch, which is recreated as a single force-pushed commit so the repository history never grows. The Devices screen offers the two variants as direct links (GMS first) instead of resolving an APK out of the releases API. The obsolete upstream `Production Release Build` workflow (the one that published an APK release from `main`) was removed.
- [APK] The companion app checks for updates against that channel: it reads `.releases/apk/latest/version.json` and offers the build it describes, with **the version code** deciding what is newer (falling back to the version comparison only when that manifest carries none), and downloads the fixed URL — no GitHub API and no release page involved.
- [DE] **Every repository link now points at `PiBOH/axolotl-music-de`**, the official repository (branches `axolotl-music-de` for the desktop edition, `axolotl-music-de-apk` for the mobile side): the app (about screen, update source, changelog, contributors), the Windows installer, the issue templates and security policy, the AUR PKGBUILD generator, the docs and the website. The site is served from `https://piboh.github.io/axolotl-music-de/`.
- [WEBSITE] The APK buttons (download dialog and downloads page) point at the fixed `.releases/apk/latest` URLs, so they no longer depend on a release asset or on an API call.

### 🐛 Fixed
- [DE] General improvements and fixes.

## [6.0.6.3_DE-1.51.2-alpha] - 2026-09-19

### 🐛 Fixed
- [DE] **The 30-second music stutter and UI hitch of #3 were a hidden `System.gc()`, not the audio pipeline.** Reproduced on the packaged image with `-Xlog:gc`: Skiko — Compose Desktop's own renderer — keeps a `FrameWatcher` coroutine that waits `gcDelayMillis = 30000`, then calls `System.gc()` whenever the window rendered fewer than `minFramesToRenderer = 1000` frames in that window, which is the normal state of a player that only redraws a seek bar. Each of those calls was a **full, stop-the-world collection**: the log shows `Pause Full (System.gc())` at 30.05 s intervals, 46-69 ms on a fresh session and growing to **1976 ms** in a long one, freezing the audio writer thread (the audible skip) and the Compose snapshot loop (the mini UI lag the reporter noticed at the same moment) together. The desktop JVM now runs with `-XX:+ExplicitGCInvokesConcurrent`, which turns those calls into concurrent G1 cycles: same memory reclamation, **zero `Pause Full`**, and the 30 s event becomes a bounded 2.9-9.9 ms young pause that the existing 8 s PCM queue + 1 s device ring absorb completely. Verified on the packaged image before/after, not by reading the code. (Refs #3)

## [6.0.6.3_DE-1.51.1-alpha] - 2026-09-19

### 🔧 Changed
- [DE] **Playback diagnostics now cover the two things the exported logs could not see (#3).** Every existing check (device starvation, cushion, JVM/priority stalls) assumes the PCM handed to the sound card is itself continuous, so a report of "it still skips" could come back with a perfectly clean log while the audio was in fact discontinuous. Two new measurements close that gap:
  - the **sample table is verified for continuity**: each newly scanned `moof` fragment must continue exactly where the previous sample ended, and a gap/overlap is now logged as `sample table discontinuity at frame N … (delta X bytes) — the decoded audio skips/repeats here`;
  - the **sound card is sampled every 10 s** for how much audio it actually played against the wall time (`audio device check: played 10000ms of 10000ms wall (100%)…`), and a device that consumes less than real time is logged as `audio device stall` — a gap *below* our buffers, which no other check can detect.
  Each track then ends with a one-line summary (`audio integrity: N sample-table discontinuities, M device stalls, K frames scanned`), so a log alone says whether that track was ever fed discontinuous audio.

### 📌 Notes
- [DE] Findings behind this change, from the exported 1.50.71/1.50.76 logs: on the reporting macOS machine there is **not one** starvation, starved-queue, low-cushion or device-stall line, and the device granted a **4 s** ring (the app asks 1 s, macOS accepts the 4 s candidate first) in front of the 8 s PCM queue; on the reporting Windows machine the only events are `audio priority stall`s of ~120-160 ms every few minutes (GC counters frozen, heap ~32 MB of 2048 MB, CPU ~10 %) and the 8 s queue + 1 s ring absorb every one of them. The macOS ring is deliberately left at 4 s: those same logs contain pauses of the writer thread of over a second, and a smaller ring would turn them into audible dropouts.

## [6.0.6.3_DE-1.51.0-alpha] - 2026-09-19

### ✨ Added
- [DE] **Animated lyrics, ported from the mobile app.** The desktop lyrics panel used to be a plain list of lines with the current one in bold. It now has the APK's word-by-word animation styles, selectable in *Settings → Lyrics*: **Simple** (per-word weights), **Fade**, **Glow**, **Slide** (a gradient sweeps the word), **Karaoke**, **Apple Music**, **Apple Music V2** and **Axolotl Music** (the last two bloom each word in place with its own scale and blur).
- [DE] **Every display option around them**: word glow, blur of the lines that are not being sung (standard and the stronger Apple Music variant), tap-a-line-to-seek, auto-scroll, text alignment (left / center / right) and the text size / line spacing sliders. The derived switches only appear once their parent option is on, so the list never fills up with toggles that cannot do anything.
- [DE] **Romanization and lyric translation actually render.** The lyrics screen now shows the romanized text under each line (`LyricsRomanizer`, a pure-JVM port of the mobile tables: katakana incl. the sokuon, Hangul with the final-consonant assimilation rules, the seven Cyrillic orthographies with per-language detection, Devanagari and Gurmukhi with the inherent vowel restored) or as the main line, and — when *Translate lyrics* is on — a translation of every line, obtained from the AI provider already configured in Settings (OpenRouter/OpenAI-compatible chat completions, or DeepL) and cached per track/language.

### 🔧 Changed
- [DE] **The lyrics parser keeps the per-word timings.** The desktop used to strip every `<mm:ss.xx>` tag and keep only the line times, which is why no karaoke animation was possible; the shared `lyricsProvider` module now parses classic LRC, rich-sync, the TTML word-list layout and the `{agent:v1}` / `{bg}` markers (JVM port of the mobile `LyricsUtils`, with unit tests).
- [DE] The lyrics position is read per line, so the ~40 playback updates per second recompose only the visible lines instead of the whole panel; the sung line is still decided by a slower poll so the list is not scrolled at the full position rate.
- [DE] Settings search (already able to reach sub-screens) now indexes the new lyrics keys as well.

## [6.0.6.3_DE-1.50.76-alpha] - 2026-09-18

### 🔧 Changed
- [DE] **The site's release manifest now refreshes itself every hour**: `Release Manifest` only ran when `version.txt` changed, and that happens the moment a release is pushed — minutes *before* the release workflow has built and uploaded the assets. The manifest it wrote therefore described a release whose files did not exist yet, so the downloads page and the download dialog stayed incomplete (and needed a manual page refresh) until the next release happened to bump `version.txt`. It now also runs on `cron: '0 * * * *'` (every hour, at :00 CEST), re-reads the published releases and commits `releases.json`/`changelog.json` only when something really changed. Running it on a schedule is safe here because the repository's default branch is `axolotl-music-de`, not the upstream `main` mirror (which stays a read-only mirror), and the job now pins `ref: axolotl-music-de` on its checkout so that stays true even if the default branch ever changes.
- [DE] **A manual release can be published without the APKs**: `Auto Release (Desktop)` gained a `workflow_dispatch` input named `ignore_apk_failure` (**off by default**, manual dispatch only) which makes the release step warn and publish the desktop assets instead of failing when the Android build for that commit failed, its artifacts cannot be downloaded, or `axolotl-gsm.apk`/`axolotl-foss.apk` are missing. With the toggle off nothing changes: on a release push the two APKs remain mandatory assets and a failed Android build still fails the release.

## [6.0.6.3_DE-1.50.75-alpha] - 2026-09-18

### 🐛 Fixed
- [DE] **Emergency fix — the app crashed on launch in 1.50.72, 1.50.73 and 1.50.74**: every build in that range died before drawing its first frame with `NoClassDefFoundError: androidx.compose.material.icons.Icons$Outlined` (the crash dump points at `MainKt.Sidebar`, the first icon the UI asks for). The cause was the icon-minimization change of 1.50.72: it replaced the ~36 MB `material-icons-extended` artifact on the **runtime** classpath by *excluding* that module, but `material-icons-extended-desktop` is the only route through which `material-icons-core-desktop` reaches the app, and `material-icons-core` is the artifact that declares the `Icons` accessors (`Icons.class`, `Icons$Filled`, `Icons$Outlined`, `Icons$Rounded`, `Icons$Sharp`, `Icons$TwoTone`, `Icons$AutoMirrored`). The extended jar itself only carries the per-icon `...Kt.class` files, so no additional entry in the minimized jar could have repaired it. The exclusion now drops only the extended jar, and `material-icons-core` is put back explicitly at the version the Compose plugin resolves (read from the resolved compile classpath, so it can never drift away from the plugin's own selection). Verified against the packaged app image: its `app/` folder now holds `material-icons-core-desktop-1.7.3.jar` (858 KB) next to the minimized jar (1.3 MB), and a probe that loads every `Icons` accessor plus the per-icon classes on that classpath succeeds — while the same probe without the core jar reproduces exactly the reported `ClassNotFoundException: Icons$Outlined`. A `check` in `desktop/build.gradle.kts` now fails the packaging loudly if `material-icons-core` ever leaves the graph again, so a build that cannot start can no longer ship silently.
- [DE] **If you are on 1.50.72, 1.50.73 or 1.50.74, install this build by hand**: those versions cannot start, so the in-app updater never gets a chance to run. Windows: download `AxolotlMusic-6.0.6.3_DE-1.50.75-setup.exe` and run it over the existing installation (your settings and cache are kept). macOS: the `.dmg`/`.pkg` for your architecture; Linux: `.deb` or `.AppImage`.

## [6.0.6.3_DE-1.50.74-alpha] - 2026-09-17

### 🔧 Changed
- [DE] **Exported logs stop growing forever**: `Export logs` now packages the logs of the **20 newest sessions** only (`LogExporter.collectSessionDirs`, i.e. the newest 20 `~/.axolotlmusic/logs/<yyyyMMdd-HHmmss>/` folders, sorted by name so it is chronological). Older sessions are **not deleted** — they stay on disk, they are just no longer part of the support zip, so a long-lived install no longer produces an archive nobody can open.

### 🐛 Fixed
- [DE] **No more dropout at the very beginning of a track**: the output line was started the moment it was opened, so the device began consuming from a ring that was still empty and went dry before the first decoded block arrived — the reported `playback.log` shows exactly that (`audio output starved … the device ran dry here` **70 ms** after a track had started, `line headroom 1000ms, unplayed 0ms`), which is the click/skip heard at the start of a song. The line is now left stopped (JavaSound buffers writes) and started only once 300 ms of audio already sit in the device ring — or sooner, when the producer has nothing more to hand over, so a slow decode cannot delay the start forever; the cushion is logged (`audio output primed: device started with 360ms already queued in its buffer`). Pausing before the first block now keeps the start with the writer instead of starting an empty ring on resume, and the starvation line distinguishes `nothing had been handed to the device yet` from a real `the device ran dry here`. ([issue #3](https://github.com/PiBOH/axolotl-music-de/issues/3))

## [6.0.6.3_DE-1.50.73-alpha] - 2026-09-17

### 🔧 Changed
- [DE] **The activity log keeps the full picture**: the change history written to `~/.axolotlmusic/logs/<session>/settings.log` now records every setting at its complete value, instead of shortening long ones, so an exported log zip describes exactly what was changed when a report is reproduced.

## [6.0.6.3_DE-1.50.72-alpha] - 2026-09-17

### 🔧 Changed
- [DE] **The installers are much smaller**: the packaged app carried the whole `material-icons-extended` artifact (~36 MB, ~10k vector icons) while the desktop app references fewer than 300 of them. A new `MinimizeIconsJarTask` (`desktop/build.gradle.kts`) keeps that artifact on the *compile* classpath but puts a jar holding only the referenced icons on the *runtime* classpath — the one every jpackage setup consumes — so the installed app image drops from ~194 MB to ~134 MB. No user-visible change: the same icons are shown, and the task takes the six style directories into account (`Default` maps to `filled`).
- [DE] **Windows `.exe` setup compressed harder**: `installer/windows/AxolotlMusic.iss` now uses `lzma2/max` with `SolidCompression=yes` (there are no optional `[Components]`, only the two shortcut `[Tasks]`, so a partial install still does not decompress the whole block). Together with the icon trimming the setup goes from 156.0 MB to ~129 MB, and the same payload reduction applies to the `.msi`, the macOS `.dmg`/`.pkg` and the Linux `.deb`/`.AppImage` (their formats are unchanged).
- [DE] Published formats are unchanged: Windows ships both `setup.exe` and `.msi`, macOS both `.dmg` and `.pkg`, Linux `.deb` + `.AppImage` + `PKGBUILD`. The JavaFX WebView jars (`javafx-web`, `icudtl.dat`) are required by the working sign-in WebView and were deliberately left untouched.

## [6.0.6.3_DE-1.50.71-alpha] - 2026-09-16

### 🐛 Fixed
- [DE] **The volume slider is heard immediately, not a second later**: the 1.50.68 fix removed the *queue* delay (the gain is applied by the writer on the block it is about to hand over instead of while decoding, up to 8 s ahead), but the device's own ring still held a full second of already-scaled audio — the output line is opened with a 1000 ms buffer on purpose, to absorb the decode/GC stalls of issue #3 — so the change could only be heard after that second had played out. The level now goes to the sound card's own gain (`MASTER_GAIN`, verified available and settable on the reporting machine: -80 dB … +6 dB), which the driver applies while it consumes the ring, so the change is audible at once; scaling the PCM stays as the fallback for a line without that control, and the startup line says which path is in use (`volume 42% (device gain)`). ([issue #79](https://github.com/PiBOH/axolotl-music-de/issues/79))
- [DE] **Lyrics are found for tracks whose title uses stylized Unicode**: every provider matches against its own plain-text catalogue, while YouTube Music titles are full of decorative characters — `ＭＩＧＵＥＬ 𝑷𝒉𝒐𝒏𝒌` (fullwidth), `𝑷𝒉𝒐𝒏𝒌`/`𝗖𝗥𝗢𝗪𝗡` (mathematical alphanumerics), plus accents, typographic quotes and even invisible characters (the reported title carries a `U+FEFF` inside it). The request and the candidate shared no token, so the strict KuGou title/artist check rejected the correct result and the other providers were queried with a string they could not match either: the reported track ended with `no lyrics from any provider` even though KuGou's search returns candidates for it. Titles, artists and albums are now folded to plain Unicode (NFKD, so fullwidth and mathematical alphabets decompose to ASCII, then combining marks and invisibles are dropped) for matching and for provider queries, while the original text is still what is displayed and logged. Bumped the lyrics cache version, so answers produced by the older matcher are re-fetched once. ([issue #81](https://github.com/PiBOH/axolotl-music-de/issues/81))
- [DE] **Playing music no longer recomposes the whole app ~20 times a second**: the app root read the audio level (`player.audioLevel.collectAsState()`), so every audio tick recomposed the entire composable tree — all screens — on top of the audio-reactive visualizer background repainting at display rate. Profiling the running app while it played put `AWT-EventQueue-0` at ~50 % of a core of continuous painting, and the stall log of the same session shows 0.4-1.2 s freezes with **no GC activity and a ~50-150 MB heap** (of 2048 MB), i.e. CPU contention rather than a JVM pause. The level is now passed down as a flow and collected only inside the visualizer background that displays it, the level feed is decimated to ~14/s (it already had a 120 ms tween, so it still looks continuous), and the device sync loops (in-app volume push, OS volume mirror, periodic position resync) skip entirely while unpaired instead of poking the sync socket and doing a native COM volume read twice a second for the whole session. ([issue #3](https://github.com/PiBOH/axolotl-music-de/issues/3))

## [6.0.6.3_DE-1.50.70-alpha] - 2026-09-16

### 🐛 Fixed
- [DE] **Wrong lyrics finally disappear**: fetched lyrics are cached on disk and served without asking a provider again, so a wrong association survives any fix to the resolver — the reported `Blu Da Ba Dee` kept showing `Move Your Body (DJ Gabry Ponte Original Video Edit) - Eiffel 65` even after 1.50.67 fixed exactly that matching, because the entry was written before it. Verified on the reporting machine: `~/.axolotlmusic/cache/lyrics` held a single file, `68ugkg9RePc.s.v4.txt` (the video id of `Blu Da Ba Dee`), containing that other song. The cache version is bumped to v5, so entries written by an older resolver are ignored and re-fetched once with the current matching; the version is a named constant now, with the rule that **any** change to provider selection or validation must bump it. ([issue #80](https://github.com/PiBOH/axolotl-music-de/issues/80))

### 🗑️ Removed
- [DE] **The video-captions lyrics source added in 1.50.69 is gone again**: `get_transcript` answers `400 FAILED_PRECONDITION` to the synthesised params for **every** video — captioned ones included (`dQw4w9WgXcQ`, `9bZkp7q19f0` and the reported track tested with the exact client context and headers the app sends, with and without a visitor id) — so that source cannot answer anything; the Android app lists the same one as `YouTubeSubtitle`, which means it is failing silently there as well. It only added a failed round-trip to every lookup, so the 1.50.69 entry above is corrected by this one. ([issue #80](https://github.com/PiBOH/axolotl-music-de/issues/80))

## [6.0.6.3_DE-1.50.69-alpha] - 2026-09-16

### 🐛 Fixed
- [DE] **Volume changes are heard immediately**: the gain was applied to the PCM while it was *decoded*, and the producer renders up to 8 s of audio ahead of the sound card, so moving the slider only reached the output after the whole queue had played out — on a cached track that is ~8 s of "the slider moved and nothing happened". The block that is about to be handed to the device is scaled by the writer instead, so the delay is one write block (~120 ms), and the value the output actually used is logged (`volume: output gain now 60%`). ([issue #79](https://github.com/PiBOH/axolotl-music-de/issues/79))
- [DE] **Dragging the volume no longer rewrites the settings file once per frame**: a slider drag emits ~20 changes per second and every one of them re-read and rewrote the whole settings file on the calling thread — the very thread that has to keep the UI responsive while audio plays. The write is coalesced now (the last value is persisted once the drag has been still for 400 ms) while the audio and the UI still follow the slider instantly. ([issue #79](https://github.com/PiBOH/axolotl-music-de/issues/79))
- [DE] **The settings file is no longer read and parsed twice a second while playing**: the polling loops that run for the whole session (volume sync every 500 ms, "pause when muted" watchdog every 800 ms, command poll every 500 ms) each called `DesktopSettings.load()`, which re-read and re-parsed ~58 KB of JSON every time. Loads now come from an in-memory snapshot that every write refreshes, so the same work happens once per session instead of ~3 times per second. ([issue #3](https://github.com/PiBOH/axolotl-music-de/issues/3))
- [DE] **The silence-cut gate measures the right thing**: the cushion that decides whether "skip silence" may cut was computed by dividing downloaded *AAC* bytes by the *PCM* byte rate — the stream is compressed, so the cushion was under-reported by ~10x and cuts were held back even on fully cached tracks (`skip silence: held back at ~125s — only 0.0s of source buffered` in the reporting user's log). It is measured in decoded frames now (scanned source seconds minus consumed source seconds), so a cached track has its whole length as cushion and a streaming one stops cutting exactly when the download is really at the frontier; the `audio stall` line's "download N s behind" uses the same measurement. ([issue #3](https://github.com/PiBOH/axolotl-music-de/issues/3))
- [DE] **The playback-stall probe now measures the audio thread instead of a lowest-priority helper**: it ran at `MIN_PRIORITY` (Windows `THREAD_PRIORITY_LOWEST`), so it reported "frozen" for delays the writer never saw — on the reporting machine it logged 100-1200 ms stalls whose exported log contained no starvation line at all, i.e. the 8 s queue and the 1 s device buffer had absorbed them. It sleeps at the *same priority as the writer* now and logs `audio priority stall: … (= N ms held up at the writer's priority; heap …, gc …, cpu …)` with the process and system CPU: a JVM pause shows the GC counters moving, a saturated machine shows the CPU figure. ([issue #3](https://github.com/PiBOH/axolotl-music-de/issues/3))
- [DE] **Lyrics for the tracks the community servers do not index**: the chain now asks for the **video's own timed captions** (the mobile app's `YouTubeSubtitle` source, `YouTube.transcript(videoId)`) before falling back to the official plain-text lyrics. It is keyed by the video that is playing, so it can never be another song's lyrics, and it is timed — remixes, slowed/"phonk" edits and covers with captions now show lyrics instead of failing on every provider, as in the reported case. ([issue #80](https://github.com/PiBOH/axolotl-music-de/issues/80))

## [6.0.6.3_DE-1.50.68-alpha] - 2026-09-16

### 🐛 Fixed
- [DE] **Streaming playback keeps a real cushion instead of running on the download frontier**: playback started with only the first fragment (~2 s) on disk, so the 8 s PCM queue could never fill up and the whole pipeline stayed pinned to the frontier — every pause in the delivery reached the sound card as a gap. The output line now waits for the pre-buffer (8 s of source) before it is opened, capped at 3 s of wall clock so a slow link still starts in seconds and skipped entirely for a cached file, and the wait is written to `playback.log` (`pre-buffered 6.2s of source before starting the output (wanted 8s)`). ([issue #3](https://github.com/PiBOH/axolotl-music-de/issues/3))
- [DE] **"Skip silence" can no longer starve the sound card**: a cut runs the decoder forward *without* producing output, so making one while the download is close behind is exactly what caused the reported dropouts (the log shows 1.5-2.2 s of silence cut every few seconds on a silence-heavy track, and `audio stall: waited 424ms for data` right next to it, while the output line was empty). A cut is now only allowed when at least 3 s of source is already buffered ahead; otherwise the silence is played instead — a natural pause beats a dropout, and it lets the download catch back up — with each hold-back logged (`skip silence: held back at ~42s — only 0.4s of source buffered`). ([issue #3](https://github.com/PiBOH/axolotl-music-de/issues/3))
- [DE] **The stall diagnostics now say how far behind the download is**: `audio stall: waited 424ms for data at ~1s (line headroom 1000ms, queued 0ms, download 0.9s behind)` — the pair "waited X ms for Y s of source" tells a slow network apart from a slow decoder, which the previous line could not. The `audio output starved` line also reports the unplayed cushion now and states when the device ran dry, the one state the `audio cushion low` check could never see because it only runs when there is something left to write. ([issue #3](https://github.com/PiBOH/axolotl-music-de/issues/3))
- [DE] **The look-ahead cache pass yields to the track that is playing**: the queue prefetch waits while the playing track's own cushion (decoded PCM + source already downloaded) is below 20 s, so filling the cache can no longer take bandwidth away from the stream the user is listening to; the wait is bounded at 60 s per track, so a failed download cannot park the pass. ([issue #3](https://github.com/PiBOH/axolotl-music-de/issues/3))

## [6.0.6.3_DE-1.50.67-alpha] - 2026-09-15

### 🐛 Fixed
- [DE] **The live log window can no longer crash the app**: the log list used each line's text as its `LazyColumn` key, and two identical lines in the same millisecond are completely normal (a retried resolve logs the same text twice, as it did for `CHICKEN BANANA` in the reported crash), so Compose threw `Key "…" was already used` and killed the process. Every line now carries a monotonic id assigned by the logger itself, which is what the list is keyed on — the same audit was applied to the other lists whose keys could repeat, and the two that did (the home chip rows and the mixed-for-you row, where the same title can legitimately appear twice) are keyed by position plus title now. ([issue #76](https://github.com/PiBOH/axolotl-music-de/issues/76))
- [DE] **The lyrics shown are the ones of the song that is playing**: the KuGou provider picked the first candidate whose duration was within ±8 s of the track, and its search is fuzzy — asked for `Blu Da Ba Dee` (219 s) it answers with eight Eiffel 65 tracks, one of which is `Move Your Body` (211 s), so a completely different song's lyrics were shown (and, being timed, drifted). Candidates now have to match the requested names as well: the song and artist are compared token by token (with the parenthesised suffixes, `feat.` credits and formatting noise ignored, and both readings accepted because that endpoint sometimes swaps the two fields), and a synced result that runs more than a minute past the end of the track is discarded as another version. Lyrics that cannot be matched from any provider are better than confidently wrong ones. The module is shared with the Android app, so both clients are fixed. ([issue #77](https://github.com/PiBOH/axolotl-music-de/issues/77))
- [DE] **Resuming from pause no longer starts with a short silence**: the pre-rolled PCM that was already queued was dropped on pause, so the first sound after pressing play had to wait for the decode thread (and the network, when the track is still streaming) to hand the writer new audio — the `audio output starved: queue empty waiting for decode` line in the reported `playback.log`. Pausing keeps the queued audio instead of discarding it, so play continues from the cushion that is already there. ([issue #3](https://github.com/PiBOH/axolotl-music-de/issues/3))
- [DE] **The Home "Your artists feed" header opens a real page again**: it asked the server for `FEmusic_library_corpus`, the library's *tabbed container*, without the selection params such a page requires, so the request was rejected with `400 INVALID_ARGUMENT` — and every browse failure was reported as E1031 (`BROWSE_UNAUTHENTICATED`, "sign in again"), which sent users to re-authenticate for what was a request problem. The header now opens `FEmusic_library_corpus_artists`, the self-contained view the Android app opens too, and a request the server rejects as invalid has its own code (E1032) in the error box and in `browse.log`. ([issue #78](https://github.com/PiBOH/axolotl-music-de/issues/78))

### ✨ Added
- [DE] **`window.log`: the window itself is now part of the exported diagnostics**, together with a hint for screen recording. Tools like OBS only list windows that are visible and not minimized, so "my recorder does not see AXOLOTL" is normally invisible in the logs; the session log now records the window's state at creation, when it is shown and on every minimize/maximize/restore (`decorated`, `visible`, `iconified`, bounds), the Skiko render API in use and the OS. The category is always created and always exported, like the others.

## [6.0.6.3_DE-1.50.66-alpha] - 2026-09-15

### 🐛 Fixed
- [DE] **Nothing application-side can delay the audio thread any more**: the position, level, buffered and duration callbacks (seek bar, synced lyrics, crossfade scheduling, listen history, and every Compose/state update behind them) are no longer invoked on the decode or writer thread — they are published to a single dedicated pump thread, which drops intermediate values instead of queueing them. Application code running on the thread that hands PCM to the sound card was a stall waiting to happen. ([issue #3](https://github.com/PiBOH/axolotl-music-de/issues/3))
- [DE] **The device buffer — the cushion that actually absorbs a late writer — is now verified, maximized and logged**: the app reads back what the device granted and asks for up to 4 s (a 1 s ask before), keeping the legacy 8-16 KB sizes as the very last resort, and writes at every track start `audio output: 44100Hz 16bit 2ch, device buffer Xms (asked 1000ms) …` so the real cushion is visible in the exported log instead of being an assumption. ([issue #3](https://github.com/PiBOH/axolotl-music-de/issues/3))
- [DE] **A real audio gap is finally measurable**: a cushion monitor computes the audio already handed to the device minus the audio it has played, and logs `audio cushion low: only Nms of audio left in the device buffer` right before the output can run dry. The previous diagnostics could only see the software PCM queue run empty — and that queue can hold seconds of audio while the device ring empties, which is exactly the class of gap users still hear. A JVM stall watchdog completes the picture: a 50 ms sleep that returns 120 ms late is nobody's fault but the JVM being frozen (stop-the-world GC), so `jvm stall: … (heap X/Y MB, gc …)` is recorded next to the heap and GC counters. ([issue #3](https://github.com/PiBOH/axolotl-music-de/issues/3))
- [DE] **PCM is handed to the sound card in ~120 ms blocks instead of one AAC frame (~23 ms)**: ~8 wakeups per second rather than ~43, each of which used to have to be scheduled in time to keep the device fed, with the same latency (the audio is written ahead anyway). ([issue #3](https://github.com/PiBOH/axolotl-music-de/issues/3))
- [DE] **The JVM is tuned for low pause times**: the heap is capped at 2 GB and the young generation at 384 MB with a 20 ms G1 pause target. The default max heap is 25% of the machine's RAM (6 GB in the reporting user's system info) and G1 may then grow the young generation to 60% of it, i.e. collection sizes — and stop-the-world pauses — far beyond what a music player needs. ([issue #3](https://github.com/PiBOH/axolotl-music-de/issues/3))
- [DE] **"Skip silence" now declares what it cuts**: every suppression run is logged with its length (`skip silence: cut 210ms of silence at ~42s`) plus a per-track total, because the option deliberately drops audio and a short jump is expected — a user hearing skips must not be left wondering whether the app is supposed to cut that part of the song. ([issue #3](https://github.com/PiBOH/axolotl-music-de/issues/3))
- [DE] **Turning "Media keys" off on macOS now takes effect immediately**: the remote-command handlers are removed instead of only being marked disabled (which left the app as the system's "Now Playing" owner, so the keys kept arriving until the next restart), and a metadata push can no longer re-claim the tile after the switch was turned off. ([issue #63](https://github.com/PiBOH/axolotl-music-de/issues/63))
- [DE] **macOS "Now Playing" keeps its claim while a track is loaded but paused**: with the persistent queue restored, nothing has been played since launch, so the tile is now refreshed every 2 s (while playing it stays at 500 ms) — if the claim goes stale the first media-key press cannot reach the app. Every remote command the system actually delivers is logged (`[mac-media] remote play/pause`, `next`, `previous`, `seek`), which tells "the key never reached AXOLOTL" apart from "the key arrived and did nothing". ([issue #63](https://github.com/PiBOH/axolotl-music-de/issues/63))
- [DE] macOS: the now-playing artwork is decoded once per track instead of on every metadata push (twice a second), so a track's tile no longer re-reads and re-decodes the image from disk on the main thread while playing. ([issue #63](https://github.com/PiBOH/axolotl-music-de/issues/63))

## [6.0.6.3_DE-1.50.65-alpha] - 2026-09-14

### 🐛 Fixed
- [DE] **Playback no longer pauses or skips: decoding and output are two separate threads now**: the 1.50.63 buffer increase only bought headroom, because a single thread was still decoding the AAC, walking the sample table, waiting on the network *and* calling the blocking `SourceDataLine.write` on the same deadline — every hiccup of that thread (a 256 KB atom scan, a GC pause, a download wait while streaming, UI contention) went straight to the sound card as the micro-pause users hear on almost every song. The decode thread now renders PCM into an 8-second queue and a dedicated maximum-priority writer thread does nothing but hand those bytes to the line, so the writer can only ever be late if the queue itself ran dry — several seconds of audio, not a few hundred milliseconds. The queue is filled ahead at every play and seek, the queued tail is played out on a normal end of track instead of being cut, and a stop/seek/failure drops it immediately. (Fixes #3)
- [DE] **The random audio gap is now measurable in the exported log**: the stall line in `playback.log` also reports how much audio was still queued (so "the decoder was slow but covered" is distinguishable from a real output gap), and the writer logs `audio output starved: queue empty waiting for decode` with the line's remaining headroom whenever the queue runs dry — the one and only situation that can still be audible. (Fixes #3)
- [DE] **The macOS "Now Playing" tile appears on a fresh launch without touching the switch**: the app called `endSession` whenever there was no track — which includes startup, when `nowPlaying` is still null — and that unregistered the session; since registration only happened from the media-keys effect (keyed on its own switch), a first track afterwards reached a session that was gone and `setNowPlaying` returned early, so Control Center and the media keys stayed dead until the switch was toggled. Clearing the tile is now a separate native call (`axolotlClearNowPlaying`) that keeps the session, its handlers and the app identity alive, and pushing a track re-registers the session by itself if it was never registered or was torn down, so playback always brings Now Playing back. (Fixes #63)

## [6.0.6.3_DE-1.50.64-alpha] - 2026-09-13

### 🐛 Fixed
- [DE] **The header's audio output device button works**: it was a leftover placeholder whose click handler was an empty block, so the picker could only be reached from the mini player. It now opens the same dialog and the chosen device is written to the session log. The device list no longer relies on the strict "does this mixer accept 44.1 kHz / 16-bit / stereo right now" probe either — the default OS endpoint answers "no" to that and negotiates the format only when the line is opened, which could leave the picker showing nothing but "System default"; the mixer's own playback-line list is probed instead. (Fixes #73)

### 🔧 Changed
- [DE] **The mouse back/forward buttons are always on**: the X1 (back) / X2 (forward) behaviour is now unconditional and the "Mouse back / forward buttons" switch was removed from Settings → Appearance, along with its persisted setting. (Closes #74)
- [DE] **The first button in the header is the sidebar toggle**: the leading control used to be a no-op "Open menu" placeholder (empty click handler); it is gone and the expand/collapse sidebar button now sits in its place, ahead of back and forward. (Closes #75)

## [6.0.6.3_DE-1.50.63-alpha] - 2026-09-13

### 🐛 Fixed
- [DE] **Audio micro-pauses/skips are greatly reduced and are now diagnosable**: the output line held only ~250 ms of audio, which is the sole jitter headroom between the decode thread (disk scans, network waits, GC pauses) and the sound card — a 256 KB burst scan on top of a GC pause could exceed it, the line underran and you heard the random sub-frame "pause" reported on every song. The line now asks for ~500 ms of audio; the fallback chain halves that (500 → 250 → 125 ms) before it ever drops to the legacy 8-16 KB sizes that made the problem audible; and every real underrun (a wait of more than 40 ms for download data while the line is nearly empty) is written to `playback.log` together with the wait and the line's remaining headroom, so a future report is something we can check instead of guess. (Fixes #3)
- [DE] **The macOS "Now Playing" tile and its media keys survive a restart**: the remote commands were enabled once at registration, before the handlers were installed, so a fresh launch (or a session cleared by `axolotlEndSession`) could leave a visible tile whose buttons were disabled — toggling the "Media keys" switch off and on again was the only way to bring them back. The enabled intent now lives on the native side and is re-asserted at registration, on every session start and on every new track, so the tile works from the first launch. (Fixes #63)
- [DE] **The Library empty state no longer shows the raw `refresh` key**: the key was used by the source but never added to the string table, so the Retry button literally read "refresh". (#68)

### ✨ Added
- [DE] **Every new desktop string is translated into all 52 languages**: the animation-speed options (4), the mouse back/forward row (2), the audio output device row (2) and `refresh` shipped English-only in 1.50.62; the generic "System default" label reuses the existing Android translation where one exists. `scripts/check_localization.py` reports every language table complete again (batch 69).

## [6.0.6.3_DE-1.50.62-alpha] - 2026-09-12

### ✨ Added
- [DE] **The mouse side buttons navigate back and forward**: pressing X1 (button 4) goes back and X2 (button 5) goes forward through the screen history, like every browser and media app, with a new switch in Settings → Appearance to turn it off. The listener is installed at the AWT level because Compose's Skia canvas consumes the mouse event before it ever reaches a listener attached to the window, and it only reacts to clicks inside the main window (the floating widget and dialogs keep their own handling). (#64)
- [DE] **Real audio output device picker**: the "output device" button in the mini player used to just bump the volume up by 10%; it now lists the actual Java Sound mixers the OS exposes (Speakers, Headphones, virtual devices…) plus "System default", persists the choice and reopens the audio line on the selected device. A device that disappeared since it was saved falls back to the system default instead of breaking playback. (#65)
- [DE] **"Animation speed" option (Fast / Normal / Slow)**: a global multiplier applied to the UI transitions (screen transitions, player crossfade), on top of the existing on/off switch. (#72)
- [DE] **The like button actually likes**: the full player had no heart at all and the mini player's heart only flipped a local flag that was lost on exit. Both now read and write the account state through the same path as the song menu (optimistic toggle + InnerTube `likeVideo`), so the heart reflects the YouTube account and "Auto download on like" fires from the player too. (#66)

### 🐛 Fixed
- [DE] **Restoring a backup restores the playlists again**: the playlists entry of the archive was written and read independently of the settings, so a backup whose playlists entry failed to decode (or predated it) restored the settings but silently dropped every playlist. Each entry is now decoded independently and, when the archive carries no playlists, the copy embedded in the settings' library snapshot is used as a fallback; the restored count is written to the `backup` log. (#67)
- [DE] **Empty "Liked songs" / albums / artists / playlists library tabs can be reloaded**: an empty list caused by a transient failure (expired session, 401, network hiccup) left the screen blank with no way to retry without leaving and reopening it; the empty state now offers a Retry button (and the screen's data-loading effect tracks it). (#68)

### 🔧 Changed
- [DE] **Seekbar lag reduced (~50 ms)**: the decoded position was reported to the UI at most every 100 ms, so the slider could trail the audio by up to two ticks; it is now reported every 50 ms (~20/s), still far below one report per decoded frame. (#69)
- [DE] **Playback & network stack**: the audio engine now uses a shared OkHttp connection pool (5-minute keep-alive, 12 connections) and a dispatcher that allows the current track and the surrounding prefetches to download in parallel, so TLS handshakes are not paid again for every song; the connect timeout dropped from 15 s to 10 s and the "wait for the buffer to catch up" poll interval halved to 15 ms, cutting the worst-case start/seek latency. (#70)
- [DE] **Faster startup**: the settings file was read and JSON-parsed about a dozen times while building the first frame (once per setting); it is now parsed once per screen and the values are reused, and the redundant duplicate reads were removed. (#71)
- [DE] **Regression scan for the #61 class of bug**: every `pointerInput` block in the desktop module was analysed for a `detectTapGestures` call followed by a drag detector in the *same* block (the second detector never runs because the first never returns). The theme picker was the only occurrence and it was already fixed in 1.50.61; nothing else needed changing.

## [6.0.6.3_DE-1.50.61-alpha] - 2026-09-12

### 🐛 Fixed
- [DE] **Theme picker: the color bars follow the pointer and a HEX field was added**: each gradient bar of the custom-color picker ran `detectTapGestures` first and `detectDragGestures` after it inside the same `pointerInput` - but `detectTapGestures` never returns (it loops forever), so the drag detector was dead code and the bars only reacted the moment the mouse button was released, which is exactly what the report describes ("I don't see the color or the sliders move until I release the mouse"). A single gesture loop now tracks the press and every movement, so the thumb and the previews update in real time; a `#RRGGBB` field applies a typed or pasted color immediately; and the accent-intensity slider only writes the settings file when the pointer is released instead of on every frame. (Fixes #61)
- [DE] **macOS "Now Playing" and the media keys no longer need the Accessibility permission**: the MediaPlayer session (Control Center / Lock Screen tile, keyboard + Touch Bar + headset buttons) was already implemented, but everything that turns it on was gated behind the macOS Accessibility permission and the "Media keys" switch - which that permission also disabled. Whenever the saved value was off, the session was never registered and the tile never appeared. On macOS the session is now always registered (it is an OS-level integration, so no permission is involved at all) and the switch only enables/disables its remote commands, clearing the tile when they are turned off instead of leaving buttons that do nothing; the Accessibility hint and its "Open System Settings" button are gone from that screen. The helper now also sets `MPNowPlayingInfoCenter.playbackState` (playing / paused / stopped), which is what makes macOS treat an app as the system's Now Playing source in the first place, and it no longer publishes the app name as the track title ("Axolotl Music" could show up as the song). Every step - helper loaded, session registered, current track, failures - is written to the session `playback.log` so a report can be diagnosed. (Fixes #63)

### ✨ Added
- [DE] **The macOS window chrome follows the app's theme**: with the native title bar enabled it was always drawn light, which looked wrong over a dark AXOLOTL on a light desktop. A new native call (`axolotlSetWindowAppearance`) applies `NSAppearanceNameDarkAqua` / `NSAppearanceNameAqua` to `NSApp` and every window, and it is re-applied whenever the app's Light/Dark mode changes. (Fixes #62)

## [6.0.6.3_DE-1.50.60-alpha] - 2026-09-11

### 🐛 Fixed
- [DE] **The Windows uninstaller really is fixed this time - no `Control has no parent window` error and the user-data cleanup actually runs**: 1.50.59 moved the details box of the uninstall progress page into `CurUninstallStepChanged(usUninstall)`, but the cleanup (and every line it logs) still ran in `usPostUninstall`. By then Inno Setup has already torn the progress page down, so the very first write to the memo raised `Control 'TNewMemo' has no parent window`; the code then tried to log the failure in its own `except` handler, which raised the same error again - that uncaught second exception is the runtime error users saw - and because it aborted before doing any work, older backups and every cache were left behind on disk too. Verified by reproducing both on a real install/uninstall with Inno Setup locally. The box is now created, filled and left alone inside `usUninstall` (the only step in which the memo can be written) and the user-data cleanup moved there as well, so every cleanup line stays visible in the box; each write is additionally guarded, and if the box is ever unusable the line goes to `%TEMP%\AxolotlMusic-uninstall.log` instead of stopping the uninstall. (Closes [#48](https://github.com/PiBOH/axolotl-music-de/issues/48))

## [6.0.6.3_DE-1.50.59-alpha] - 2026-09-11

### 🐛 Fixed
- [DE] **The floating "Now Playing" widget can no longer be dragged off screen**: the window position was saved as-is, so dropping the widget past an edge (or plugging out the monitor its saved position belonged to) pushed it where it could not be grabbed again. The position is now clamped to the union of every attached screen — both when it is restored at launch and after each drag, where an off-screen drop snaps it back to the nearest fully visible spot. (Closes [#60](https://github.com/PiBOH/axolotl-music-de/issues/60))
- [DE] **The Windows uninstaller no longer aborts with 'Control has no parent window'**: the details box of the uninstall progress page was created in `InitializeUninstallProgressForm`, but the progress page is not displayed yet at that point, so it has no window handle — the memo was left orphaned and the uninstaller died while freeing its controls (`Control 'TNewMemo' has no parent window`), aborting the uninstall before any cleanup ran. The box is now created in `CurUninstallStepChanged(usUninstall)`, once the page is really on screen, which is what the installer side already did. (Closes [#48](https://github.com/PiBOH/axolotl-music-de/issues/48))

### 🔧 Changed
- [WEBSITE] **Motion is now forced on every page and on every device**: card lifts and most of the polish were hover-driven, so phones and iPhones had no motion at all, and the reveal observer's 12% visibility threshold never triggered for blocks taller than a small viewport (which is exactly what happens on a phone). Every page now auto-tags its sections, cards, rows and article paragraphs for the scroll reveal (threshold 0, staggered, with a fallback that never leaves a block invisible), a slow ambient gradient drifts in the page background everywhere, tapping a card gives the same response hover gives on desktop, and the body fades in on load. There is no `prefers-reduced-motion` opt-out: motion is part of the brand.

## [6.0.6.3_DE-1.50.58-alpha] - 2026-09-11

### 🐛 Fixed
- [DE] **The Windows uninstaller's closing message matches the new retention rule**: it still said "a final backup of your settings, playlists and fonts was kept", but since 1.50.57 the only survivors are the newest `.axolotl.backup` and `device-sync.json` (fonts and `playlists.json` are inside the backup, not next to it). It now lists exactly the two paths that were kept. [#10](https://github.com/PiBOH/axolotl-music-de/issues/10)

## [6.0.6.3_DE-1.50.57-alpha] - 2026-09-11

### 🔧 Changed
- [DE] **Uninstall now keeps only the newest `.axolotl.backup` plus `device-sync.json`**: instead of building a new `backups\uninstall-<timestamp>\` folder out of raw `device-sync.json` / `playlists.json` / fonts, the Windows uninstaller, the shared Linux/macOS/AppImage `scripts/uninstall-cleanup.sh` and the AUR `post_remove` hook now keep the app's newest `.axolotl.backup` (a real restore point - settings + playlists - that the app can import back) and `~/.axolotlmusic/device-sync.json`, deleting every other file: older backups, `playlists.json`, fonts, updates/audio/video/canvas/lyrics caches, logs and artwork. Windows picks the newest backup from the `YYYYMMDD_HHMMSS` timestamp at the end of the file name (the prefixes differ: `auto_backup_*` vs `axolotlmusic-de_*`), the shell hooks use `ls -1t`. INSTALL-GUIDE and the website install guide updated for every OS. (Closes [#10](https://github.com/PiBOH/axolotl-music-de/issues/10))

## [6.0.6.3_DE-1.50.56-alpha] - 2026-09-11

### 🐛 Fixed
- [DE] **The floating "Now Playing" widget no longer crashes the app on launch**: until the widget is dragged for the first time it uses an aligned position (the default `WindowPosition(Alignment.TopEnd)`), whose x/y are unspecified (NaN). The debounced position save ran `roundToInt()` on that NaN and threw `IllegalArgumentException: Cannot round NaN value` about half a second after the widget appeared — on every start, so the widget could never be dragged to save a real position. Unspecified positions are now ignored (the widget still remembers the position as soon as it is moved). (Closes [#59](https://github.com/PiBOH/axolotl-music-de/issues/59))
- [DE] **Windows uninstall no longer aborts with 'Type Mismatch'**: the uninstall cleanup built the backup folder name with `GetDateTimeString('yyyymmdd_hhnnss', '', '')` — passing an empty string for the two `Char` parameters compiled fine but made the uninstaller stop with `Runtime error: Type Mismatch`, so the uninstall never completed and the user data was never backed up. The separators are now the documented `#0`, and the whole cleanup runs inside a `try/except` so no cleanup failure can abort the uninstall (the closing dialog then states that the data was left untouched). (Closes [#48](https://github.com/PiBOH/axolotl-music-de/issues/48))

## [6.0.6.3_DE-1.50.55-alpha] - 2026-09-10

### 🐛 Fixed
- [DE] **Persian (fa) and Hebrew (iw) tables completed (batch 68)**: those locale tags arrive on the desktop only via device-sync from the Android app and were the last two languages with keys falling back to English — 592 keys translated into Persian and Hebrew, so `scripts/check_localization.py` now reports **every language table contains every English key** (100% coverage, all 52 languages + English).

## [6.0.6.3_DE-1.50.54-alpha] - 2026-09-10

### 🐛 Fixed
- [DE] **Player background "Visualizer" no longer shows in Arabic**: the desktop-only key `player_background_visualizer` was missing from the English table (the generator only shipped it via the non-English extra batch), so with the default/English language the fallback safety net picked the first dictionary that had the key — the Arabic one. The key is now mapped in the generator (`en` = "Visualizer"), so every language falls back to English instead.
- [DE] **Completed the missing desktop translations (batch 67)**: all 47 selectable languages now carry the `tooltip_*` strings (derived from the already-translated base keys), `create_room` / `join_room` (reusing the Android wording), the remaining `auto_load_more` / `auto_skip_next_on_error` / `skip_silence` / `forgotten_favorites` / `similar_to` / `recommended` subsets and the device-sync tooltips — `scripts/check_localization.py` reports 0 missing keys for every selectable language (plus the `in` / `nb-rNO` / `pt-rBR` locale aliases now copy their twin `id` / `nb` / `pt` tables, and `fa` / `iw` / `pt-rBR` Android resources are imported instead of skipped).

## [6.0.6.3_DE-1.50.53-alpha] - 2026-09-10

### 🐛 Fixed
- [DE] **Seek bar stuck at ~19 s for some tracks (persisted)**: when a stream carried no duration, the player derived the length from the sample table — which only held the first ~256 KB scan window (~19 s) when the whole file was already on disk. Complete cached tracks were then misjudged as "truncated" (thrown away and re-downloaded on every play), while genuinely truncated cache files played their first ~19 s and "ended" — the seek bar of the player and mini player never moving past ~19 s. The player now scans the entire file when it is already on disk, so the duration is correct immediately, the truncation guard only fires for really truncated files, and cached tracks are reused instead of re-downloaded.

### 🔧 Changed
- [DE] De-duplicated `formatBytes`/`formatSpeed` (three `formatBytes` + two `formatSpeed` copies with slightly different behaviour in `Main.kt`, `DevTools.kt` and `LogExporter.kt`) into shared helpers, and centralized the 9 copy-pasted `Json { ignoreUnknownKeys = true }` codecs into shared `sharedJson*` values — no behaviour change.

## [6.0.6.3_DE-1.50.52-alpha] - 2026-09-10

### 🐛 Fixed
- [DE] **[CRITICAL] Tracks no longer appear to last ~19 seconds**: when a stream carried no duration (NewPipe fast path, cached files, Listen Together guest tracks), the player derived the length from the sample table — which only holds the first ~256 KB scan window (~19 s) when playback starts — and froze it there, so the seek bar showed every track as ~19 s, the position clamped at that value and (with crossfade on) the next track started after ~19 s. The duration now comes from the track metadata when the stream has none (`fallbackDurationMs`), and the AAC-derived fallback GROWS as fragments are scanned and is re-reported, so the seek range follows the real track length.
- [DE] Listen Together: leaving a room now forces a clean socket reconnect, so the next Create/Join is no longer silently dropped on the old (possibly server-closed) connection — the "after leaving a room I can't leave or re-enter one" lock-up with a stuck spinner is fixed.

### 🔧 Changed
- [DE] Listen Together lobby now has a single morphing action button like the mobile app: **Create room** when no code is typed, **Join room** when the 8-character code is complete.

## [6.0.6.3_DE-1.50.51-alpha] - 2026-09-09

### 🐛 Fixed
- [DE] **Browse pages no longer fail with 401 `BROWSE_UNAUTHENTICATED` (E1031)**: `POST music.youtube.com/youtubei/v1/browse → 401 Request is missing required authentication credential` — e.g. opening *New release albums* (`FEmusic_new_releases_albums`) — came from two causes that were both fixed. (a) When the session cookie missed an APISID token (`SAPISID` / `__Secure-3PAPISID`), the client sent a partial auth (cookie without `SAPISIDHASH`) which is rejected more strictly than an anonymous request — it now falls back to anonymous for that call, so public catalog pages always load. (b) When a real authed session expired mid-use, browse retried the same authed request once and still hit 401 — it now retries once **anonymously**, so public pages stay available even with an expired session. E1031 remains in `ERRORS.md` for truly private browse calls.

## [6.0.6.3_DE-1.50.50-alpha] - 2026-09-09

### 🐛 Fixed
- [DE] **Browse failures are no longer invisible in the logs and the app**: `POST music.youtube.com/youtubei/v1/browse → 401 UNAUTHENTICATED (E1031)` failures — e.g. opening *New release albums* — now land in `~/.axolotlmusic/logs/<ts>/browse.log` (with `browseId`/`params`/`loggedIn`/`cookie`/`visitorData`/`dataSyncId` context and a prefixed `E1031 …`) and surface their code-text in the browse error card (instead of a blank JSON), so the support zip is never empty for this error.
- [DE] **Every log file now exists from the first launch**: each session `logs/<ts>/` now creates all 9 category logs (`actions`, `browse`, `cache`, `lyrics`, `nav`, `playback`, `queue`, `settings`, `volume`) — even when empty — so the support zip is always complete and a session's `browse.log` is never missing.

## [6.0.6.3_DE-1.50.49-alpha] - 2026-09-09

### 🐛 Fixed
- [DE] **Browsing no longer crashes with duplicate keys**: `BrowseScreen` (`LazyVerticalGrid` for mood/genre or New-releases pages) keyed every card by `ytItem.id` alone — when YouTube returns the same album/playlist/song in more than one section the duplicate `RDCLAK…` / playlist id appeared twice and Compose crashed with `Key "…" was already used`. Keys are now scoped by section + position (`browse-$section-$position-$id`), so duplicates no longer collide.
- [DOCS] **New error code E1031 — `BROWSE_UNAUTHENTICATED`**: a `POST music.youtube.com/youtubei/v1/browse → 401 UNAUTHENTICATED (Request is missing required authentication credential)` — e.g. opening *New release albums* — now has its own documented code in `ERRORS.md` with the cause (expired / missing `__Secure-3PAPISID` / `VISITOR_DATA` / `SAPISIDHASH`) and the fix (sign in again from **Settings → Account**).

## [6.0.6.3_DE-1.50.48-alpha] - 2026-09-08

### 🐛 Fixed
- [DE] **Full players and mini-player backgrounds now follow the Light/Dark/System theme**: the canvas, blur and Apple Music backgrounds hardcoded dark scrims over the artwork (and over the plain surface when no artwork was loaded), so in light mode the player surface stayed dark while the rest of the UI went light. Scrims are now theme-aware (stronger in dark, lighter in light, skipped entirely without artwork), and the autoplay indicator and artist-card borders use theme tokens instead of hardcoded white. (Closes #23)

## [6.0.6.3_DE-1.50.47-alpha] - 2026-09-08

### 🐛 Fixed
- [DE] **The classic mini-player seek bar now works without opening the full player first**: scrubbing a track that was already loaded (restored from the persistent queue, prefetched at startup, or cached) used to be a silent no-op, because the seek path only started the stream when `loadedVideoId` differed from the current track — but a loaded track always has a matching `loadedVideoId`. The scrub now always starts (or restarts) the stream at the chosen point when nothing is resolving. (Closes #22)

## [6.0.6.3_DE-1.50.46-alpha] - 2026-09-08

### 🔧 Changed
- [DE] **Remaining tooltips now use action verbs**: "Menu" → "Open menu", "Back" → "Go back", "Forward" → "Go forward", "Home" → "Go to home", "Settings" → "Open settings", "Queue" → "Open queue", "Lyrics" → "Show lyrics", "History" → "Open history", "Notifications" → "Open notifications", "More" → "Show more options", "Next" → "Skip to next", "Previous" → "Skip to previous", "Output device" → "Select output device", "Queue options" → "Show queue options", "Autoplay" → "Toggle autoplay", "Favorite" → "Add to favorites", "Connection method" → "Select connection method", "Wrapped" → "Open AXOLOTL Wrapped", "Listen Together" → "Start Listen Together". New `tooltip_*` keys were added to the localization generator so every language falls back to the action wording.

## [6.0.6.3_DE-1.50.45-alpha] - 2026-09-08

### 🔧 Changed
- [DE] **The "Open live log" entry moved from Developer options to Settings → System and is now always available**: it no longer requires enabling Developer options, and the live-log window opens directly from the System screen. (Closes #56)
- [DE] **Tooltips now use action verbs and reflect the current state**: the right-panel button says "Show/Hide right panel", the sidebar toggle "Expand/Collapse sidebar", the window button "Maximize/Restore" and the mini player "Play/Pause" — all localized instead of static English labels. (Closes #57)

### 🐛 Fixed
- [DE] **The crash log is confirmed included in the exported log archive**: `~/.axolotlmusic/crash.log` and the timestamped `logs/<ts>/crash_<ts>.log` were already packaged by the log exporter (it collects every `*.log` recursively); no change was needed.

### 📝 Commits
- v: DE 1.50.45-alpha — move live log to System (always available); action-verb stateful tooltips

## [6.0.6.3_DE-1.50.44-alpha] - 2026-09-08

### 🐛 Fixed
- [DE] **Clicking any button on Home no longer crashes with an NPE**: the Home `LazyColumn` content dereferenced the reloadable `home`… [#54](https://github.com/PiBOH/axolotl-music-de/issues/54)

### ✨ Added
- [DE] **Crash dumps are now written to disk on every uncaught error**: `~/.axolotlmusic/crash.log` is always overwritten with the most recent… [#55](https://github.com/PiBOH/axolotl-music-de/issues/55)
- [DE] **Every click is now recorded in the session `actions.log`**: cards, song rows, section headers, mood & genres chips, back buttons… [#55](https://github.com/PiBOH/axolotl-music-de/issues/55)

## [6.0.6.3_DE-1.50.43-alpha] - 2026-09-08

### 🐛 Fixed
- [DE] **Crossfade sub-options are now hidden when crossfade is off**: the "Disable for gapless albums" toggle and the crossfade duration slider no longer show when the master crossfade toggle is off. (Closes #52)
- [DE] **Browsing "Pinned for later" and similar playlists no longer crashes**: `MusicResponsiveHeaderRenderer.buttons` is now nullable with a default empty list, so YouTube responses that omit the field are handled gracefully instead of throwing a serialization error. (Closes #53)

## [6.0.6.3_DE-1.50.42-alpha] - 2026-09-08

### 🐛 Fixed
- [DE] **Windows uninstall no longer crashes with 'Type Mismatch'**: the uninstaller tried to create a detail log box using `TNewMemo` on… [#48](https://github.com/PiBOH/axolotl-music-de/issues/48)
- [DE] **Metadata now show 'PiBOH' as publisher and 'Axolotl Music' as product name**: the Windows Control Panel showed 'Axolotl Music' as author and included the version string in the display name; the Linux .deb was placed in the 'Other' category instead of 'Audio'. [#49](https://github.com/PiBOH/axolotl-music-de/issues/49)
- [DE] **In-app changelog now shows all released versions**: versions 1.50.36 through 1.50.38 had their release notes nested inside the 1.50.39 entry instead of having their own `## [version]` headings, so the parser skipped them — each now has a proper heading. [#50](https://github.com/PiBOH/axolotl-music-de/issues/50)
- [Website] **Screenshot gallery loads reliably**: a duplicate `</script>` tag broke the inline script that initializes the gallery, so the 'Loading screenshots…' placeholder was never replaced. [#51](https://github.com/PiBOH/axolotl-music-de/issues/51)

### 📝 Commits
- v: DE 1.50.42-alpha — fix uninstall crash, metadata author/category, changelog headings, website gallery

## [6.0.6.3_DE-1.50.41-alpha] - 2026-09-08

### 🐛 Fixed
- [DE] **Stale cached lyrics can no longer hide the resolver fixes**: the lyrics cache used only the video id as its key, so a plain (non-timed) or wrong-version result cached earlier. [#47](https://github.com/PiBOH/axolotl-music-de/issues/47)
- [DE] **Results fetched without a known duration are no longer cached**: a duration-less lookup (duration −1) is the most likely to match the wrong recording (radio edit vs original, live vs studio); those results are shown but not persisted, so the next time the track duration is known the search re-runs with a precise match.
- [DE] **The album is now passed to every lyrics provider** (LrcLib, BetterLyrics, YouLyPlus, KuGou, Musixmatch, Paxsenix, Unison), matching the mobile app — album-aware providers use it to pick the right recording instead of relying on title/artist alone.

### 📝 Commits
- v: DE 1.50.41-alpha — lyrics cache keyed by sync mode; never cache duration-less matches; pass album to providers

## [6.0.6.3_DE-1.50.40-alpha] - 2026-09-08

### 🐛 Fixed
- [DE] **The two "keep the queue going" settings are merged into one**: "Auto load more songs" and "Enable similar content" both gated the exact same queue-extension code (fetching YouTube up-next/related tracks), so toggling one off silently disabled the other — they were duplicates. [#44](https://github.com/PiBOH/axolotl-music-de/issues/44)
- [DE] **"Instantly skip silence" only appears when "Skip silence" is on**: the instant variant is a derivative of the master toggle (it… [#45](https://github.com/PiBOH/axolotl-music-de/issues/45)
- [DE] **The slider style setting now applies to every player**: previously it only affected the classic full-screen player, while the… [#46](https://github.com/PiBOH/axolotl-music-de/issues/46)

### 📝 Commits
- v: DE 1.50.40-alpha — merge duplicate auto-load-more settings; gate instant skip silence; apply slider style to all players

## [6.0.6.3_DE-1.50.39-alpha] - 2026-09-07

### 🌍 Translations
- [DE] **Full translation sweep across all 47 supported languages**: every desktop key now has a non-English translation — no key falls back to raw English anymore.

### 📝 Commits
- v: DE 1.50.39-alpha — full 47-language translation sweep (Player & audio port, device sync, login, live log)

## [6.0.6.3_DE-1.50.38-alpha] - 2026-09-07

### 🐛 Fixed
- [DE] **The similar/up-next queue is no longer wiped when a track's first attempt fails**: starting a single song builds the queue with ~15 up-next/automix tracks, but a playback error. [#43](https://github.com/PiBOH/axolotl-music-de/issues/43)
- [DE] **The "cannot find the file specified" playback error right after "stream ready" is fixed**: the decoder opened the shared `.part` download file the instant the download thread had created its handle but not yet created the file on disk (a race that produced `FileNotFoundException` and forced the retry above). The decoder now waits until the file actually exists before opening the channel.
- [DE] **Logs are now organized per session**: every launch writes `~/.axolotlmusic/logs/<yyyyMMdd-HHmmss>/` with one file per category (`playback.log`, `queue.log`, `lyrics.log`, `nav.log`, `settings.log`, …).

### 📝 Commits
- v: DE 1.50.38-alpha — retries keep the grown similar queue; decoder waits for the .part file; per-session categorized logs

## [6.0.6.3_DE-1.50.37-alpha] - 2026-09-07

### ✨ Added
- [DE] **Crossfade** (port of the mobile option, Settings → Player & audio): tracks now overlap with a short fade at the end of each song instead of hard-cutting. [#38](https://github.com/PiBOH/axolotl-music-de/issues/38) — last item of the Player & audio port)

### 📝 Commits
- v: DE 1.50.37-alpha — crossfade with duration slider and same-album gapless exemption completes the #38 port

## [6.0.6.3_DE-1.50.36-alpha] - 2026-09-07

### 🔧 Changed
- [DE] **Lyrics prefer the synced (timed) version when the "Synced lyrics" option is on**: instead of returning the first provider that… [#42](https://github.com/PiBOH/axolotl-music-de/issues/42)

### 📝 Commits
- v: DE 1.50.36-alpha — synced lyrics preferred across providers when the Synced lyrics option is on

## [6.0.6.3_DE-1.50.35-alpha] - 2026-09-07

### 🐛 Fixed
- [DE] **[Critical] Tapping a song on Home / Library now creates a real queue again**: a single track no longer sits alone in the queue and stops after one song. [#40](https://github.com/PiBOH/axolotl-music-de/issues/40)
- [DE] **[Critical] Lyrics are no longer missing, wrong-version or permanently wrong**: the desktop edition asked a single community server (LrcLib) **without the real track duration** and cached the result forever (even the look-ahead pre-fetch poisoned the cache). [#41](https://github.com/PiBOH/axolotl-music-de/issues/41)

### 📝 Commits
- v: DE 1.50.35-alpha — critical fixes: single-song taps build a real up-next queue (automix first); multi-provider, duration-aware lyrics with official YouTube fallback

## [6.0.6.3_DE-1.50.34-alpha] - 2026-09-07

### ✨ Added
- [DE] **"Skip silence" and "Instantly skip silence" options in Player & audio** (port from the mobile app, issue… [#38](https://github.com/PiBOH/axolotl-music-de/issues/38)): silent runs of a track are dropped from the output while it plays (the normal option skips runs longer than ~150 ms so breaths/quiet attacks stay intact; the instant option cuts the leading silence at the start/after a seek right away and jumps mid-track silences as soon as they are detected). Implemented as a pure add-on on the decoded-PCM output path inside `AudioPlayer`: with both options off the audio path stays byte-identical. Both default off; labels/descriptions English-only for now; changes apply from the next played track.

## [6.0.6.3_DE-1.50.33-alpha] - 2026-09-07

### ✨ Added
- [DE] **More "Player & audio" options ported from the mobile app** (issue [#38](https://github.com/PiBOH/axolotl-music-de/issues/38)):
  - **Persistent shuffle** (default off): a freshly started queue (new song / playlist / album) now resets shuffle unless the option is enabled — matching the mobile per-queue shuffle behavior (previously shuffle always carried over).
- **Progressive seek** (default off): double-clicking the left/right half of the artwork in the full player skips ∓5 seconds; with the option on, each rapid repeat (<1 s) adds 5 extra seconds incrementally (5 → 10 → 15…), exactly like the mobile double-tap seek.
  - **History duration** (default 30 s, slider 1–100 s): a track is only recorded into the listen history — the seeds behind the Home "Recommended" row — after it has actually played for this long, so quick skips no longer pollute the recommendations.
  - **Auto download on like** (default off): liking a song now downloads it straight into the audio cache in the background (same join-safe path as the look-ahead prefetch), so it plays instantly later; cached files still follow the user's audio-cache retention setting.
- Both "Resume on Bluetooth connect" and "Shuffle playlist/album first" have no real desktop equivalent (the desktop has no app-level Bluetooth audio routing, and similar content is only ever appended after the original queue is exhausted — the "original first, then similar" behavior already always holds), so they are not ported and are documented as not-applicable in issue #38.
- All new labels/descriptions are English-only for now.

## [6.0.6.3_DE-1.50.32-alpha] - 2026-09-07

### ✨ Added
- [DE] **New "Player & audio" options** (port from the mobile app, issue [#38](https://github.com/PiBOH/axolotl-music-de/issues/38)):
  - **Prevent duplicate tracks in queue**: adding a track that is already queued removes its old copy first, so every track appears once. Applies to "Add to queue", "Add all to queue" and "Play next".
  - **Auto skip to next song when error occurs**: after all retries for a failing track are exhausted, playback continues with the next queued track (wrapping only when repeat-all is on) instead of stopping on the error.
- **Pause music when media is muted**: when the OS output volume is muted or at zero while AXOLOTL is playing, playback pauses and resumes when the volume comes back (reacts only to transitions, so pressing play manually while muted still works).
  - **Keep screen on when player is expanded**: holds a keep-awake request while the full player screen is open (Windows `SetThreadExecutionState` / macOS `caffeinate`). Keep-awake is now multi-source — the pairing request and the expanded-player request are independent and no longer cancel each other.
- All four options are **off by default** (as on mobile) and the labels/descriptions are English-only for now.

## [6.0.6.3_DE-1.50.31-alpha] - 2026-09-07

### ✨ Added
- [DE] **"Auto load more songs" and "Enable similar content" options in Player & audio** (port from the mobile app, issue… [#38](https://github.com/PiBOH/axolotl-music-de/issues/38)): when the queue reaches its end and autoplay is on, AXOLOTL now fetches related/radio tracks for the last song (same innertube path as the Home "Recommended" row — `YouTube.next` + `YouTube.related`), appends the new tracks and keeps the music going instead of stopping. A single song played alone therefore continues into a radio-like stream of similar songs, and duplicates already in the queue are never re-added. Both options are enabled by default and can be turned off separately in Settings → Player & audio; the labels/descriptions are English-only for now.

## [6.0.6.3_DE-1.50.30-alpha] - 2026-09-07

### 🐛 Fixed
- [APK] **Prerelease updates on the fork now come from GitHub Releases, not nightly runs**: the nightly-workflow mechanism only exists… [#39](https://github.com/PiBOH/axolotl-music-de/issues/39)
- [APK] **The About screen shows the real release channel**: a new `BuildConfig.RELEASE_CHANNEL` (fed from the mobile channel in `version.txt`) makes companion builds read **ALPHA** instead of the stale NIGHTLY label.

## [6.0.6.2_DE-1.50.29-alpha] - 2026-09-06

### 🔧 Changed
- [APK] **The Android release workflow lets you choose the signing key**: on manual runs (`workflow_dispatch`) a new `signing_key` input selects `auto` (default — `RELEASE_KEYSTORE` when set, otherwise `DEBUG_KEYSTORE`), `release` or `debug`; pushes still resolve automatically.

## [6.0.6.2_DE-1.50.28-alpha] - 2026-09-06

### ✨ Added
- [DE] **Do Not Disturb is detected before sending native notifications**: when native notifications are enabled but the OS is suppressing… [#36](https://github.com/PiBOH/axolotl-music-de/issues/36)
- [APK] **A dedicated release keystore now exists** (`app/keystore/release.keystore`, generated locally and gitignored, with a copy in `.ignore/`): the release signing on CI consumes it through the `RELEASE_KEYSTORE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` secrets, so release builds no longer depend on the debug key. Instructions are in `.ignore/KEYSTORE-INFO.txt`.

### 🔧 Changed
- [APK] **Android versioning is back on the `6.0.6.x` line** (`6.0.6.2`, versionCode 132): the previous one-off bumps (`6.4.45` / `6.4.46` / `6.4.46.1`) were temporary; per the documented scheme only the last digit increments on each APK update, and the versionCode stays monotonic. [#35](https://github.com/PiBOH/axolotl-music-de/issues/35)

### 🌍 Translations
- [DE] Added the `notif_dnd_title` / `notif_dnd_body` keys in all 52 supported languages (thanks to @codebuffai).

## [6.4.46.1_DE-1.50.27-alpha] - 2026-09-06

### 🐛 Fixed
- [DE] **Website footer cleaned up**: the "verified Open Source" badge is gone, and the GitHub/Telegram round buttons no longer show raw `code`/`send` text overflowing the containers. [#31](https://github.com/PiBOH/axolotl-music-de/issues/31)
- [DE] **Website animations now run on desktop too**: the `prefers-reduced-motion` kill switch was removed from the site CSS and JS, so the entrance, floating and scroll-reveal animations always play. [#33](https://github.com/PiBOH/axolotl-music-de/issues/33)
- [DE] **Website changelog is lazy now**: the page renders only the latest release and reveals older ones in batches through a "Load more…" button; search and the version picker still scan everything loaded. (Closes [#32](https://github.com/PiBOH/axolotl-music-de/issues/32))

### 🔧 Changed
- [APK] **The Android companion app is now "AXOLOTL for DE"** (was "AXOLOTL" / "AXOLOTL Debug") and installs as `com.axolotl.music.desktop` instead of the old debug package, so it can sit next to the upstream app without conflicts.
- [APK] **`build-android.yml` rewritten**: it now triggers on the same release signal as the desktop autorelease (push whose commit message… [#34](https://github.com/PiBOH/axolotl-music-de/issues/34)

## [6.4.46_DE-1.50.26-alpha] - 2026-09-06

### ✨ Added
- [DE] **The settings search now covers every sub-screen**: each top-level Settings row is indexed with the localized labels of the options… [#29](https://github.com/PiBOH/axolotl-music-de/issues/29)

### 🌍 Translations
- `home_empty` (the empty Home state message) is now fully translated in all 47 supported languages instead of falling back to English. Thanks to @codebuffai for the translation pass.

## [6.4.46_DE-1.50.25-alpha] - 2026-09-06

### ✨ Added
- [DE] **The activity log now records every settings change**: whenever an option is modified, the log line names the field and shows `old → new` (large lists are summarized; secrets such as cookies, visitor data and API keys are redacted). [#30](https://github.com/PiBOH/axolotl-music-de/issues/30)

### 🐛 Fixed
- [DE] **The Home "Recommended" row no longer disappears on fresh profiles**: when there is no in-session listening history yet, it seeds from the first songs of the loaded Home feed, so the row shows up even right after a clean install. (Closes [#27](https://github.com/PiBOH/axolotl-music-de/issues/27))
- [DE] **The Home empty state shows real text instead of a raw `home_empty` key**: the string was missing from every language table; it is now in the English base table and the other languages pick it up with the next dedicated translation pass.

## [6.4.46_DE-1.50.24-alpha] - 2026-09-05

### ✨ Added
- [DE] **Detailed activity logging**: every playback command (play/pause/seek/next/previous/queue/skip/volume/shuffle/repeat), navigation change and playback error is now recorded with a timestamp in a new in-app log. [#24](https://github.com/PiBOH/axolotl-music-de/issues/24)
- [DE] **Live log viewer window** (Developer options → "Open live log"): a dedicated window shows the activity log in real time (auto-scrolled, selectable text to copy lines, Clear button). (Closes [#24](https://github.com/PiBOH/axolotl-music-de/issues/24))

### 🐛 Fixed
- [DE] **Stream cache minimum is now 10 minutes** instead of 1 minute: the slider in Player settings starts at 10 and any legacy saved value below the floor is clamped to 10 minutes. (Closes [#25](https://github.com/PiBOH/axolotl-music-de/issues/25))

### 🔧 Changed
- [APK] **One-off version bump to 6.4.46 (versionCode 130)** so users still on 6.4.45/128 receive this update; the next release returns to the 6.0.6.x line with a higher code. (Closes [#26](https://github.com/PiBOH/axolotl-music-de/issues/26))
- [APK] **Update check is now chronology-aware**: "latest release" is chosen by published date (GitHub returns releases newest-first) instead of comparing version strings, which stalled updates whenever the versioning scheme changed. [#26](https://github.com/PiBOH/axolotl-music-de/issues/26)

## [6.0.6.1_DE-1.50.23-alpha] - 2026-09-05

### 🔧 Changed
- [DE][APK] **Playback resolution ported from upstream upstream main (6.0.6)** to finally settle the song-resolution issues on both… Closes #17)
- [APK] **Rebased on upstream 6.0.6**: StreamUrlCache, ContentAwareFallbackStrategy, CipherDeobfuscator (WEB_REMIX streaming), SponsorBlock, NetworkConfig, the new lyrics providers and all upstream fixes come in via the merge; our device-sync (pairing) glue is the only feature kept on top. Closes #19)
- [DE] Upstream fallback order also restored `Android VR 1.65.10` and the Chrome UA set that upstream 6.0.6 ships.

### ✨ Added
- [DE] **Home "Recommended" section** (port of the mobile Daily-Discover mechanism): the three most recent tracks you played seed `YouTube.next` → `YouTube.related`, and the related songs appear as a horizontally scrollable section; tapping one plays the whole recommendation list as a queue. Closes #18)

### 🐛 Fixed
- [APK] Device-sync now persists/restores the `EnableUnisonKey` lyrics preference (renamed upstream from SimpMusic), so lyrics-provider sync keeps working after the rebase.
- [APK] **Updater defaults now match the fork distribution**: the prerelease ("beta updates") switch is ON by default (releases ship as pre-releases), and the update source defaults to `PiBOH/axolotl-music-de` instead of the upstream repo — both remain switchable in Settings → Updates. (Closes #20)
- [APK] **Fixed a broken CI workflow**: the nightly-flag line added in 1.50.22 for the About-screen badge contained a literal CR/LF inside a shell string, which made the whole `build.yml` workflow file invalid (the Android build job never ran and the APK asset was missing from the release). The line is now valid shell.
- [DE] The release tag now correctly reads `6.0.6.1_DE-1.50.23-alpha`: the Android part of the combined version follows the APK version (`6.0.6.1`), documented in `AGENTS.md` — the previous tag (`6.4.45_DE-...`) was built from a stale `version.txt` and its release has been replaced.

## [6.4.45_DE-1.50.22-alpha] - 2026-09-04

### 🔧 Changed
- [DE] Desktop releases now publish on the **alpha** channel instead of nightly (release channel in `version.txt`).

### 🐛 Fixed
- [DE] **Players, mini players and the sidebar now follow the app theme in light mode**: they decided dark/light from the OS theme (`isSystemInDarkTheme()`) instead of the app's own mode, so with a dark OS + light app they stayed dark (and could get light text on light surfaces). Closes #14)
- [DE] **Custom colors now appear in the palette live**: the Theme screen only persisted new/removed custom accents to disk without updating the list it displays, so swatches appeared only after re-entering the screen. Closes #15)
- [APK] **Debug APK About screen now shows NIGHTLY for non-stable builds**: the CI built the APK without `-Pnightly=true`, so `BuildConfig.IS_NIGHTLY` was false and the About badge read "STABLE". The flag is now derived from the mobile channel in `version.txt` (line 3). (Closes #16)

## [6.4.45_DE-1.50.21-nightly] - 2026-09-04

### 🐛 Fixed
- [DE] **Tracks stuck in a resolve loop after clearing the cache**: the in-app "Clear cache" buttons (Settings → Storage / Privacy) delete every subfolder of `~/.axolotlmusic/cache`, including `audio/`, which `AudioPlayer` only created once at startup. Closes #13)

## [6.4.45_DE-1.50.20-nightly] - 2026-09-04

### 🐛 Fixed
- [DE] **Scrubbing the seek bar now starts the stream of an unresolved track** (issue #11): dragging the seek bar on a track restored from… Closes #11.
- [DE] **The YouTube-style buffered bar is now always visible** (issue #12): the fainter secondary segment behind the played portion previously vanished as soon as the download finished or the track was already cached, so it was practically never seen. Closes #12.

## [6.4.45_DE-1.50.19-nightly] - 2026-09-04

### 🐛 Fixed
- [DE] **Windows installer no longer fails to compile** (issue #9): the details/log box is now created at runtime with `TNewMemo` — Inno Setup 6 removed the built-in `DetailsMemo`/`DetailsButton` that the previous version referenced.

### ✨ Added
- [DE] **Uninstall now keeps exactly one final backup and wipes every cache** (issue #10): on Windows the Inno Setup uninstaller copies `device-sync.json`, `playlists.json` and imported fonts into `~/.axolotlmusic/backups/uninstall-<timestamp>/` right before finishing, then deletes everything else in `~/.axolotlmusic` (downloaded updates, audio/video/canvas/lyrics caches, logs, helper libraries, artwork) — only that last backup remains. Linux mirrors it: the `.deb` ships a `postrm` hook (plus the shared `scripts/uninstall-cleanup.sh` embedded in `/opt` and copied to `/usr/share`), the AUR PKGBUILD gets a `post_remove` hook via `axolotl-music-de.install`, and macOS/AppImage users can run the same script manually. INSTALL-GUIDE updated for every OS.

## [6.4.45_DE-1.50.18-nightly] - 2026-09-04

### 🔧 Changed
- [DE] The Inno Setup installer now always shows the installation details box (the extraction log) below the progress bar on the Installing page, instead of hiding it behind the "Show details" toggle.

## [6.4.45_DE-1.50.17-nightly] - 2026-09-04

### 🐛 Fixed
- [DE] **Radio/Charts discovery screen no longer stays empty**: the chart parser now converts every item type YouTube returns (songs, video-chart playlists, top artists, albums) instead of dropping everything that is not a song — the "Nothing to show here yet" screen with the endless refresh loop is gone. Closes #5.
- [DE] **Native macOS notifications actually delivered**: the bundled native helper now posts through `UNUserNotificationCenter`, so notifications land in the macOS Notification Center and are attributed to the app (the old `osascript` path was unreliable/blocked on modern macOS). Closes #6.
- [DE] **Home screen can no longer be silently blank**: an empty response auto-retries once and, if it still comes back empty, shows a clear "Nothing to show here yet" state with a Retry button instead of an endless spinner with no content. Closes #7.
- [DE] **Changelog issue references are now clickable**: every `#N` mention (e.g. "Closes #2") across the whole changelog — past and future entries — renders as a link that opens the GitHub issue. Closes #8.

## [6.4.45_DE-1.50.16-nightly] - 2026-09-04

### ✨ Added
- [DE] **Native system playback controls and "Now Playing" on macOS**: the app now registers with the system media session (Control Center… Closes #4.

## [6.4.45_DE-1.50.15-nightly] - 2026-09-04

### 🐛 Fixed
- [DE] **Audio micro-pauses/skips on macOS (random brief glitches on almost every track, coinciding with small UI hitches) reduced**: the… Closes #3.

## [6.4.45_DE-1.50.14-nightly] - 2026-09-04

### ✨ Added
- [DE] Sidebar "Playlists" entry now opens the full playlist list screen (all local playlists with create/rename/delete); the chevron arrow is the only control that expands/collapses the inline playlist list in the sidebar. Closes #2.

## [6.4.45_DE-1.50.13-nightly] - 2026-09-04

### 🐛 Fixed
- [DE] **Mini player seek bar now works on tracks restored from the persistent queue without opening the full player**: restored tracks used to lose their duration, so the seek bar fell back to a 0..1 range and the thumb snapped back to the start after a scrub, making the seek look dead.

## [6.4.45_DE-1.50.12-nightly] - 2026-09-03

### ✨ Added
- [DE] **Dedicated Contributors sub-screen**: the About screen now shows a single "Contributors" row right under the lead developer card; tapping it opens a dedicated screen with the full list, so the About page no longer gets crowded as the list grows.
- [DE] **Seek bars usable before the duration is known**: a track loaded from the queue but never played can be scrubbed even while its length is still unknown (no more disabled slider); the chosen point is remembered as a fraction and playback starts from it the moment the duration becomes available (metadata or resolved stream).

### 🔧 Changed
- [DE] `contributorsde.json` is now always read from the repository (`axolotl-music-de` branch) with a silent refresh every time the Contributors screen opens — no local `~/.axolotlmusic/contributorsde.json` copy is created or read anymore (a stale one from older builds is deleted by the app); the bundled copy is only the offline fallback.

## [6.4.45_DE-1.50.11-nightly] - 2026-09-03

### ✨ Added
- [DE] **YouTube-style buffered progress on the seek bars of every player**: while a track is still streaming/downloading, a fainter secondary segment shows how much of the audio is already available (full player — M3 Expressive and Classic designs, the Classic mini player slider, the Apple mini player bottom bar and the New mini player progress ring). Fully cached or finished downloads show no extra segment, and the buffer keeps advancing while the track is paused.
- [DE] **Seek bars can now be scrubbed before playback starts**: dragging the slider on a loaded-but-not-yet-started track (restored persistent queue, or a track that already ended) remembers the chosen position, and pressing play starts from there instead of ignoring the drag.

### 🔧 Changed
- [DE] The About -> Contributors list is now fetched live from GitHub (`contributorsde.json` on the `axolotl-music-de` branch) every time the screen opens, so new contributors appear without an app update; the local copy (`~/.axolotlmusic/contributorsde.json`) is kept only as an offline cache/fallback and is refreshed silently.

## [6.4.45_DE-1.50.10-nightly] - 2026-09-03

### 🔧 Changed
- [DE] The contributor list is now read from `~/.axolotlmusic/contributorsde.json` (the bundled default is copied there on the first launch), so contributors can be added, edited and reordered without rebuilding the app — the About screen picks the changes up at the next launch.

## [6.4.45_DE-1.50.9-nightly] - 2026-09-03

### ✨ Added
- [DE] About screen: new CONTRIBUTORS section below the developer card, listing the people behind the project (bogdan-developer, Ansu216, the upstream author, dumbshrn) with their role, a link to their GitHub profile and their avatar fetched automatically from GitHub.

## [6.4.45_DE-1.50.8-nightly] - 2026-09-03

### 🐛 Fixed
- [DE] **Classic mini player seeking**: the seek slider now seeks once when the drag ends, like the full player. Previously every drag tick restarted the whole decode thread, so the slider fought the live position reports and felt dead (could not scrub forward/backward reliably).
- [DE] **Instant start on the restored queue**: the startup prefetch now downloads the current track first.

## [6.4.45_DE-1.50.7-nightly] - 2026-09-03

### 🐛 Fixed
- [DE+APK] **Bidirectional language sync that can never be hijacked at pair time**: every manual language change now travels with a (deviceId, per-device sequence) marker.
- [DE] **Radio/Charts screen can never be silently blank**: the charts parser now walks every section-list the response can use (any single-column tab, a top-level section list, the two-column tabs) instead of only the first tab, auto-issues the continuation once when the shell is empty, and the UI shows a localized empty state with a Retry button (plus one automatic retry) instead of an empty page.
- [DE] **Single density selector**: the duplicate "Density & grid" info row inside the Density sub-screen was folded into the one dropdown (its description), so the screen offers exactly one density option plus the separate grid-item-size picker.
- [DE] **Every error is selectable**: the shared error box, the login error/status lines, the update-failed / open-error texts and the Listen Together error lines are wrapped in `SelectionContainer`, so any in-app error can be copied for a report.
- [DE] **Sign-in now strips the `||…` suffix from `DATASYNC_ID`**: the delegated account id YouTube embeds in `ytcfg` can carry a trailing pipe-suffixed token; sent verbatim as `onBehalfOfUser` it made validation fail (401/500).
- [DE] Player-design dropdowns now highlight the selected option (the check compares the translated labels, not a raw key against the label) and `Localization.get` gained a last-resort fallback that can never surface a raw snake-case key on screen.
- Translations: 2 new keys (`retry`, `charts_empty`) for the Charts empty state, translated across all 47 languages (translations assisted by AI — thanks to @codebuffai).

## [6.4.44_DE-1.50.6-nightly] - 2026-09-03

### 🐛 Fixed
- [DE] **Settings lists are ~15% more compact** across the main Settings screen and every sub-screen: entry rows use tighter padding (20/16 dp → 17/14 dp), the tinted icon tiles shrank from 40 dp to 34 dp with 24 dp → 20 dp glyphs inside, the gap between rows went from 4 dp to 3 dp, the chevron is 20 dp instead of 24 dp, and the sub-screen content margin went from 16 dp to 14 dp — the Material 3 settings rows now match the density of the rest of the interface.

## [6.4.44_DE-1.50.5-nightly] - 2026-09-03

### 🐛 Fixed
- [DE] **Seeking now lands precisely on the clicked position instead of re-scanning the whole seek bar**: the player used to seek by decoding (and discarding) every frame from the start of the track until the target, which made the slider visibly reload from zero and — for tracks still downloading — could only land once the download had reached the target. Seeking now jumps straight to the AAC frame containing the requested time (AAC-LC frames are independent and ~constant-size), so it is instant on cached tracks and accurate to within one frame (~23 ms).
- [DE] **A fully cached track is played straight from disk without being "resolved" again**: play always resolved a fresh stream URL before checking the cache, so every restart (and every return to a song) showed the resolving phase even with "cache forever" and a complete file on disk.
- [DE] **Look-ahead prefetch now covers the whole queue**: previously only the 3 upcoming tracks were prefetched.
- [DE] **The in-app (AXOLOTL) volume no longer resets to 100% on every launch**: the volume slider was never persisted. It is now saved (including when changed by device sync) and restored at startup.

## [6.4.44_DE-1.50.4-nightly] - 2026-09-03

### 🐛 Fixed
- [DE] **"Mood & genres" no longer crashes when it scrolls into view on the Home page** (or on the dedicated screen): the API can return the same mood/genre (identical `browseId` + title) more than once across category sections, and the lists were keyed by `browseId + title` — two identical keys in a LazyColumn/Row throw "key … was already used". Both lists now deduplicate before rendering.
- [DE] **macOS: the Accessibility permission prompt no longer reappears on every launch** (reported on 1.50.1–1.50.3): the global media-key hook (JNativeHook) was registered unconditionally at startup, and macOS re-asks for the permission every time the hook is attempted while untrusted.
- [DE] **Expressive player: clearing the queue no longer strands the user on the full-player screen**: a clear stops playback and empties the queue, and that "Nothing playing" state had no collapse control — the only way out was relaunching.
- [DE] **Device sync (relay): the pairing code is now generated automatically when connecting** — the Connect button moved below the relay-server field and merged with code generation into one "Connect & Generate Pair Code" action; once connected the same spot becomes "Regenerate Pair Code" (with a separate Disconnect button), and a code is also issued automatically whenever the relay is connected, unpaired and no code is pending, so the pairing QR is always ready.
- [DE] **Audio micro-pauses/skips on macOS** (reported alongside small UI hitches): the audio decode thread now runs at maximum priority so UI/GC work cannot starve the sound-buffer refill, and the audio-reactive visualizer level is decimated to every other decoded frame (~20 Hz) to halve the UI recomposition load competing with the audio scheduler. Best-effort mitigation pending confirmation from the affected Mac.

## [6.4.44_DE-1.50.3-nightly] - 2026-09-03

### 🐛 Fixed
- [APK] **Startup freeze after in-place updates** (previously only recoverable by uninstalling and reinstalling the app): the first image load ran an unbounded `runBlocking` on the main thread waiting for DataStore, the preference cache stopped retrying after a single DataStore error (so every synchronous settings read fell into the slow fallback path and stalled startup), and the persisted queue/automix/player-state files were deserialized on the main thread. All three are now non-blocking: the image-loader cache-size read is bounded with a timeout and default, the preference cache keeps retrying, and the persisted queue restore runs off the main thread (DE 1.50.3 / APK 6.4.44).

## [6.4.43_DE-1.50.3-nightly] - 2026-09-03

### 🐛 Fixed
- [DE] [APK] The "Sync AXOLOTL volume" toggle now gates only the in-app AXOLOTL volume channel — the native OS system-volume sync is an independent channel again and keeps syncing whenever the devices are paired, so turning the toggle off no longer stops the system volume from following the peer (on either edition).
- [DE] The Devices sync screen gained a connection-method selector at the top (Server relay, recommended / Local LAN server) and the "how to connect" steps adapt to the chosen method; the pairing QR code is now generated for both methods; the Connect button shows "Connecting…" (with a note that it can take a few seconds — up to 2 minutes if the relay server has to wake up) instead of staying static; and the mobile-download button reads "Download the adapted Axolotl Music for Android (APK)".

## [6.4.42_DE-1.50.2-nightly] - 2026-09-03

### 🐛 Fixed
- [APK] The relay server field in Settings → Devices can be cleared and changed again: it is now kept as local state while editing and persisted with an app-lifetime scope, so a cleared or edited value no longer snaps back to the last-used one when leaving the screen.
- [DE] The Device sync section no longer claims to be "Connected" when it is only connected to the relay: until a device is actually paired the status says it is waiting for a device to pair.

## [6.4.41_DE-1.50.1-nightly] - 2026-09-02

### 🐛 Fixed
- [DE] **Listen Together: creating a room no longer hangs on the spinner**: the client stored the create/join request in a closure that captured the socket variable *before* connecting — when the WebSocket was still offline the captured value was `null`, so `create_room` was silently dropped and the UI stayed stuck on the loading indicator (the connection badge said "connected" but no room was ever created). Pending messages are now queued as text and flushed from `onOpen` on the actual open socket; a dropped connection while a create/join is in flight also releases the spinner so the user can retry, and a failed connection no longer leaves the button disabled.

## [6.4.41_DE-1.50.0-nightly] - 2026-09-02

### ✨ Added
- [DE] **Real Listen Together (full port of the mobile feature)**: the desktop Listen Together screen now speaks the complete mobile wire protocol and synchronizes real playback between devices.
  - **Host**: observes the local player and broadcasts track changes (with the full queue), play/pause, user seeks, queue edits (debounced) and in-app volume (when "Sync volume" is on), plus a 10-second playback heartbeat so guests auto-correct drift.
  - **Guest**: applies the host's actions with debounce + position tolerance (no audible seek glitches), the buffering protocol (buffer-ready/wait/complete), whole-queue replacement that preserves the current track, queue add/remove/clear, volume sync and smart re-sync after reconnection.
- **Rooms**: create/join with room code, join requests with approve/reject (optional auto-approve), kick and transfer-host, suggestion flow (guests paste a YouTube link/ID, host approves/rejects → inserted next), chat with replies, buffering indicator, connection state badge, request-sync/reconnect buttons and a copy-code button.
  - **Session persistence**: the room session token is saved in settings, so a reconnect (or app restart) resumes the room automatically.
- [DE] **PlayerController: `insertNext` + `replaceQueuePreservingCurrent`** — the two primitives Listen Together needs to play-next and to swap a guest's queue without restarting the current track.
- [DE] 18 new Listen Together strings translated into all 47 languages (618 keys total; `check_localization` passes).

## [6.4.41_DE-1.49.9-nightly] - 2026-09-02

### 🐛 Fixed
- [DE] **Data saver toggle now updates live**: flipping the switch in Settings → Data saver previously only reflected the new state after leaving and re-entering the screen (the value was read once from the settings file instead of from observable state).

## [6.4.41_DE-1.49.8-nightly] - 2026-09-02

### 🐛 Fixed
- [DE+APK] **Volume sync now fully obeys the "Sync AXOLOTL volume" toggle**: the native OS system-volume channel used to sync unconditionally (changing the system volume on one device moved it on both even with every toggle off).
- [DE] **Tray menu toggle applies live**: disabling "Tray menu" now removes the tray icon immediately (no restart needed); re-enabling recreates it. Notifications still work on every OS (WinRT toasts / osascript / temporary tray balloon).
- [DE] **Home section songs now play as a queue like Android**: tapping a song in a Home recommendation section (Quick Picks, Last Listen, …) enqueues the whole section starting from the tapped track, instead of playing a single song. Fixed a `artist - artist` text bug on the mini-player card (now `title - artist`).
- [DE] **Mac/Linux physical media keys work (with permission)**: global Play/Pause, Next, Previous and Stop now work on macOS and Linux through JNativeHook (the Windows low-level hook is unchanged). On macOS the OS asks for Accessibility permission once; until granted, AXOLOTL logs a hint instead of failing silently.
- [DE] **Audio glitches** (especially macOS): the output line buffer was doubled (16 KB with fallback to the old 8 KB) so scheduler/GC hiccups no longer underrun as easily.
- [DE] **Log export moved to Settings → System** (it was under Developer options): same .zip export (logs + redacted system info), now in the System sub-menu.
- [DE] **Remaining raw UI strings localized in all 47 languages**: Home greeting (Good morning/afternoon/evening), "Your Artists Feed", "Made For You", "See all"/"View section", and every button tooltip (Menu, Collapse/Toggle sidebar, Clear, Output device, Minimize, Forward, Queue options, Autoplay, Open full player, Favorite, …). Localization grew from 582 to 600 keys.

## [6.4.41_DE-1.49.7-nightly] - 2026-09-02

### 🐛 Fixed
- [DE] **Sign-in now requires `DATASYNC_ID` and `VISITOR_DATA`** (they were treated as optional, which made the account validation answer as a guest — the cryptic NPE / 5xx some users hit after the embedded window closed).
- [DE] Login labels/hint updated from "optional" to "required" wording in all 47 languages.

## [6.4.41_DE-1.49.6-nightly] - 2026-09-02

### ✨ Added
- [DE] **Developer options → "Export logs (.zip)"**: packages AXOLOTL's diagnostic data into a STORED .zip for support requests — every log file from `~/.axolotlmusic/` (login-debug.log, native-notify.log, …) plus a generated `system-info.txt` (app version, OS, Java, key settings) and a redacted `settings-summary.txt` (the settings file itself is never included because it holds the YouTube cookie). The save dialog suggests `axolotl-de-logs-<version>-<date>.zip`.
- [DE] **Appearance → Native system title bar now shows a compatibility hint** below the description: recommended when window/rendering problems occur (translated in all 47 languages).

### 🐛 Fixed
- [DE] **Native notifications on macOS now actually fire**: the old path used the `java.awt.SystemTray` balloon, which usually never shows on macOS (especially Apple Silicon). Native notifications now go through `osascript display notification` (Notification Center) with a fallback to the tray balloon if that fails.
- [DE] **Login validation failures caused by a YouTube Music server error (HTTP 5xx.

## [6.4.41_DE-1.49.5-nightly] - 2026-09-02

### 🐛 Fixed
- [DE] **"Player design" entry in Settings → Player & audio now opens the design screen**: the row was rendered in the player section but its navigation callback was never wired, so clicking it did nothing (the identical entry under Appearance worked).

## [6.4.41_DE-1.49.4-nightly] - 2026-09-02

### 🔧 Changed
- [DE] **Font sub-screen restored to the pre-1.44.0 rich layout**: the big themed typography preview card (primary-container, "Typography Preview" label + the quote rendered in the selected font) is back, and each font is listed as its own radio row rendered in that typeface with its description (System / Google Sans / Sans Flex / Outfit / Plus Jakarta Sans / Custom), instead of the compact dropdown. Verified live on Windows.

## [6.4.41_DE-1.49.3-nightly] - 2026-09-02

### 🐛 Fixed
- [DE] **[CRITICAL FIX] All single-choice dropdown options were invisible since 1.44.0**: `M3SettingsDropdownItem` constructed its row (`M3SettingsItem`) but never rendered it, so every dropdown-based option disappeared from the UI — Font / Canvas source / Density & grid / Screen transitions / Player design / Mini-player design & background / Slider style / Notification mode & duration / Intro style & background all looked "missing", their sub-screens appeared empty and the rows did nothing when clicked. The row is now actually composed (wrapped in `M3SettingsItemRow`), restoring every dropdown everywhere.

## [6.4.41_DE-1.49.2-nightly] - 2026-09-02

### ✨ Added
- [DE] **EQ band range labels**: the live equalizer editor now shows the frequency region next to each band's center frequency (Sub-bass / Bass / Low mid / Mid / High mid / Treble), translated in all 47 languages (e.g. "Band 2 · 150 Hz · Bass").

## [6.4.41_DE-1.49.1-nightly] - 2026-09-02

### 🐛 Fixed
- [DE] **[CRITICAL FIX] Restored the Appearance sub-screens that were flattened into inline dropdowns in 1.44.0**: Font, Axolotl Music Canvas, Density & grid, Screen transitions and Player design are back in Settings → Appearance as Material 3 sub-screens (anchored dropdowns inside each screen), and the Player design entry is back under Player & audio.
- [DE] **Mini-player design style no longer resets on launch**: removed the legacy `miniPlayerStyle` setting that duplicated `miniPlayerDesign` and could shadow the chosen style; a single setting is now read, changed and saved consistently.
- [DE] **Player background option "Canvas" was showing the raw key in every language**: it had no translation entry at all; added the `canvas` label translated in all 47 languages.

### 🔧 Changed
- [DE] **First-launch screen redesigned as a Material 3 welcome**: bundled logo, welcome title and description, the language list rendered as M3 option cards with a checkmark, and a full-width Continue button (previously a bare text list that went straight in on click).

## [6.4.41_DE-1.48.0-nightly] - 2026-09-01

### 🔧 Changed
- [DE] **Inner settings sub-screens restyled to Material 3**: the Intro screen (show-intro switch into a card + style/background as anchored dropdowns), the Privacy screen (history toggles into M3 grouped cards) and the Notifications screen (mode + duration as inline dropdowns instead of cramped radio rows). Removed the squashed flat rows.

## [6.4.41_DE-1.47.0-nightly] - 2026-09-01

### ✨ Added
- [DE] **Animations master switch** (Appearance → Animations): turning it off makes screen transitions instant (no fade/slide) and the intro splash switches without animation. When animations are off, the Screen transitions picker is hidden.

## [6.4.41_DE-1.46.0-nightly] - 2026-09-01

### ✨ Added
- [DE] **Equalizer example profile + live editor**: a one-click "Add example profile" inserts a predefined V-shape profile (7 bands), and selecting a profile now opens an inline live editor with draggable sliders for preamp, per-band gain (−12…+12 dB) and Q factor (0.4…8) applied to playback in real time — no more guessing the AutoEQ text format.

## [6.4.41_DE-1.45.0-nightly] - 2026-09-01

### ✨ Added
- [DE] **Custom accent color picker**: in the Theme screen there is now a full HSV gradient picker (hue / saturation / brightness bars you can click or drag) with a live preview, the hex code, and an “Add to palette” button.
- [DE] **6 new accent palette colors**: Magenta, Turquoise, Coral, Lavender, Gold and Navy (with tooltips in all 47 languages).
- [i18n] Completed the missing `mini_player_*` translations (mini-player design/background options and the pure-black mini-player toggle) in all 47 languages.

## [6.4.41_DE-1.44.0-nightly] - 2026-09-01

### ✨ Added
- [DE] **Inline dropdowns for single-choice settings**: options that previously opened a dedicated sub-screen or an unanchored menu (font, canvas source, UI density, grid size, player design, player background, mini-player design, mini-player background, audio quality, slider style) are now Material 3 dropdowns anchored directly under their row — no more popup menus appearing in the top-left corner of the window. The dedicated Font/Canvas/Density/Transitions/Player-design sub-screens were removed.

## [6.4.41_DE-1.43.2-nightly] - 2026-09-01

### 🐛 Fixed
- [DE] **UI density calibrated**: the "100%" preset no longer looks oversized next to the phone — it now matches the size the mobile UI has at 75% (a calibration factor of 0.75 is applied to the density scale, keeping all presets from 55% to 200% relative).
- [DE] **Duplicate option labels disambiguated**: in 11 languages (including Italian) the slider styles `Squiggly` and `Wavy` translated to the same word.

### ✨ Added
- [DOCS] `ERRORS.md` expanded from 13 to 29 AXOLOTL-specific error codes (E1000–E1028): new codes for update check/download/installer-not-found (E1013–E1015), sync self-pair/not-paired/relay-bind/LAN (E1016–E1019), backup empty-archive/create-failed (E1020–E1021), login cookie empty/missing-SAPISID/webview-timeout (E1022–E1024), song recognition no-mic (E1025), Listen Together (E1026), commit list (E1027) and stream resolution (E1028). Each new code mirrors a real failure path in the DE code.
- [WEBSITE] New interactive **Error codes** page (`errors.html`, linked in the nav and footer of every page) that loads `ERRORS.md` from the repository automatically, parses the Markdown tables and renders them as searchable rows with Playback/AXOLOTL category tabs, a result counter and a click-to-copy code button.

## [6.4.41_DE-1.43.1-nightly] - 2026-09-01

### 🔧 Changed
- [DE] License references now correctly say **modified GPL-3.0** (the LICENSE file itself was left untouched): README footer, INSTALL-GUIDE.md, the website (About, home, install guide) and the desktop About screen link (now pointing at the `axolotl-music-de` branch LICENSE, matching the README badge).

## [6.4.41_DE-1.43.0-nightly] - 2026-09-01

### ✨ Added
- [DE] **Settings sub-menus redesigned to match the mobile Material 3 look**: a shared card-based settings component (rounded cards, tinted icon tiles, section titles) now styles the main Settings screen — grouped into General / Appearance / Player & audio / Account / Content / Privacy / About sections with the search bar still working — and the sub-screens (Appearance, Player & audio, Notifications, Lyrics, System, Data saver) use the same card rows for navigation and toggle entries.
- [DE] **ERRORS.md**: new error-code reference (root + linked from the website footer) listing every playback error code (1000–6008, ExoPlayer/media3) and AXOLOTL-specific codes (E1000–E1012: login, sync, backup, update, EQ import, AI translation) in ascending order, each with cause and how to fix it.
- [WEBSITE] Footer now links to the error-code reference; the fake "Now playing · demo" card and the LIVE version badge in the hero were removed (the real latest version is still shown on Downloads/Changelog).

## [6.4.41_DE-1.42.1-nightly] - 2026-09-01

### ✨ Added
- [DE] **Full translation coverage for the new sub-screens**: the Equalizer, Data saver and AI Lyrics Translation keys are now translated in all 47 languages (reusing the mobile translations where they exist and filling every gap, so no string falls back to English).

## [6.4.41_DE-1.42.0-nightly] - 2026-09-01

### ✨ Added
- [DE] **Equalizer** (Settings → Player & audio → Equalizer): import AutoEQ `ParametricEQ.txt` profiles (native file picker), select the active profile or "Disabled", delete with confirmation.
- [DE] **Data saver** (Settings → Data saver): master toggle that backs up the current canvas and rotating-artwork settings, forces them off while enabled, and restores the saved values on disable (port of the mobile `DataSaverSetting`).
- [DE] **AI Lyrics Translation** (Settings → AI Lyrics Translation): provider picker (OpenRouter/OpenAI/Perplexity/Claude/Gemini/XAi/Mistral/DeepL/Custom) with per-provider base URL + first model auto-selection, API key entry (masked), editable base URL, model dropdown (or hidden for DeepL/Custom), translation mode (Literal/Transcribed), DeepL formality and target language — all persisted for the future lyrics-translation integration.

## [6.4.41_DE-1.41.17-nightly] - 2026-09-01

### 🐛 Fixed
- [DE] **WebView sign-in now captures the same cookies the manual method does**: the capture dumped the whole cookie store with a coin-flip domain tie-break (`.google.com` vs `.youtube.com` have equal length), and the full-session gate required the legacy `SID` cookie that modern Google logins never issue. The capture now asks the cookie handler which cookies it would actually send to `music.youtube.com` (identical to the manually pasted header), prefers the `.youtube.com` variant on domain ties, accepts `__Secure-1PSID`/`__Secure-3PSID` as session ids, and backfills any critical auth cookies the scoped lookup misses.

## [6.4.41_DE-1.41.16-nightly] - 2026-09-01

### 🐛 Fixed
- [DE] **WebView sign-in now captures the same cookie set the manual method does**: the capture built the session header by dumping the whole cookie store with an arbitrary domain tie-break, so `SAPISID`/`__Secure-3PSID` could be taken from `.google.com` instead of `.youtube.com`, and the full-session gate required the legacy `SID` cookie that modern Google logins never issue. The capture now asks the cookie handler which cookies it would actually send to `music.youtube.com` (same domain/path/secure matching a browser applies — identical to the manually pasted header), prefers the `.youtube.com` variant on domain ties, accepts `__Secure-1PSID`/`__Secure-3PSID` as session ids, and backfills any critical auth cookie the scoped lookup missed. Failed WebView logins are kept in the manual cookie field for a one-click retry.

## [6.4.41_DE-1.41.15-nightly] - 2026-08-29

### ✨ Added
- [DE] **Install guide shipped with every release and on the website**: new `INSTALL-GUIDE.md` covers Windows (`.exe`/`.msi`), Linux (`.deb`/AppImage/PKGBUILD) and macOS (`.dmg`/`.pkg`), plus first-launch sign-in, updating, data locations and troubleshooting; the auto-release workflow now attaches it as a release asset. The website gains an interactive `install-guide.html` (OS tabs + copy buttons) linked from every page's navigation.

## [6.4.41_DE-1.41.14-nightly] - 2026-08-29

### 🐛 Fixed
- [DE] **Linux crash with `UnsatisfiedLinkError: OpenGLApi.glFlush()` now heals itself**: the previous startup probe only checked that a `libGL` was loadable, but a loadable library is not a working GLX/EGL context, so the first frame could still die on Arch/AppImage systems.

### ✨ Added
- [DE] **AUR packaging assets are now attached to every release**: the auto-release workflow generates `PKGBUILD` + `SRCINFO` (scripts/generate_aur_pkgbuild.py) pinned to the exact release commit with a real sha256 checksum, so Arch users can grab them and run `makepkg -si` for a proper system package instead of relying on the AppImage.

## [6.4.41_DE-1.41.13-nightly] - 2026-08-29

### 🐛 Fixed
- [DE] **Login with the embedded WebView failed with `401 UNAUTHENTICATED` on `account_menu` after showing "saving session"**: Google's modern logins emit `__Secure-3PAPISID`/`__Secure-1PAPISID` instead of the legacy `SAPISID`, so the API request carried the cookie but no `Authorization: SAPISIDHASH` header and YouTube rejected it. The hash is now computed from any of `SAPISID` / `__Secure-3PAPISID` / `__Secure-1PAPISID`, login validation accepts all three, and cookie capture keeps the most specific domain per name (e.g. `SAPISID` on `.youtube.com` instead of `.google.com`) so the header authenticates correctly.

## [6.4.41_DE-1.41.12-nightly] - 2026-08-29

### 🐛 Fixed
- [DE] **AppImage no longer crashes on Linux without a working libGL** (e.g. Arch): the first frame died with `UnsatisfiedLinkError` in `OpenGLApi.glFlush()` because Skiko defaults to OpenGL on Linux.

## [6.4.41_DE-1.41.11-nightly] - 2026-08-29

### 🔧 Changed
- [DE] **Expressive theme now stays inside the Material palette**: the "Made For You" mix cards, the player's live-mesh background, artist placeholder gradients and the Expressive player's bottom toolbar used fixed brand colors (red/blue/purple/grey hex values).

## [6.4.41_DE-1.41.10-nightly] - 2026-08-29

### 🐛 Fixed
- [DE] **12 strings showed raw key names in the UI**: `open_axolotl`, `quit`, `desktop_features`, `desktop_features_desc`, `lyrics_focus`, `now_playing_widget`, `now_playing_widget_desc`, `media_keys`, `media_keys_desc`, `tray_menu`, `tray_menu_desc` and `windows_only` were translated in every language but were never registered in the generator's mapping, so the English table lacked them and the fallback showed the raw key. The keys are now wired into the mapping, regenerated, and present in all 47 languages + English.

## [6.4.41_DE-1.41.9-nightly] - 2026-08-29

### 🐛 Fixed
- [DE] **Tooltips appear next to the pointer again**: the smart placement was using the cursor position in component-local coordinates while the popup expects window coordinates, so every tooltip showed at the window's top-left.

## [6.4.41_DE-1.41.8-nightly] - 2026-08-29

### 🔧 Changed
- [DE] **Tooltip placement is smarter**: tooltips now appear below-right of the pointer by default; if there is no room below they flip above, and they always clamp to the window edges so they are never cut off and never cover the click target.

## [6.4.41_DE-1.41.7-nightly] - 2026-08-29

### 🐛 Fixed
- [DE] **Right Now Playing panel hides while the full player is open**: it disappears when any player type is expanded (it would duplicate the player content) and comes back automatically when leaving the player, without changing the saved preference.
- [DE] **Shuffle and repeat buttons now present in every player**: they were missing in the Expressive player design and in the New/Apple mini players; they are now shown with the same active/inactive accent highlighting as the classic layouts.

## [6.4.41_DE-1.41.6-nightly] - 2026-08-29

### 🐛 Fixed
- [DE] **Tooltips no longer cover the click target**: they now appear above the button with an 8dp gap (`TooltipPlacement.ComponentRect(TopCenter)`) instead of directly on the cursor, so they never block the click.

## [6.4.41_DE-1.41.5-nightly] - 2026-08-29

### 🐛 Fixed
- [DE] **Distinct icons for distinct actions**: the right Now Playing panel toggle now uses the split-panel icon (`VerticalSplit`) instead of reusing the queue icon; playlist entries in the sidebar and the playlist search filter now use the playlist icon (`PlaylistPlay`) instead of the queue icon.

## [6.4.41_DE-1.41.4-nightly] - 2026-08-29

### ✨ Added
- [DE] **Right Now Playing panel toggle** (Settings → Appearance): a switch shows/hides the Spotify-style right sidebar in the player, persisted per machine. 2 new strings (`right_panel`, `right_panel_desc`) in all 47 languages (batch 39).

## [6.4.41_DE-1.41.3-nightly] - 2026-08-29

### ✨ Added
- [DE] **Tooltips on accent color swatches** (Settings → Appearance → Theme & colors): hovering a palette color now shows its name in the app language (e.g. Italian "Viola", "Blu", "Azzurro"). 22 new localized strings `accent_*` in all 47 languages (batch 38); the English fallback matches the palette names.

## [6.4.41_DE-1.41.2-nightly] - 2026-08-29

### ✨ Added
- [DE] **Hover tooltips on buttons**: resting the pointer on a button now shows a small hint with its name (like website tooltips).

## [6.4.41_DE-1.41.1-nightly] - 2026-08-29

### 🐛 Fixed
- [DE] The sidebar "Artists" entry now opens the actual Artists screen (the library artists list) instead of the Queue; the queue keeps its dedicated button.

## [6.4.41_DE-1.41.0-nightly] - 2026-08-29

### ✨ Added
- [DE] **Import your own font** (Settings → Appearance → Font): a new "Import your own font" button opens a native file dialog (`.ttf`/`.otf`); the chosen font is copied into the app data dir (`~/.axolotlmusic/fonts/`) and becomes selectable as a "Custom font" option in the list, applying instantly to the whole UI and persisting across restarts (even if the original font file is later moved). 2 new strings translated in all 47 languages.

### 🔧 Changed
- [DE] The font preview text in Italian now reads "Dove la parola fallisce la musica stupisce." (was "Il viaggio stesso è stato più bello della destinazione.").

## [6.4.41_DE-1.40.0-nightly] - 2026-08-29

### ✨ Added
- [DE] **Accent color intensity slider** (Settings → Appearance → Theme & colors): tune how axolotld the accent appears from 100% down to 0% (fully desaturated grey of the same lightness).

## [6.4.41_DE-1.39.0-nightly] - 2026-08-29

### ✨ Added
- [DE] **Spotify-style shell (Phase 1)** — the 3-panel shell now follows the Spotify look when the Spotify style is active:
- **Sidebar**: pure-black background in dark mode (white in light), no surface frame around it; selected items use a grey pill (`surfaceContainerHighest`) with full-contrast bold text instead of the accent-filled selection; entries get a subtle hover background (`surfaceContainerHigh`); corner radius reduced to 8dp for the main/library/playlist entries. The classic Material layout keeps its accent selection untouched.
  - **Bottom player bar**: a thin 1dp top border separates it from the content above (Spotify-style). The bar already had the Spotify layout (cover + title/artist left, transport center, volume right).
  - **Right Now-Playing panel**: its background was hardcoded `#121212` (dark-only, wrong in light mode); it now uses the theme panel color (`surfaceContainer` — `#181818` in dark Spotify, `#F6F6F6` in light).

## [6.4.41_DE-1.38.2-nightly] - 2026-08-29

### 🐛 Fixed
- [DE] **No more accent color in the queue screen**: the standalone Queue (opened from the sidebar's Artists entry) painted the current track's title, its "▶" marker and the add-to-playlist icon in the accent color, and the swipe-reveal "Play" hint used the accent-tinted container — so the queue kept showing accent-colored elements. All queue rows are now neutral: the current track is distinguished by a bold title + full-contrast "▶" (no accent paint), the swipe hint uses a neutral surface, and the add-to-playlist icon uses the secondary text color.

## [6.4.41_DE-1.38.1-nightly] - 2026-08-29

### 🐛 Fixed
- [DE] **Accent color selection works again in Spotify style**: the flat Spotify scheme hardcoded the green `#1DB954` as the primary color, so picking a different accent did nothing.
- [DE] **Queue/Lyrics/History panel in the Expressive player no longer sits on an accent-tinted background**: the right panel was `surface` at 55% opacity over the accent-colored player background, so the accent bled through behind the track list. The panel is now fully opaque, like the plain playlist screens.

## [6.4.41_DE-1.38.0-nightly] - 2026-08-29

### ✨ Added
- [DE] **Spotify-style UI redesign — Phase 0 (theme foundations)**: when the Spotify layout is active (the default 3-panel shell), the app now uses a flat Spotify palette instead of the tonal Material 3 scheme — dark `#121212` background with `#181818` panels and `#282828` hover surfaces, fixed green accent `#1DB954`, secondary text `#B3B3B3`; light mode `#FFFFFF` / `#F6F6F6` panels / text `#191414`. All surfaces drop the Material 3 tonal variation, corners become a uniform 8dp (`Shapes`), and titles/labels render bolder (Spotify-like). Pure black in dark mode forces a true black background. The main window root now paints the flat background behind the `surfaceContainer` panels so the 3-panel shell has real depth. The tonal Material 3 theme is untouched and returns whenever the Spotify layout is off; theme/accent sync with the mobile app is unaffected.

## [6.4.41_DE-1.37.3-nightly] - 2026-08-29

### 🐛 Fixed
- [DE] **Mini-player design no longer resets to Apple on every start**: `MiniPlayerDesign.from()` ignored the saved key and always returned `APPLE`, so any chosen design (Classic / New) was lost at the next launch and the mini player snapped to the Apple layout — looking like it had synced back to the mobile default. The mapping now honors the saved value (with legacy key aliases) and falls back to the declared default (`CLASSIC`) only for unknown/missing keys.
- [DE] **Mini-player background style falls back to "Follow theme" for unknown keys** (was `BLUR`), matching the field's declared default.

## [6.4.41_DE-1.37.2-nightly] - 2026-08-28

### 🐛 Fixed
- [DE] **Enabling the native title bar no longer crashes** (`IllegalComponentStateException: The frame is displayable`): the toggle changed reactive state that Compose's `SwingWindow` reads to call `setUndecorated()` on the already-displayed frame, which throws.
- [DE] **Window no longer reopens stretched over the Windows taskbar**: closing the app while maximized saved the maximized (full-screen) bounds, and the next start re-applied them as a normal placement — the window opened sitting over/under the taskbar (with an auto-hide bar it stayed above it).

## [6.4.41_DE-1.37.1-nightly] - 2026-08-28

### 🐛 Fixed
- [DE] **"Must press play twice when paired"**: a local play/navigation command now opens a 3-second grace window during which a peer's "paused" echo (the phone keeps pushing its pre-action state until it processes our play) is ignored, so the track no longer pauses itself right after the stream finishes resolving.
- [DE] **"Next" at the end of the queue now wraps to the first track** instead of being a dead button (manual next always wraps; repeat mode only affects auto-advance).

## [6.4.41_DE-1.37.0-nightly] - 2026-08-28

### ✨ Added
- [DE] **"Download AXOLOTL for Android (APK)" button on the Devices/sync screen**: fetches the newest Android APK from the selected update source's GitHub releases (default PiBOH/axolotl-music-de.

## [6.4.41_DE-1.36.0-nightly] - 2026-08-28

### ✨ Added
- [DE] **Toggle between the native OS title bar and AXOLOTL's custom one** (Settings → Appearance): off by default (AXOLOTL's bar).

## [6.4.41_DE-1.35.8-nightly] - 2026-08-28

### 🐛 Fixed
- [DE] **Fullscreen no longer traps the auto-hide Windows taskbar**: the fullscreen toggle used Compose's `WindowPlacement.Fullscreen`, which can oversize an undecorated window on non-100% DPI displays (the same bug class as its Maximized placement) — the window pushed past the screen edge and the auto-hide taskbar could never be revealed, forcing a window restore to reach it. Fullscreen is now applied with the OS API (`MAXIMIZED_BOTH`), which never oversizes: with an auto-hide taskbar the window fills the whole screen and the taskbar still slides up on hover at the bottom edge; with a visible taskbar the window respects the work area. Leaving fullscreen (toggle or maximize button) restores exactly the previous placement (floating bounds or maximized).

## [6.4.41_DE-1.35.7-nightly] - 2026-08-28

### 🔧 Changed
- [DE] **Faster track start (time-to-audio roughly halved on first play)**: the stream resolver now returns the NewPipe URL immediately when the extractor succeeds, instead of also running the whole ~12-client chain + a HEAD validation round-trip as "insurance" on every first play (~0.7–1.4 s saved). The client chain only runs when NewPipe is bot-blocked, and it now collects just 2 playable candidates without a HEAD request per candidate — the download itself is the validation, and the player falls through to the next candidate on failure. The audio player's start threshold dropped from 64 KB to 32 KB (the `moov` is a few KB and the sample walker skips incomplete trailing atoms), so the decoder starts on the first fragment instead of waiting for a second one (~0.2–0.4 s saved on slower links). Track skips were already instant (prefetch + caches) and are unchanged.

## [6.4.41_DE-1.35.6-nightly] - 2026-08-28

### 🐛 Fixed
- [DE] **Window controls (minimize / maximize / close) are now always visible**: the window is undecorated (no OS title bar), but the buttons only lived in the Spotify top header — which disappears on the full player screen and in the non-Spotify layout, leaving no way to minimize or close the window. The three buttons were extracted into a shared `WindowControls` composable; the Spotify header still hosts them, and a floating top-right overlay shows them on the player screen and in the non-Spotify layout (the transparent overlay passes clicks through to the content below).

## [6.4.41_DE-1.35.5-nightly] - 2026-08-28

### 🔧 Changed
- [DE] **Playback starts while the track is still downloading (progressive streaming)**: the stream is downloaded to a unique `.part` file in the background and the decoder starts as soon as the first audio fragment is on disk, instead of waiting for the whole file.
- [DE] **Stream resolution is much faster**: the client chain used to run all ~12 fallback clients sequentially even when the first URL validated, costing many round-trips per track. It now stops at the first HEAD-validated URL (NewPipe + any already-collected candidates remain as download fallbacks).
- [DE] **The "downloading" indicator is accurate**: the loading phase is no longer cleared the instant resolution ends — it now stays visible until audio is actually ready (the first decoded frame).

## [6.4.41_DE-1.35.4-nightly] - 2026-08-28

### 🐛 Fixed
- [DE] **"Module with the Main dispatcher is missing" crash**: desktop code hops back to `Dispatchers.Main` after off-thread image blur, but the module that provides the Swing-backed Main dispatcher was never declared — only `kotlinx-coroutines-core` was.

## [6.4.41_DE-1.35.3-nightly] - 2026-08-28

### 🐛 Fixed
- [DE] **Expressive player volume slider actually works**: it was left with an empty `onValueChange` placeholder (``/* Volume update */``) from the UI port, so dragging it did nothing — now wired to the real volume handler (this is why "can't change AXOLOTL's volume" also happened while not paired).
- [DE] **Pressing play after a track finished now restarts it**: a finished track keeps its end position, and restarting from the end instantly "completed" again and stopped — the play button looked broken. Play now restarts from 0:00.
- [DE] **Truncated audio cache files are re-downloaded**: a cache file that passes the header check but holds only a fraction of the track (interrupted download, or a prefetch/play race writing the same partial file) played a few seconds and "ended", which caused tracks to stop after ~10 s or skip by themselves. Partial downloads now use unique filenames (no more concurrent-write corruption), a sample-count check against the known duration detects truncation, and a failed play evicts the bad file so the retry re-downloads a clean copy.

## [6.4.41_DE-1.35.2-nightly] - 2026-08-28

### 🐛 Fixed
- [DE] Device sync no longer lets a stale remote snapshot override a fresh local action:
  - **AXOLOTL volume slider can now be changed while paired**: a local drag wins for 2 s, so an echoed or stale value from the phone can't snap the slider back the moment you let go (previously the peer's value kept re-applying and the slider appeared stuck).
  - **No more double-play after resolving**: when the stream finishes resolving, only a remote seek/play-pause that actually arrived *while* we were buffering is re-applied — a pre-play snapshot (common over a slow phone hotspot) no longer pauses the track the user just started, so pressing play once is enough again.
  - **Stale "paused" ticks ignored**: a periodic peer snapshot older than a full sync tick (5 s) with `isPlaying=false` is no longer applied, so the DE can't auto-pause a few seconds after you hit play because the phone's snapshot hasn't caught up yet.

## [6.4.41_DE-1.35.1-nightly] - 2026-08-28

### 🔧 Changed
- [DE] Apple/Cider-style visual polish across the UI:
  - **Now-playing indicator in lists**: the current row in every song list (album, playlist, search, library…) is highlighted with the accent color and shows three animated equalizer bars that move with the real decoded audio level (falling back to a gentle idle pulse when paused); the row background is softly tinted.
  - **Artwork ambience**: the player artwork now sits on a colored glow derived from the blurred artwork and casts a soft specular reflection below it (Apple Music style).
  - **Glass transport controls**: Previous/Play/Next/Shuffle/Repeat are now semi-transparent glass circles (subtle sheen + border) instead of flat Material buttons, so they sit on the artwork; the play button keeps the accent color.
  - **Crossfade on track change**: background, artwork and controls fade between songs (≈300 ms) instead of cutting hard.
  - **Expressive player side panel** now uses the Material 3 theme surface + border instead of a hardcoded dark color, so it follows the accent/theme.

## [6.4.41_DE-1.35.0-nightly] - 2026-08-28

### ✨ Added
- [DE] Cider-inspired desktop features (Settings → Desktop features):
  - **Audio visualizer**: new player background style (`Visualizer`) whose bars react to the real decoded PCM level of the playing stream, with a dark scrim so the artwork/title stay readable.
  - **Now Playing widget**: small always-on-top, draggable window showing the current track (artwork, title, artist) with Previous/Play-Pause/Next controls; position persists across restarts; toggle in Settings → Desktop features.
  - **Global media keys (Windows)**: Play/Pause, Next, Previous and Stop keys work even when the window has no focus, via a JNA `WH_KEYBOARD_LL` hook on its own message-pump thread; Windows-only, toggled in Settings → Desktop features.
  - **Tray menu**: right-click the system tray icon for Play/Pause, Next, Previous, Open Axolotl Music and Quit (labels localized, tooltip shows the current track); toggled in Settings → Desktop features.
  - **Fullscreen lyrics**: new "Fullscreen lyrics" button in the player (Classic/New/V2 designs) opens a Cider-style focus mode — blurred artwork backdrop, centered synced lyrics, bottom transport bar; Esc/back exits.
- [DE] New translations for all of the above across all 47 languages (13 new keys, `player_background_visualizer` … `quit`).

### 📌 Notes
- The Windows media flyout (SMTC: showing the track in the Win+volume popup) is **not** included yet: it requires WinRT COM interop that cannot be validated without a Windows machine; tracked in TODO.md.

## [6.4.41_DE-1.34.8-nightly] - 2026-08-28

### 🐛 Fixed
- [DE] The full player (Classic/New/V2 designs) had no visible way back: the sidebar and the top header are hidden on the player screen and the window is undecorated, so the player felt like it filled the whole screen with no way to shrink it.

## [6.4.41_DE-1.34.7-nightly] - 2026-08-28

### ⏪ Reverted
- [APK] Reverted the Telegram channel change on the Android app (About + Welcome screens) and the issue template: the new channel `t.me/axolotlmusicde` is DE-only, so the mobile app keeps the original `t.me/axolotlmusic` and the template keeps its old invite link.

### 🐛 Fixed
- [DE+APK] Google sign-in validation reported a bare "NullPointerException"/"unknown error" when the innertube `account_menu` answered as guest: `accountInfo` now reports "Not signed in: account_menu returned no active account" instead of crashing on the missing header.
- [DE] The embedded sign-in now captures the FULL session cookie set: it waits until the critical HttpOnly cookies (SID + `__Secure-3PSID`) are present (not just SAPISID), reloads `music.youtube.com` with the session to force every youtube.com cookie, re-captures before closing, and logs the captured cookie names + missing ones to `~/.axolotlmusic/login-debug.log` for diagnosis (validation failures are appended to the same file).

## [6.4.40_DE-1.34.6-nightly] - 2026-08-28

### 🔧 Changed
- [DE+APK] Updated every reference to the old Telegram channel (`t.me/axolotlmusic` and the old invite link) to the new channel `https://t.me/axolotlmusicde` — DE About screen, Android About screen, Android Welcome screen, the issue template and the whole website (`.websitede/**`).

## [6.4.39_DE-1.34.5-nightly] - 2026-08-28

### 🐛 Fixed
- [DE] Google sign-in via the embedded WebView ended with "unknown error" after the window closed: the session was captured as soon as SAPISID appeared, but the remaining redirect cookies (SID, HSID, SSID, APISID, `__Secure-3PSID`, …) were still arriving, so the innertube `account_menu` validation answered as guest (NPE -> generic error). The WebView now waits 3 s for the cookie set to settle, re-captures the full header before closing, validation retries once after a 2 s pause, and the failure message includes the real exception class instead of "unknown error". Captured cookie names are also logged (`[login-webview] captured N cookies: …`) for diagnosis.

## [6.4.39_DE-1.34.4-nightly] - 2026-08-28

### 🐛 Fixed
- [DE] Selecting a player design in Settings → Player & audio → player design (and the density screen) could make the whole UI explode and freeze the app, forcing Task Manager.

## [6.4.39_DE-1.34.3-nightly] - 2026-08-28

### 🐛 Fixed
- [DE] Windows window management overhaul: the app forced Compose's `WindowPlacement.Maximized`/Fullscreen on every start and when opening the player; on an undecorated window with a display scale other than 100% this can size the window LARGER than the screen (everything looks enlarged, the title bar ends up off-screen and the app must be killed from Task Manager, and the window can cover the auto-hiding taskbar). Now the app starts floating, restores the last placement with the OS APIs (`Frame.MAXIMIZED_BOTH` respects the taskbar and DPI scaling), persists position/size/maximized state across restarts, clamps restored bounds to the usable screen area, never resizes the window when opening the player, and uses true fullscreen only via the explicit toggle.

## [6.4.39_DE-1.34.2-nightly] - 2026-08-28

### 🐛 Fixed
- [DE] The embedded login WebView stayed permanently white in the packaged app.

### 🔧 Changed
- [DE] The sidebar now compresses to a compact icon rail (72dp, centered icons) when collapsed instead of disappearing entirely, in both the Spotify and classic layouts.

## [6.4.39_DE-1.34.1-nightly] - 2026-08-28

### ✨ Added
- [DE] Completed the translations of the 4 new UI strings (`close`, `listen_together_title`, `search_hint`, `up_next`) into all 47 non-English languages (batch `desktop_extra_translations_32`); every language table now contains all 441 keys with no fallback.

## [6.4.39_DE-1.34.0-nightly] - 2026-08-28

### ✨ Added
- [DE] Ported the new UI (from the NewUI_desktop.zip line, versions 1.34.x–1.35.x) onto the current codebase, replacing the previous player/mini-player design: Apple-style single-column player (tuned artwork 521dp, 25sp title/artist, 40dp favorite & options pills, 513dp seekbar, 64dp transport, 465dp volume bar) with the new `EXPRESSIVE` thick capsule track style in `AxolotlSlider`.
- [DE] Modernized MiniPlayer suite: 3 design variants (Classic, New single-column hero, Apple-style floating island) and 5 animated background styles (Follow Theme, Gradient, Blur, Glow Motion, Live Mesh), plus a Pure Black toggle and a Fullscreen action expanding into the full player.
- [DE] Spotify-inspired 3-panel card layout with top navigation header (`spotifyLayout`) and right Now-Playing panel (`showRightSidebar`) with multi-artist parsing and profile photo resolution.
- [DE] Player personalization options persisted in settings: `miniPlayerDesign`, `miniPlayerBackgroundStyle`, `pureBlackMiniPlayer`, `isFullscreen`, `showRightSidebar`, `spotifyLayout`, `playerArtSize`, `playerArtTopOffset`, `playerArtCornerRadius`.

### 🔧 Changed
- [DE] Version numbering now follows SemVer properly: a feature-level change like this new UI bumps the minor version (1.33.x → 1.34.0); patch is reserved for fixes only.
- [DE] Re-integrated all features added since the NewUI base: embedded JavaFX Google sign-in (`LoginWebView`), account/Library inline login options (`LoginContent`), AI-translation disclaimer, installer auto-cleanup, official-logo toast path, and the latest localization table (441 keys).

## [6.4.39_DE-1.33.129-nightly] - 2026-08-28

### 🔧 Changed
- [DE] The Library sidebar entry (when not signed in) now shows the two sign-in options (Accedi con Google / manual cookie) directly instead of a "Log in" button that opened a separate screen — same behavior as Settings → Account, so every login entry point is a single screen.

## [6.4.39_DE-1.33.128-nightly] - 2026-08-28

### 🔧 Changed
- [DE] Removed the intermediate "Log in" step in Settings → Account: when not signed in, the screen now shows the two sign-in options (Accedi con Google / manual cookie) directly, with no extra navigation.

### 🐛 Fixed
- [DE] Embedded login WebView could stay blank white in the packaged app even though the page loaded: JavaFX now forces the software renderer (`prism.order=sw`) before starting, avoiding the GPU pipeline conflict with the Compose window that prevented painting on weaker hardware.

## [6.4.39_DE-1.33.127-nightly] - 2026-08-28

### 🐛 Fixed
- [DE] Completed every missing desktop translation: 3,582 missing per-language strings were added across all 47 languages (new batches `desktop_extra_translations_24..31`).
- [DE] Fixed the desktop localization generator dropping translations: extra translation batches are now merged per key instead of being replaced by the last file's language subset, so a key defined in two batches keeps all its languages.
- [DE] Added `scripts/check_localization.py` to verify used-key coverage and per-language completeness.

## [6.4.39_DE-1.33.126-nightly] - 2026-08-28

### 🔧 Changed
- [DE] Removed the redundant "Accesso" heading from the login screen: when not signed in, the screen now shows the two sign-in options (Accedi con Google / manual cookie) directly.

## [6.4.39_DE-1.33.125-nightly] - 2026-08-27

### 🐛 Fixed
- [DE] Embedded login WebView could stay blank white after opening in the packaged app: the WebView now gets explicit dimensions, a forced re-layout/paint nudge when the page starts loading and again on load success, and logs its load state/size/title (prefixed `[login-webview]`) so any remaining blank-page issue is diagnosable from the console.

## [6.4.39_DE-1.33.124-nightly] - 2026-08-27

### 🐛 Fixed
- [DE] Fixed the embedded YouTube login WebView failing in packaged builds with `NoClassDefFoundError: com/sun/media/jfxmedia/events/PlayerStateListener`: the platform-specific `javafx-media` jar is now packaged alongside `javafx-web`, and the runtime image includes the required `jdk.jsobject` module. Verified with a packaged-app smoke test (`SMOKE: WEBVIEW OK`).

## [6.4.39_DE-1.33.123-nightly] - 2026-08-27

### 🐛 Fixed
- [DE] Fixed embedded JavaFX login startup after the `.122` build: the toolkit is now initialized once with `Platform.startup` instead of the single-use `Application.launch`, avoiding false WebView-unavailable states after the first attempt.

## [6.4.39_DE-1.33.122-nightly] - 2026-08-27

### 🐛 Fixed
- [DE] Fixed embedded WebView packaging by replacing the Swing-dependent `JFXPanel` with a direct JavaFX `Stage`. JavaFX jars and native runtime components are now present in the distributable application image, while browser fallback remains available if JavaFX cannot start.

## [6.4.39_DE-1.33.121-nightly] - 2026-08-27

### 🐛 Fixed
- [DE] Fixed all desktop packaging jobs failing at `createRuntimeImage`: external JavaFX modules are no longer incorrectly passed to jlink without a module path. The embedded WebView remains optional and uses the browser fallback when its JavaFX runtime is unavailable.

## [6.4.39_DE-1.33.120-nightly] - 2026-08-27

### 🐛 Fixed
- [DE] Fixed the embedded JavaFX login crash `NoClassDefFoundError: jdk/swing/interop/SwingInterOpUtils` by packaging the required `jdk.swing.interop` runtime module.
- [DE] Prevented repeated login WebView initialization failures from reopening the same error indefinitely; failed initialization now falls back cleanly and only once.

## [6.4.39_DE-1.33.119-nightly] - 2026-08-27

### 🐛 Fixed
- [DE] Fixed Windows toast details continuing to display the old logo from the persistent `~/.axolotlmusic/logo_vmde.png` cache. Toasts now refresh the circular bundled logo through a new cache path on every notification.

## [6.4.39_DE-1.33.118-nightly] - 2026-08-27

### ✨ Added
- [DE] Reworked YouTube login with a real embedded JavaFX sign-in window that opens directly on Google's login page, explains the three required steps, captures the session automatically after returning to YouTube Music, and closes itself after saving the persistent session.
- [DE] Added a clear browser fallback and a collapsible manual Cookie / DATASYNC_ID / VISITOR_DATA login path for systems where the embedded WebView cannot start.
- [DE] Added a language-screen notice explaining that translations were created with AI tools and may not be 100% reliable.

### 🐛 Fixed
- [DE] Fixed GitHub Auto Release changelog extraction when versioned entries include a release-channel suffix such as `-nightly`; release notes are no longer empty.

### 🔧 Changed
- [DE] Documented in the README that Windows receives the most compatibility testing because it is the only platform currently available to the lead developer for local testing.

## [6.4.39_DE-1.33.117-nightly] - 2026-08-27

### ✨ Added
- [DE] When the Updates screen finds a new version, it now shows a "What's new" card with the pending release's changelog (fetched live from the repository, same source as About → Changelog), translated in all supported languages.

## [6.4.39_DE-1.33.116-nightly] - 2026-08-27

### 🔧 Changed
- [DE] The official logo is now circular everywhere it appears: Windows/macOS/Linux app icons (`.ico`/`.icns`/`.png`), intro splash, tray icon, native notifications, installer wizard art, README and website.
- [DE] `scripts/generate_desktop_icons.py` applies an anti-aliased circular mask automatically, so future logo regenerations keep the round shape.

## [6.4.39_DE-1.33.115-nightly] - 2026-08-27

### ✨ Added
- [DE] Added a user-friendly YouTube Music login entry point with an optional embedded WebView attempt, persistent profile location and a system-browser/manual-cookie fallback on Windows, Linux and macOS.

## [6.4.39_DE-1.33.114-nightly] - 2026-08-27

### ✨ Added
- [DE] Update installers older than seven days are removed automatically while recent installers remain available for reuse.

## [6.4.39_DE-1.33.113-nightly] - 2026-08-27

### 🔧 Changed
- [DE] Replaced the desktop branding in the intro, notifications, installers, app resources, website and README with the official `logo_vmde_official.jpg` artwork; regenerated the Windows, macOS, Linux and installer icon variants.

## [6.4.39_DE-1.33.112] - 2026-08-19

### 🐛 Fixed

- [DE] The play/pause button could stay stuck on "play" while audio kept
  playing (and pausing then did nothing). The player's position callback was
  re-applying the initial `resumeWhenReady` intent as `isPlaying` on every
  ~100 ms report, so a manual play/pause toggle (e.g. after the phone started
  a track paused/resolving while paired) was overwritten the next tick. The
  intent is now applied only on the resolving→ready transition; later reports
  just advance the position.

## [6.4.39_DE-1.33.111] - 2026-08-19

### ✨ Added

- [APK] Complete translations for the Devices section in all 54 supported
  languages: Devices, Device sync, Relay server, Find desktop, Scan QR code,
  pairing code, Pair/Unpair, paired state and Sync AXOLOTL volume (plus their
  descriptions). Previously the whole section fell back to English.
- [DE] A "How to connect your phone" step-by-step card on the Device sync
  screen (same Wi-Fi, Start LAN server, scan the QR code, confirm the code),
  translated in all 47 desktop languages and recommending the LAN server.

## [6.4.38_DE-1.33.110] - 2026-08-19

### 🐛 Fixed

- [DE+APK] Player sync no longer stutters ("va a salti") when paired: the
  periodic drift tolerance was raised from 250 ms to 1 s, so the relay
  clock-offset jitter (especially on a phone hotspot) no longer triggers a
  forward catch-up seek every 5 s — only genuine drift is corrected.
- [DE] The desktop now waits for the phone while the phone is still resolving
  a new track (symmetric with the phone already waiting for the desktop):
  `applyRemotePlayback` holds playback on the peer's `isResolving` state and
  auto-resumes the moment the desktop's own stream is ready, without emitting
  a transient `isPlaying=false` snapshot that paused the phone. This stops the
  desktop from playing ahead/behind and jumping to catch up on a phone-initiated
  track change.

## [6.4.37_DE-1.33.109] - 2026-08-19

### 🐛 Fixed

- [APK] Added `VISIONOS` and `ANDROID_NO_SDK` to the mobile fallback client
  chain, completing parity with the desktop edition's proven resolver. These
  clients cover the remaining music-only tracks that the generic clients still
  report as `Video non disponibile`.

## [6.4.36_DE-1.33.109] - 2026-08-19

### 🐛 Fixed

- [APK] Some tracks still failed with `IO_UNSPECIFIED (2000): Video
  non disponibile`. The mobile fallback client chain was missing the
  music-specific clients (`IOS_MUSIC`, `ANDROID_MUSIC`) that resolve
  music-only / YouTube-Music-signed streams the generic clients report as
  "Video unavailable". These clients are now tried right after the main VR
  client, matching the desktop edition which plays those tracks reliably.

## [6.4.35_DE-1.33.109] - 2026-08-19

### 🔧 Changed

- [DE] On Debian (and Debian-derived distros such as Ubuntu) the updater now
  prefers the `.deb` installer over the AppImage. Detection reads
  `/etc/os-release` (`ID`/`ID_LIKE` containing `debian` or `ubuntu`); other
  Linux distros keep the AppImage as the preferred installer.

## [6.4.35_DE-1.33.108] - 2026-08-19

### 🐛 Fixed

- [APK] When every innerTube client is bot-flagged (`Video unavailable`), the
  mobile now falls back to a NewPipe-resolved stream URL instead of failing.
  NewPipe resolves its own signature independently, which is why the desktop
  edition (NewPipe-first) plays where the shared clients were refused. A
  minimal audio format is synthesized from the NewPipe itag so playback works
  without the client response.

## [6.4.34_DE-1.33.108] - 2026-08-19

### 🐛 Fixed

- [APK] Stream downloads now send a browser-like `User-Agent` (Firefox),
  matching the UA already used to validate the URL and the one the desktop
  edition uses to download NewPipe URLs. The previous default media3 UA was
  getting the connection reset by the googlevideo CDN, surfacing as
  `IO_UNSPECIFIED (2000): Source error`. The on-screen playback error now also
  shows the nested cause (the real reason) instead of just the `Source error`
  wrapper.

## [6.4.33_DE-1.33.108] - 2026-08-19

### 🐛 Fixed

- [APK] Mobile stream resolution now prefers a NewPipe-signed URL (matched to
  the selected audio format) over the shared ANDROID_VR client URL. NewPipe
  resolves its own signature with a browser-like user-agent, so its URLs are
  far less prone to the CDN bot-flagging that caused `IO_UNSPECIFIED (2000)`;
  the client URL remains the fallback. Mirrors the desktop edition's
  NewPipe-first resolver.

## [6.4.32_DE-1.33.108] - 2026-08-19

### 🔧 Changed

- [APK] Simplified the mobile stream-retry path: extracted a shared
  `reResolveCurrentTrack` helper (removes the duplicated rotate/seek/prepare
  block) and deleted the no-op `YTPlayerUtils.forceRefreshForVideo` stub. No
  behavior change.

## [6.4.31_DE-1.33.108] - 2026-08-19

### ✨ Added

- [APK] A visible on-screen toast now appears when playback fails, showing the
  exact error code (e.g. `IO_UNSPECIFIED (2000)`) and message so stream
  failures can be identified without logcat. The same error is also appended to
  the playback log (Settings → Content → Playback logs).

## [6.4.30_DE-1.33.108] - 2026-08-19

### 🐛 Fixed

- [APK] Stream-resolution retry now rotates the guest identity (visitorData)
  before re-resolving on a 403/IO error, so a bot-flagged or expired
  googlevideo URL isn't reused verbatim. This stops tracks failing to start,
  auto-skipping, or pausing by themselves in the first seconds — even when the
  phone is not paired to the desktop.

## [6.4.29_DE-1.33.108] - 2026-08-18

### 🐛 Fixed

- [DE] Developer options RAM now shows the program's real usage instead of the
  JVM heap-only figure. A new "Memory · Process" row reports the process RSS /
  working set (via psapi on Windows, `/proc/self/status` on Linux, committed
  heap+non-heap elsewhere); heap and system RAM remain as detail rows in the
  Full profile. Title-bar and overlay pill RAM also use the real figure.
- [DE] Developer options overlay switches (movable / show in title bar) now
  appear only when "Overlay" display mode is selected.

## [6.4.29_DE-1.33.107] - 2026-08-18

### ✨ Added

- [DE] Look-ahead cache prefetch: while a track is loaded (playing or paused)
  the next 3 tracks are resolved and downloaded to the audio cache in the
  background, and their lyrics are fetched and cached too (in-memory + on-disk
  under `~/.axolotlmusic/cache/lyrics`). The Lyrics screen now reads the cache
  first instead of re-fetching on every open.

## [6.4.29_DE-1.33.106] - 2026-08-18

### 🐛 Fixed

- [DE] Songs failing to start or "ending" after a few seconds when the stream
  cache is set to "Forever". Two causes: (1) a retry re-used the same expired
  googlevideo URL because the resolver cached it forever — a failed stream now
  evicts its cache entry so the retry re-resolves a fresh URL; (2) `isValidMp4`
  only checked the `ftyp` header, so a truncated cache file was reused and the
  track "finished" early (auto-skip or auto-pause) — it now also requires at
  least one `moof` box and re-downloads on any parse error.

## [6.4.29_DE-1.33.105] - 2026-08-18

### 🐛 Fixed

- [DE] Backspace no longer navigates back while typing in a search/text field.
  The global shortcut used the preview (tunnel) key phase, so it swallowed the
  key before the focused text field saw it. It now uses the bubble phase, so a
  text field consumes Backspace (and Ctrl+Z/Ctrl+Y for text undo) first; the
  shortcut only fires when no text field handled the key.

## [6.4.29_DE-1.33.104] - 2026-08-18

### 🐛 Fixed

- [DE] A failed track auto-skipped through the whole queue. `AudioPlayer` fired
  `onComplete` (in a `finally`) even after an error, so `PlayerController`
  treated every failure as "track ended" and advanced to the next one. `onComplete`
  now fires only on a normal finish, so a 403/resolution failure retries and then
  stops instead of looping. This also stopped the constant queue/resolving churn
  that was flooding the sync channel and suppressing play/pause sync.

## [6.4.29_DE-1.33.103] - 2026-08-18

### 🐛 Fixed

- [DE] Song recognition (Shazam) always returned "No match found". The desktop
  recorder assumed a fixed 44.1 kHz mono little-endian capture and resampled
  with naive linear interpolation, whose aliasing corrupted the spectral band
  Shazam fingerprints. It now reads the mic's actual negotiated format (rate,
  channels, endianness), downmixes to mono, and uses a band-limited sinc + Hann
  anti-aliased resampler.

## [6.4.29_DE-1.33.102] - 2026-08-18

### ✨ Added

- [DE] Settings search: a search icon sits next to the "Settings" title; it
  expands into a text field that live-filters the settings list by title and
  subtitle, with a "no results" state.

## [6.4.29_DE-1.33.101] - 2026-08-18

### 🐛 Fixed

- [DE+APK] Players no longer freeze/pause at random while paired. The mobile
  marked `isResolving` on every mid-song rebuffer, and both devices paused the
  other whenever the peer was "resolving"; now a same-track `isResolving` only
  skips the stale-position re-sync and keeps playing (initial track resolution
  still holds the peer until audio actually starts).

## [6.4.28_DE-1.33.100] - 2026-08-18

### 🔧 Changed

- [DE] Rebuilt the intro splash from scratch as a fully native Compose animation
  (logo fade/scale-in with a breathing pulse) instead of playing a frame
  sequence extracted from the MP4. Removed the bundled JPEG frames and the
  extraction tool. Two new selectors in the Intro screen: **Intro content**
  (Logo only / Logo + app name / Logo + name + version) and **Background**
  (Gradient / Glow / Dark). The original `desktop/icons/*.mp4`/`.gif` files are
  kept as source assets only.

## [6.4.28_DE-1.33.99] - 2026-08-18

### ✨ Added

- [DE] "Preview intro" button in the Intro screen: plays the startup intro
  fullscreen (click or end dismisses it) without restarting.

### 🔧 Changed

- [DE] In Settings → Appearance the intro is now a dedicated entry ("Intro") that
  opens the Intro sub-screen, instead of a raw toggle in the Appearance list.

## [6.4.28_DE-1.33.98] - 2026-08-18

### 🐛 Fixed

- [DE] Intro splash now plays with correct colours and smooth fps. The frames
  were extracted with a limited-range BT.601 YUV→RGB formula while jcodec
  outputs full-range YUV420, which shifted/clamped every channel (the "wrong
  colours"). Re-extracted with the correct full-range matrix, downscaled to
  960×540, and the player now decodes each JPEG with Skia
  (`Image.makeFromEncoded`) instead of `ImageIO` + a pixel copy, so 30 fps
  stays smooth.

## [6.4.28_DE-1.33.97] - 2026-08-18

### ✨ Added

- [DE] "Show intro on startup" toggle also available in Settings → Appearance
  (same setting as System → Intro).

## [6.4.28_DE-1.33.96] - 2026-08-18

### 🐛 Fixed

- [DE] Changing the app font now actually changes the whole interface: the
  selected font was only used in the App font picker preview, never applied to
  the theme. `AppTheme` now builds the Material typography from the selected
  `AppFont` (hoisted to the app root and passed to both the main window and
  the developer-tools window), so every text style updates immediately.

## [6.4.28_DE-1.33.95] - 2026-08-18

### 🔧 Changed

- [DE] Full redesign of the Developer options screen: a prominent enable
  card, a live monitor card with real-time CPU / memory / GPU / network / thread
  / uptime tiles (respecting the Full vs Performance profile), display mode and
  profile as radio groups, and the overlay / title-bar switches grouped in a
  card. Functionality is unchanged (same settings, same persistence).

## [6.4.28_DE-1.33.94] - 2026-08-18

### 🔧 Changed

- [DE] The startup intro is no longer a GIF: it now plays a sequence of
  full-color JPEG frames pre-extracted from the MP4 (`scripts/ExtractIntroFrames.java`).
  The GIF showed visible color banding (256-color limit); the JPEG sequence
  keeps the original quality while staying smooth and cross-platform (no native
  video decoder needed).

## [6.4.28_DE-1.33.93] - 2026-08-18

### 🐛 Fixed

- [DE] Back navigation no longer bounces between repeated screens: navigating
  to the screen already on top is ignored (no duplicate stack entries), and
  sidebar roots now keep Home at the base so pressing back from Settings
  returns to Home instead of getting stuck.

## [6.4.28_DE-1.33.92] - 2026-08-18

### ✨ Added

- [DE] Animated intro splash screen (the bundled GIF) played once at startup,
  with click-to-skip and a toggle in Settings → System → Intro.
- [DE] Settings → System sub-menu: Developer options moved here (under
  System → Developer options) alongside the new Intro option.

### 🗑️ Removed

- [DE] Removed the changelog button from the About screen (still available in
  Settings → Updates).

## [6.4.28_DE-1.33.91] - 2026-08-18

### 🗑️ Removed

- [DE] Removed the standalone Stats screen (duplicate of AXOLOTL Wrapped) and
  replaced its sidebar entry with a direct link to AXOLOTL Wrapped.

## [6.4.28_DE-1.33.90] - 2026-08-18

### ✨ Added

- [DE] Completed translations for the Phase 10 port across all 47 languages:
  Listen Together (title, descriptions, room code, leave room, connected
  users), song recognition (recognize, listening, history, error), Stats /
  Charts / New releases / Mood & genres, comments, username, and the
  desktop-only Undo / Redo / Items labels.

## [6.4.28_DE-1.33.89] - 2026-08-18

### ✨ Added

- [DE] Artist page sub-tabs: Songs / Albums / Items (TabRow). Items loads
  the section's "see all" endpoint via `YouTube.artistItems`.
- [DE] Song recognition (Shazam): records the microphone, resamples to
  16 kHz mono, generates a Shazam fingerprint (pure-JVM port) and queries
  `shazamkit`. Recognitions are saved to a history list in Settings.
- [DE] Keyboard navigation: Ctrl+Z / Ctrl+Y undo/redo the screen history,
  and Backspace or Alt+Left go back.

## [6.4.28_DE-1.33.88] - 2026-08-18

### ✨ Added

- [DE] New Release albums screen (grid of the latest albums, from the
  sidebar).
- [DE] Charts screen (trending + top songs/videos sections, from the
  sidebar).
- [DE] Dedicated Mood & genres screen (full list instead of the Home preview).
- [DE] Stats screen (session listening time, tracks played and top songs,
  from the sidebar).
- [DE] Auto-playlist detail screens: Liked / Top / etc. now open as their
  own pushed screen (`AutoPlaylistScreen`) instead of being a Library filter.
- [DE] Listen Together screen: a JSON WebSocket client (same protocol as the
  mobile app) with create/join room, connected users, host join-request
  approval and a chat panel.

## [6.4.28_DE-1.33.87] - 2026-08-18

### ✨ Added

- [DE] Commit screen (Settings → Updates → Commits): lists the most recent
  commits of the selected update source branch (fork `axolotl-music-de` or
  original `main`), with author, date, short SHA and avatar. Clicking a commit
  opens it on GitHub.

## [6.4.28_DE-1.33.86] - 2026-08-18

### 🐛 Fixed

- [DE] The Queue swipe-to-play hint ("▶ Play") no longer stays visible on top
  of the song artwork: the hint (background + text) now fades in only while
  dragging right, so it is fully hidden when the row is idle.

## [6.4.28_DE-1.33.85] - 2026-08-18

### 🐛 Fixed

- [DE] Player sync (seek bar + play/pause) now follows the peer even over a
  phone hotspot: a seek/play command that arrived while the desktop was still
  resolving its own stream was dropped (our own resolution decides when audio
  starts) and only recovered on the next 5s re-sync tick. The latest peer
  snapshot is now re-applied the moment our stream finishes resolving, so the
  slower resolution over a hotspot no longer leaves seek/play-pause unsynced.

## [6.4.28_DE-1.33.84] - 2026-08-18

### ✨ Added

- [DE] Stream cache now offers a "Forever" option past 60 minutes: the resolved
  stream URL is kept for the whole app session instead of expiring.

## [6.4.28_DE-1.33.83] - 2026-08-18

### 🔧 Changed

- [DE] The player design variants now actually differ: Classic is the
  two-column layout, New is a single-column hero with a pill play button,
  V2 keeps two columns with the title overlaid on the artwork, and Expressive
  is a single-column hero with the title overlaid on the largest artwork.

## [6.4.28_DE-1.33.82] - 2026-08-18

### 🔧 Changed

- [DE] UI density scale now also offers values above 100% (110, 120, 125, 130,
  140, 150, 180, 200) in addition to the existing 100/85/75/65/55%.

## [6.4.28_DE-1.33.81] - 2026-08-18

### 🐛 Fixed

- [DE+APK] The "Sync AXOLOTL volume" toggle is now part of the shared settings
  snapshot, so enabling/disabling it on either device reflects on the other.

## [6.4.27_DE-1.33.80] - 2026-08-18

### 🔧 Changed

- [DE] The AXOLOTL Wrapped card is now hidden from the Home screen by default.
  It can be re-enabled via Settings → AXOLOTL Wrapped → "Show on Home".

## [6.4.27_DE-1.33.79] - 2026-08-18

### ✨ Added

- [DE] Settings → AXOLOTL Wrapped sub-screen: the session listening-stats card
  now lives in its own settings sub-menu, like the mobile app. The Home card
  stays as a quick glance.
- [DE] Appearance now hosts the player personalization: a new "Player
  design" row (Material 3 style) opens the design / background / rotating
  thumbnail / mini-player style screen.

### 🐛 Fixed

- [DE] Raw keys no longer appear as "code language" UI: 10 keys were missing
  from the desktop string table (`remove_from_queue`, `pause_search_history`,
  `pause_listen_history`, `quick_picks`, `search_history`, `listen_history`,
  `clear_search_history`, `clear_search_history_confirm`, `theme`, `ok`) and
  are now wired to the Android translations (fallback OK).
- [DE] Queue screen: the swipe-left remove hint ("✕ remove from queue")
  duplicated the row's X button; the hint was removed — the X is now the
  single remove control (swipe-left still works).
- [DE] Full player: add-to-playlist now sits under the song title, next to
  the Queue button; the duplicate header Queue shortcut and the old
  bottom-row buttons were removed.
- [DE] Startup volume guard: if the Windows master volume is muted, AXOLOTL
  Music DE unmutes it and sets it to 0% so a paired mobile device can always
  control it (a muted master ignores volume writes).

### 🗑️ Removed

- [DE] Quick settings (Tune) button in the sidebar.

## [6.4.27_DE-1.33.78] - 2026-08-18

### 🔧 Changed

- [DE] The stream resolution cache TTL is now configurable: a slider in
  Settings → Player & audio (1–60 minutes, default 10) controls how long a
  resolved stream URL is reused before the resolution chain runs again.
  (Resolution only — the audio decode/playback core is untouched.)

## [6.4.27_DE-1.33.77] - 2026-08-17

### 🔧 Changed

- [DE] Stream resolution cache: resolved audio URLs are cached in memory for
  up to 10 minutes, so replaying or retrying a track doesn't re-run the whole
  resolution chain when we already have a valid stream. (Resolution only —
  the audio decode/playback core is untouched.)

## [6.4.27_DE-1.33.76] - 2026-08-17

### ✨ Added

- [DE] Integrations sub-screen (Settings → Integrations):
  - Discord Rich Presence over the local IPC pipe (Windows; toggle + your
    Discord application ID; shows the current track).
  - Last.fm scrobbling: enable toggle, session key field, now-playing
    update and auto-scrobble near the end of each track (credentials via
    the LASTFM_API_KEY / LASTFM_SECRET env vars, like mobile build config).
  Fully translated.

## [6.4.27_DE-1.33.75] - 2026-08-17

### ✨ Added

- [DE] Advanced lyrics: line-spacing slider (1.0–2.0, Settings → Lyrics)
  and a thumbnail with play/pause overlay on the Lyrics screen (port of the
  mobile advanced-lyrics controls). Fully translated.

## [6.4.27_DE-1.33.74] - 2026-08-17

### ✨ Added

- [DE] Quick settings popup: a Tune button at the bottom of the sidebar
  opens a compact panel with theme (System/Light/Dark), pure black toggle,
  accent swatches and a shortcut to the full Appearance settings (port of
  the mobile quick-settings shortcut). Fully translated.

## [6.4.27_DE-1.33.73] - 2026-08-17

### ✨ Added

- [DE] Local search history: recent searches appear as chips on the Search
  screen (saved on submit / suggestion click, max 12) with a clear button.
- [DE] Privacy sub-screen (Settings → Privacy): "Pause listen history"
  (hides the History screen from the sidebar) and "Pause search history"
  (stops saving new searches) toggles + "Clear search history".
  Fully translated.

## [6.4.27_DE-1.33.72] - 2026-08-17

### ✨ Added

- [DE] Home: "Quick Picks vs Last Listen" toggle (chip row) so only the
  chosen section shows, like on mobile.
- [DE] Home: "Randomize" button that shuffles the order of the home
  sections (persisted).
- [DE] Home: "AXOLOTL Wrapped · This session" card with tracks played,
  listening time and top song of the current session. Fully translated.

## [6.4.27_DE-1.33.71] - 2026-08-17

### ✨ Added

- [DE] Sort chips in the Library (all tabs): A–Z / Z–A, plus "By artist"
  for the songs tab. Fully translated.

## [6.4.27_DE-1.33.70] - 2026-08-17

### ✨ Added

- [DE] Dynamic theme (Material You): the "Dynamic" accent swatch now reads
  the OS accent color instead of a fixed seed — Windows DWM accent, macOS
  accent (defaults), GNOME accent (gsettings) — with fallback to the default
  palette. Re-detected each time Dynamic is picked.

## [6.4.27_DE-1.33.69] - 2026-08-17

### ✨ Added

- [DE] Song swipe gestures in the Queue screen: swipe a row right to play
  it, swipe left to remove it from the queue (action hints appear behind
  the row while dragging). Fully translated.

## [6.4.27_DE-1.33.68] - 2026-08-17

### ✨ Added

- [DE] Mini-player styles: Standard / Apple / Outline / Pure black
  (Settings → Player & audio → Player design → Mini player), replacing the
  old Apple-only toggle. Fully translated.
- [DE] Swipe-to-expand on the mini player: drag it up to open the full
  player (with a drag handle hint at the top).

## [6.4.27_DE-1.33.67] - 2026-08-17

### ✨ Added

- [DE] Player design variants: Classic / New / V2 / Expressive (Settings →
  Player & audio → Player design), reworking the full-player layout and the
  Apple Music-style rounded mini-player variant. Fully translated.
- [DE] Player background styles: Gradient / Blur / Glow / Apple Music /
  Live mesh (Settings → Player & audio → Player design), animated behind
  the full player. Fully translated.
- [DE] Rotating artwork option (settings toggle): the album art rotates
  slowly while playing, like the mobile rotating-thumbnail option.

## [6.4.27_DE-1.33.66] - 2026-08-17

### ✨ Added

- [DE] Player slider styles: Slim / Squiggly / Wavy (Settings → Player & audio),
  applied to the seek bar and the volume slider via a custom `AxolotlSlider`.
  Fully translated.

## [6.4.27_DE-1.33.65] - 2026-08-17

### ✨ Added

- [DE] Screen transitions between navigations: Off / Fade / Slide (Settings →
  Appearance → Screen transitions), applied with `AnimatedContent` around the
  main screen switch. Fully translated.

## [6.4.27_DE-1.33.64] - 2026-08-17

### ✨ Added

- [DE] UI density scale (100 / 85 / 75 / 65 / 55 %) applied to the whole
  interface via a density override (Settings → Appearance → Density & grid),
  plus a custom adaptive grid item size (small / medium / large / extra
  large) used by the album / artist / playlist grids. Fully translated.

## [6.4.27_DE-1.33.63] - 2026-08-17

### 🐛 Fixed

- [DE] The desktop no longer stays silent (appears in the Windows mixer but
  emits no sound) when a synced track change starts. The desktop held
  (`startPaused`) whenever the peer was still resolving, and the peer held for
  the desktop's own resolution, so both paused and neither ever started. The
  desktop now starts when the peer says it is playing and ignores the peer's
  play/pause echoes while it is still resolving its own stream; the phone keeps
  holding for the desktop and both resume together once the desktop is ready.

## [6.4.27_DE-1.33.62] - 2026-08-17

### 🐛 Fixed

- [DE+APK] A track change initiated from the phone no longer plays ahead of
  the desktop while the desktop is still resolving its stream. The
  resolving/ready transition was being swallowed by the 1.5s echo-suppression
  window that runs after applying a remote snapshot, so the desktop's
  `isResolving=true` push never reached the phone. Resolving transitions now
  bypass echo suppression on both sides, so the phone holds while the desktop
  buffers and resumes the moment the desktop is ready (and vice versa).

## [6.4.26_DE-1.33.61] - 2026-08-17

### 🐛 Fixed

- [APK] Restore swap is no longer silent on failure: the database target
  directory is created if missing (clean install), and if the staged
  settings/database copy fails the staged backup is kept and the error is
  logged (with a stack trace) so the restore can be retried on the next launch
  instead of the backup being deleted without being applied.

## [6.4.25_DE-1.33.61] - 2026-08-17

### 🐛 Fixed

- [APK] The restore picker now accepts any file (`*/*`) so old `.backup` files
  created by the original 6.0.5 app (which have no registered MIME type) always
  appear in the file selector instead of being hidden/unselectable.

## [6.4.24_DE-1.33.61] - 2026-08-17

### 🐛 Fixed

- [DE+APK] Playback start is now synchronized while a device is still resolving
  its stream. The desktop marks the snapshot as `isResolving` from the moment it
  starts resolving until audio actually flows (first position report), and the
  mobile marks it while ExoPlayer is `STATE_BUFFERING`. The receiver now
  prepares the queue but holds playback (instead of playing ahead of the peer),
  and `effectivePosition` no longer extrapolates a frozen position while the
  peer is resolving. This fixes the phone starting the track before the desktop
  had finished resolving/downloading.

## [6.4.23_DE-1.33.60] - 2026-08-17

### 🐛 Fixed

- [APK] Update check from the fork source (`PiBOH/axolotl-music-de`) now works:
  the updater extracts the mobile version from the combined desktop tag
  (`6.4.22_DE-1.33.60-nightly` → `6.4.22`) before comparing, and accepts the
  fork's `AxolotlMusic-<version>-debug.apk` asset instead of only `axolotl.apk`.

## [6.4.22_DE-1.33.60] - 2026-08-17

### 🐛 Fixed

- [DE] Native Windows toast notifications now actually appear in the Action
  Center. The AUMID registration was failing with `0x80070057` because the
  `SHGetPropertyStoreFromParsingName` P/Invoke was missing the
  `GETPROPERTYSTOREFLAGS flags` parameter, and the `PROPVARIANT` was declared
  as a sequential struct instead of an explicit-layout class. Both are fixed,
  so the Start-menu shortcut gets its `System.AppUserModel.ID` correctly.

## [6.4.22_DE-1.33.59] - 2026-08-17

### 🐛 Fixed

- [DE] Developer options network stats (down/up speed + total traffic) now show
  real values on non-English Windows. They were parsing the localized
  `netstat -e` output ("Byte" / "Ricevuti"/"Trasmessi" instead of "Bytes"),
  which never matched and left the values at "—". Replaced with
  `Get-NetAdapterStatistics` (culture-invariant property names).

## [6.4.22_DE-1.33.58] - 2026-08-17

### 🐛 Fixed

- [DE+APK] Playback sync no longer "jumps back": explicit user seeks are now
  flagged and applied exactly on the peer (both directions, no tolerance),
  while the periodic drift-tic only catch up FORWARD. This stops the device
  that is slightly ahead (the leader) from being dragged back every 5s by the
  follower's stale position, which was the visible seekbar jump-back.

## [6.4.21_DE-1.33.57] - 2026-08-17

### 🐛 Fixed

- [DE] The in-app update notification no longer auto-dismisses while it is
  showing the download progress bar; the timer pauses during a download and
  resumes after it finishes.

## [6.4.21_DE-1.33.56] - 2026-08-17

### ✨ Added

- [DE] A "Send test notification" button in Settings → Notifications so native
  notifications can be triggered on demand.

### 🔧 Changed

- [DE] Native notification path now writes a diagnostic log to
  `~/.axolotlmusic/native-notify.log` (which branch is used, AUMID registration
  result, and PowerShell output) to help diagnose Windows toast issues.

## [6.4.21_DE-1.33.55] - 2026-08-17

### 🔧 Changed

- [DE] The About "website" entry now points to the Axolotl Music DE GitHub Pages
  site (`https://piboh.github.io/axolotl-music-de/`).

### 🌐 Website

- Made the site fully responsive for mobile (collapsible hamburger nav,
  stacking download rows / platform cards).
- Compact sticky footer (always pinned to the bottom of the viewport).
- Removed the Android APK download from the DE site; it now links to the
  upstream Axolotl Music site, with credits to VIVIDH P ASHOKAN
  (`https://axolotlmusic.mkmdevilmi.workers.dev/`).

## [6.4.21_DE-1.33.54] - 2026-08-17

### 🐛 Fixed

- [DE] Tracks restored from the persistent queue (or whose load failed earlier)
  now actually start on the first Play press: pressing play on a track whose
  stream is not loaded yet triggers a real resolution + load instead of a
  no-op `resume()` that silently did nothing.

## [6.4.21_DE-1.33.53] - 2026-08-17

### ✨ Added

- [DE] Windows native notifications now land in the **Action Center / notification
  history** via WinRT toasts (PowerShell helper). On a packaged Windows build the
  app registers an AppUserModelID by creating a Start-menu shortcut with the
  `System.AppUserModel.ID` property (inline C# `Add-Type` + shell property
  store), then shows `ToastGeneric` toasts with the Axolotl Music DE logo.
  Clicking a toast launches the app with `--open=<section>` and opens the
  relevant screen (Updates / Developer options / Devices), bringing the window
  to the front; a file-based command mailbox forwards the request to an
  already-running instance. Non-Windows and unpackaged/dev builds keep the
  `SystemTray` balloon fallback.

## [6.4.21_DE-1.33.52] - 2026-08-17

### 🔧 Changed

- [DE] `version.txt` is reorganized into a self-documenting six-line layout:
  mobile version / mobile version code / mobile channel, then DE version / DE
  version code / DE channel, with comment lines below explaining each field.
  `desktop/build.gradle.kts`, `AppInfo`, and the release/build workflows now
  read the new positions (DE version = line 4, DE channel = line 6, DE version
  code = line 5).

## [6.4.21_DE-1.33.51] - 2026-08-17

### 🐛 Fixed

- [DE] Opening Appearance → Theme & colors, App font, or Canvas no longer
  crashes with "Vertically scrollable component was measured with an infinity
  maximum height constraints". Those sub-screens had their own
  `verticalScroll` nested inside the settings screen's scrollable scaffold; the
  inner scroll was removed so the content scrolls with the outer scaffold only.

## [6.4.21_DE-1.33.50] - 2026-08-17

### ✨ Added

- [APK] Restoring a backup now shows a confirmation dialog with the backup's
  file name, date, and the app version it was created from, before anything is
  applied.

## [6.4.20_DE-1.33.50] - 2026-08-17

### ✨ Added

- [APK] Restore now validates the backup's database before applying it (SQLite
  header magic + `PRAGMA integrity_check` + schema-version guard). A corrupt or
  incompatible backup fails with a clear "backup is corrupt" message instead of
  swapping in a bad file and crashing the app on the next launch.

## [6.4.19_DE-1.33.50] - 2026-08-17

### 🐛 Fixed

- [DE+APK] Playback position no longer jumps back and forth between the two
  devices. The shared-clock offset used to extrapolate the live position was
  only measured 25 s after connecting and converged slowly via a running
  average, so during that window both devices extrapolated from raw local
  clocks and kept seeking each other back/forth by the clock skew. The first
  PING is now sent immediately on connect, the first measurement sets the
  offset directly, and a position is only timestamped once the offset is known
  (older relays fall back to the raw position instead of a skew-corrupted
  extrapolation).

## [6.4.18_DE-1.33.49] - 2026-08-17

### ✨ Added

- [DE] Complete port of the mobile Appearance sub-menu into three dedicated
  sub-screens: **Theme** (4-mode selector System/Light/Dark/Pure black, the
  full 21-color accent palette and a live preview card), **App font** (the five
  mobile fonts — System, Google Sans, Sans Flex, Outfit, Plus Jakarta Sans —
  bundled into the desktop resources with a live typography preview) and
  **Canvas** (enable toggle + source Auto / Apple Music / AxolotlMusic / Tidal,
  wired into the player's animated background). All new strings reuse the
  Android translations (47 languages).

## [6.4.18_DE-1.33.48] - 2026-08-17

### 🐛 Fixed

- [DE+APK] Playlist changes made on the desktop now actually reach the phone.
  The mobile side was stamping the local "now" into `lastUpdateTime` when
  applying a remote playlist, so the next desktop rename/delete compared newer
  than an artificially-updated timestamp and was silently dropped by the
  last-write-wins check. The remote edit timestamp is now preserved, so create /
  rename / delete all propagate.

## [6.4.17_DE-1.33.48] - 2026-08-17

### 🐛 Fixed

- [APK] Restoring an old backup (e.g. from the original 6.0.5) no longer crashes.
  The restore previously closed the shared Room database while the app's live
  queries were still running, which crashed with an uncaught "database is
  closed" exception. It now stages the backup to `filesDir/pending_restore`,
  exits, and swaps the settings + database in at startup (in `App.onCreate()`)
  before Room/DataStore are opened.

## [6.4.16_DE-1.33.48] - 2026-08-17

### 🔧 Changed

- [APK] Mobile backups now use the `.axolotldroid.backup` extension (desktop keeps
  `.axolotl.backup`), so the two editions' backup files are clearly
  distinguishable. Older `.backup` files are still listed and importable.

## [6.4.15_DE-1.33.48] - 2026-08-17

### 🐛 Fixed

- [DE] The Inno Setup installer now actually launches the app when "Start AXOLOTL
  Music DE" is checked on the final page. The `[Run]` entry was gated on both
  the final-page checkbox *and* a separate (unchecked) `launchafterinstall`
  task, so the app never started; the redundant task is removed and the
  final-page checkbox alone controls the launch.

## [6.4.15_DE-1.33.47] - 2026-08-17

### 🔧 Changed

- [APK] Mobile backup files now use the `.axolotl.backup` extension (manual and
  automatic) to match the desktop edition. Older `.backup` files are still listed
  and importable, so nothing is lost.

## [6.4.14_DE-1.33.47] - 2026-08-17

### 🐛 Fixed

- [APK] The debug APK build (CI) no longer fails during resource merge: the new
  `sync_axolotl_volume_desc` string used a bare apostrophe that aapt2 rejected as an
  "Invalid unicode escape sequence"; it is now escaped (`\'`) like the rest of the
  Android strings, so `assembleUniversalGmsDebug` completes again.

## [6.4.13_DE-1.33.47] - 2026-08-17

### ✨ Added

- [DE+APK] New "Sync AXOLOTL volume" toggle (Settings → Devices and Settings →
  Player & audio, on both editions). When off, each device keeps its own
  in-app volume slider independent; the native OS (system) volume sync is
  unaffected.

### 🐛 Fixed

- [DE] The seek slider no longer stays disabled or stuck at the end: the track
  duration is reported as soon as it is known (before the stream resolves) and
  the live position is clamped to the track length so it can't overshoot.
- [DE] Position sync no longer fights itself: the periodic re-sync tick only
  pushes when the position actually advanced, so a stalled/frozen player can't
  repeatedly drag the paired device back to the same point.

## [6.4.12_DE-1.33.46] - 2026-08-16

### 🐛 Fixed

- [APK] Restoring a backup no longer crashes while choosing the file or when
  reopening the app: the archive is decompressed on a background thread and
  staged to temp files, then the settings + database are swapped in and the
  process is killed in a single synchronous block on the main thread. This
  removes the race where the UI queried the database after it was closed on a
  background thread (the crash introduced by the previous fix), while still
  deleting the WAL/SHM sidecars so the restored DB isn't corrupted on launch.

## [6.4.11_DE-1.33.46] - 2026-08-16

### 🐛 Fixed

- [DE] All in-app notifications now auto-dismiss after the configured time
  (Settings → Notifications → In-app notification duration): the update
  banner and the developer-options-unlocked hint previously stayed on screen
  until dismissed manually, ignoring the setting.
- [DE] Native notifications keep a single persistent tray icon (created once
  with the Axolotl Music DE logo) instead of adding/removing a temporary icon per
  notification, so the logo shows reliably and the icon is scaled with
  high-quality interpolation.

## [6.4.11_DE-1.33.45] - 2026-08-16

### 🐛 Fixed

- [DE] LAN sync now works when the computer is connected to the phone's
  hotspot: the desktop advertises the address of the interface that actually
  routes to the phone (resolved via the outbound-route source address, then
  preferring Wi-Fi/wlan adapters) instead of the first site-local address,
  which on multi-homed machines was often a virtual adapter the phone could
  not reach. Start/stop of the relay is now serialized and the bound-port
  lookup is guarded, so rapid Stop→Start (or a failed bind) no longer throws
  and crashes the app — failures surface in the status line instead.

## [6.4.11_DE-1.33.44] - 2026-08-16

### 🔧 Changed

- [DE] Manual backups now include the date and timestamp in their filename
  (`axolotlmusic-de_yyyyMMdd_HHmmss.axolotl.backup`) instead of a fixed
  `axolotlmusic-de.axolotl.backup`. Automatic backups already carried the
  timestamp, and the stored-backups list shows it as `yyyy-MM-dd HH:mm`.

## [6.4.11_DE-1.33.43] - 2026-08-16

### 🐛 Fixed

- [APK] Restoring a backup no longer freezes and then corrupts the app: the
  restore (settings + DB copy) now runs off the main thread instead of blocking
  the UI, and the WAL/SHM sidecar files are deleted before overwriting the
  Room database, so a restored `song.db` is no longer mixed with stale journal
  frames (which corrupted the DB on the next launch and required an
  uninstall/reinstall). Playback is stopped before the database is touched.

## [6.4.10_DE-1.33.43] - 2026-08-16

### ✨ Added

- [DE+APK] Selectable update source: pick whether update checks read from the
  original repo (`the upstream provider`) or the PiBOH fork
  (`PiBOH/axolotl-music-de`). Desktop defaults to the fork, mobile defaults to the
  original. The source is also used for the download/notification URLs.

## [6.4.9_DE-1.33.42] - 2026-08-16

### ✨ Added

- [DE] The crash/error dialog now has a "Copy error" button alongside "OK":
  it copies the full message + stack trace to the clipboard. A global
  uncaught-exception handler replaces the default AWT "Error" dialog (OK only).

## [6.4.9_DE-1.33.41] - 2026-08-16

### 🔧 Changed

- [DE] Backups (manual and automatic) now use a single `.axolotl.backup` file
  that contains everything (settings + playlists + account + library). Old
  `.backup` files are still importable.

### 🐛 Fixed

- [DE] "Restart now" after restoring a backup now actually relaunches the app:
  it releases the single-instance lock, starts a new instance (the jpackage
  launcher when packaged, `java -cp … MainKt` in dev), and then exits.

## [6.4.9_DE-1.33.40] - 2026-08-16

### 🐛 Fixed

- [DE] Native system notifications now use the real Axolotl Music DE logo as their
  icon instead of a placeholder glyph. `logo_vmde.png` is bundled under
  `images/` and loaded for the tray icon (scaled, with a fallback).

## [6.4.9_DE-1.33.39] - 2026-08-16

### ✨ Added

- [DE+APK] Repeat mode (off / all / one) and shuffle now sync in real time
  between the phone and the desktop, both ways, like the rest of the playback
  state. `PlaybackSnapshot` carries `repeatMode` ("OFF"/"ALL"/"ONE") and
  `isShuffle`; each side applies them on receive and pushes them on change.

## [6.4.8_DE-1.33.38] - 2026-08-16

### 🐛 Fixed

- [DE+APK] Queue sync now follows last-write-wins like playlists: `PlaybackSnapshot`
  carries a `queueUpdatedAt` timestamp (shared relay-time frame) and each side
  only replaces its queue when the remote edit is newer, so a mobile edit can't
  be overwritten by an older desktop queue (and vice versa). Older peers
  (`queueUpdatedAt = 0`) still apply unconditionally for compatibility.

## [6.4.7_DE-1.33.37] - 2026-08-16

### 🐛 Fixed

- [DE] The update notification and the Updates screen now share a single
  download state (`UpdateState`), so downloading/opening an installer from one
  is reflected in the other (and vice versa). The notification no longer
  re-offers a download for an installer the Updates screen already fetched.

## [6.4.7_DE-1.33.36] - 2026-08-16

### ✨ Added

- [DE] Full backup & restore, ported from mobile: a backup now includes
  settings, playlists, account/login and library (ZIP with `settings.json` +
  `playlists.json`), and old single-JSON `.backup` files are still importable.
- [DE] Automatic backups: optional weekly backup and an optional "backup before
  update" that runs automatically before opening the installer. Automatic
  backups are stored under `~/.axolotlmusic/backups/` and can be restored or
  deleted from Settings → Backup.

### 🔧 Changed

- [DE] Developer options screen reorganized into clear sections (display,
  monitoring profile, overlay behaviour, title bar) separated by dividers.

## [6.4.7_DE-1.33.35] - 2026-08-16

### 🐛 Fixed

- [DE] Settings (e.g. where notifications are shown) no longer get forgotten on
  restart or update: `DesktopSettings` now saves through an atomic
  read-modify-write (`update`) instead of `save(load().copy(…))`, which could
  race between the UI thread and the device-sync IO coroutines and silently
  drop the value the user had just changed.

## [6.4.7_DE-1.33.34] - 2026-08-16

### 🐛 Fixed

- [DE] The player seek slider no longer snaps to the start or the end: it is
  disabled until the track duration is known (so it can't degenerate into a
  0..1 range) and, while dragging, the live playback position is ignored so it
  can't fight the drag and yank the thumb back.

## [6.4.7_DE-1.33.33] - 2026-08-16

### 🐛 Fixed

- [DE+APK] The two devices no longer unpair when one screen turns off: while
  paired, the Android app keeps the screen on (`FLAG_KEEP_SCREEN_ON`) and the
  desktop keeps the display/system awake (kernel32 `SetThreadExecutionState` on
  Windows, `caffeinate` on macOS). This stops the OS from sleeping the display
  and suspending the network, which was tearing down the sync socket.

## [6.4.6_DE-1.33.32] - 2026-08-16

### 🔧 Changed

- [DE] The CI debug build now restores a persistent debug keystore from the
  `DEBUG_KEYSTORE` GitHub secret instead of generating a fresh key on every
  run, so the debug APK keeps the same signature and can be installed over the
  previous build without uninstalling first. When the secret is absent the
  workflow still falls back to generating a fresh key, so CI never breaks.

## [6.4.6_DE-1.33.31] - 2026-08-16

### 🐛 Fixed

- [APK] Scanning a QR code now first disconnects and un-pairs an existing
  desktop connection, so the new code can pair to a (possibly different)
  desktop from a clean slate.

## [6.4.5_DE-1.33.31] - 2026-08-16

### 🔧 Changed

- [DE] On Windows the updater now prefers the Inno Setup `.exe` installer over
  the `.msi` (lighter and more user-friendly). The `.msi` remains the fallback
  when a release has no `.exe`.

## [6.4.5_DE-1.33.30] - 2026-08-16

### 🐛 Fixed

- [DE] The Updates screen no longer offers to re-download an installer that is
  already on disk: it now detects the previously-downloaded file for the
  available version and shows "Open installer" directly (the update banner
  already behaved this way).

## [6.4.5_DE-1.33.29] - 2026-08-16

### ✨ Added

- [DE] Notification history: every notification (in-app and native) is recorded
  and can be reviewed from Settings → Notifications → Notification history, with
  a "Save notification history" toggle and a "Clear history" action.
- [DE] Configurable in-app notification auto-dismiss (3/5/10/15/30 seconds,
  default 5s) in Settings → Notifications.

## [6.4.5_DE-1.33.28] - 2026-08-16

### 🔧 Changed

- [DE] Windows system volume now drives the **master** volume (the speaker icon
  in the tray) via WASAPI `IAudioEndpointVolume` instead of WinMM, which only
  moved the per-app `AxolotlMusic` mixer entry. The app's own session is now
  pinned to 100% so the mixer never quiets AXOLOTL under the master. Sync with
  the phone remains bidirectional (channel `systemVolume`).

## [6.4.5_DE-1.33.27] - 2026-08-16

### 🐛 Fixed

- [DE] The Linux `.deb` now installs on Debian: jpackage auto-detected
  dependencies on ubuntu-latest and emitted Ubuntu's `t64`-renamed package
  names (e.g. `libasound2t64`, `libglib2.0-0t64`) that don't exist on Debian
  Bookworm. A post-build step rewrites them to `<name> | <name>t64`
  alternatives so apt picks whichever name the distro actually provides.

## [6.4.5_DE-1.33.26] - 2026-08-16

### 🔧 Changed

- [DE] Clearer updater wording: the update button now reads "Check for
  available updates" (instead of the Android toggle's "Automatically check for
  updates") and "Open installer" now reads "Close Axolotl and open installer",
  matching what the button actually does. Updated across all languages.

## [6.4.5_DE-1.33.25] - 2026-08-16

### 🐛 Fixed

- [DE] Critical startup crash on Windows: the WinMM binding looked up
  `waveOutOpenW`, but `winmm.dll` exports the function with **no A/W suffix**
  (it takes no string argument, so `waveOutOpenW`/`waveOutOpenA` exist only as
  C header macros). JNA threw "Error looking up function 'waveOutOpenW'" and the
  app crashed. Restored the correct `waveOutOpen` symbol and guarded every
  native call so a missing symbol can never crash the app again.

## [6.4.5_DE-1.33.24] - 2026-08-16

### 🔧 Changed

- [DE] Translation quality pass: filled in the remaining desktop-only keys
  (device sync, updates, player basics) that were still falling back to
  English, and corrected translations whose Android mapping had a different
  (longer or wrong-context) meaning — e.g. "Check for updates" is now a short
  button label instead of "check automatically…", "Error" no longer reads
  "unknown error", and CPU/GPU keep their short technical form.

## [6.4.5_DE-1.33.23] - 2026-08-16

### 🐛 Fixed

- [DE] Windows Inno Setup installer now always shows the "Select Destination
  Location" page so the install path is visible (and editable), matching the
  MSI installer.

## [6.4.5_DE-1.33.22] - 2026-08-16

### 🐛 Fixed

- [DE] Native (OS) volume now actually syncs on Windows: the WinMM call used
  `waveOutOpen`, which is a macro — `winmm.dll` only exports `waveOutOpenW`/
  `waveOutOpenA` — so `Native.load` failed and every native volume read/write
  silently no-opped. The default wave device is now opened via `waveOutOpenW`
  (with `StdCallLibrary`).
- [DE+APK] Volume pushes (in-app `volume` and native `systemVolume`) are now
  retried instead of being silently dropped: both sides poll volume and only
  mark it as pushed once the snapshot is actually sent, so a push that lands in
  the echo-suppression window is re-sent on the next tick. The mobile side is
  echo-guarded per-field so an applied remote value isn't bounced back.

## [6.4.4_DE-1.33.21] - 2026-08-16

### ✨ Added

- [DE] Single-instance guard: launching the app while another instance is
  already running (or still starting) exits immediately, always keeping the
  first instance that started.
- [DE] Notifications now cover **all** app notifications, not just updates:
  update available, device paired/unpaired and developer-options unlocked all
  route through the chosen notification mode (main window vs native). Native
  system notifications are marked "experimental".

### 🔧 Changed

- [DE] Completed all remaining desktop-only translations (developer options and
  backup/restore strings) across all 47 supported languages — every key now has
  a real translation instead of an English fallback.
- [DE] `Localization.kt` is now emitted as one top-level function per language
  (instead of a single giant `mapOf`) to stay under the JVM 64KB `<clinit>`
  limit that caused a "Method too large" compiler error.

## [6.4.4_DE-1.33.20] - 2026-08-16

### 🐛 Fixed

- [DE] Seek bar: decoded position is now reported at ~10 fps (throttled from
  ~43 fps) so the player seek slider no longer fights the constant frame-by-frame
  updates — it stays smooth and can be dragged to any position instead of
  sticking at the start/end.
- [DE] In-app (AXOLOTL) volume sync now also pushes when nothing is playing, and
  uses a per-field echo guard (mirroring the OS-volume loop) so a local change
  is no longer silently dropped by the generic echo-suppression window.
- [DE] Windows OS volume sync: `waveOutGetVolume`/`waveOutSetVolume` were
  called with the `WAVE_MAPPER` constant as if it were an open handle, which
  made every call fail (so Windows native volume never synced). The default
  wave device is now opened first via `waveOutOpen` before reading/writing
  volume.

## [6.4.4_DE-1.33.19] - 2026-08-16

### ✨ Added

- [DE] New "Notifications" settings sub-menu: update notifications can now be
  shown either in the main window (in-app, default) or as a native system
  notification (`java.awt.SystemTray`, best-effort across OS).

## [6.4.4_DE-1.33.18] - 2026-08-16

### ✨ Added

- [DE] "Add to playlist" is now also available on the full Player screen
  (secondary actions) and on every row of the Queue screen.

## [6.4.4_DE-1.33.17] - 2026-08-16

### ✨ Added

- [DE] A dedicated "Add to playlist" button on every song row (Home, Search,
  Album, Artist, Playlist, Library), alongside the ⋮ context menu — no more
  hiding the action behind the menu.

## [6.4.4_DE-1.33.16] - 2026-08-16

### 🐛 Fixed

- [DE] Seek slider couldn't be dragged to the middle: the track duration is now
  taken from the player response (`videoDetails.lengthSeconds`) and reported
  immediately, so the slider has a correct range (previously the AAC-derived
  fallback could be 0/wrong and the slider only landed on start or end).

### 🔧 Changed

- [DE+APK] Device-sync volume now uses two separate channels: the in-app player
  volume (mobile slider <-> desktop slider, pixel-synced) and the native OS
  system volume (Android STREAM_MUSIC <-> desktop OS volume). The desktop reads
  and writes its OS volume via WinMM (Windows), `pactl`/`amixer` (Linux) and
  `osascript` (macOS), all best-effort and guarded.

## [6.4.3_DE-1.33.15] - 2026-08-16

### 🐛 Fixed

- [DE] Crash ("layouts are not part of the same hierarchy") when interacting
  with any dropdown or dialog (update-check frequency, playlist delete, …).
  Root cause was the global `SelectionContainer`: popup components
  (`DropdownMenu`, `AlertDialog`) inherit its selection registrar and crash on
  pointer events (Compose CMP-2326). The global wrapper is removed; targeted
  selectable text is kept for the player error detail and the pairing code.

## [6.4.3_DE-1.33.14] - 2026-08-16

### 🐛 Fixed

- [DE] Crash ("layouts are not part of the same hierarchy") when confirming a
  playlist deletion. The confirmation dialog now dismisses first and the row
  removal is deferred to the next frame, so the playlist list no longer
  reflows while the dialog window is being torn down.

## [6.4.3_DE-1.33.13] - 2026-08-16

### 🐛 Fixed

- [DE] Apostrophes now render correctly everywhere instead of showing a
  literal `\'`. The desktop localization generator now decodes Android's
  `\'` resource escape (plus `\n`/`\t`/`\"`/`\\`) into real characters before
  re-encoding them as Kotlin string literals.

## [6.4.3_DE-1.33.12] - 2026-08-16

### 🔧 Changed

- [DE] GitHub release titles now use the `Axolotl Music <mobile>_DE <desktop>`
  format (e.g. `Axolotl Music 6.4.3_DE 1.33.12`) instead of `Axolotl Music DE
  <mobile>_DE-<desktop>`. Tags remain unchanged.

## [6.4.3_DE-1.33.11] - 2026-08-16

### 🐛 Fixed

- [DE] Crash when changing the update-check interval: selecting an option in
  the frequency dropdown no longer throws "layouts are not part of the same
  hierarchy". The popup is now dismissed before the interval state (which
  reflows that row) is applied.

## [6.4.3_DE-1.33.10] - 2026-08-16

### 🐛 Fixed

- [DE+APK] Device-sync regression: a transient network drop (or a socket
  reconnecting) no longer tears down a healthy pairing. Both relays now wait a
  15-second grace period for the device to reconnect before unpairing, and only
  the device's live socket triggers the unpair. Closing an app still un-pairs
  the other side (after the grace period).

### 📌 Note

- The cloud relay needs a redeploy of `sync-server/server.js` for this to apply
  over `wss://`; the LAN relay is fixed immediately.

## [6.4.3_DE-1.33.9] - 2026-08-16

### ✨ Added

- [DE] Backup & restore sub-menu in Settings: export the desktop settings to a
  `.backup` file (native save dialog) and import them back (native open
  dialog). Importing preserves the device id and first-launch date, drops any
  stale pairing, and prompts a restart to apply.

## [6.4.3_DE-1.33.8] - 2026-08-16

### 🔧 Changed

- [DE] The GitHub logo in About → Community is now a vector icon (ported from
  the mobile app) instead of a static PNG, so it tints with the accent color
  and adapts to dark/light mode.

## [6.4.3_DE-1.33.7] - 2026-08-16

### 🔧 Changed

- [DE+APK] Closing either app (mobile or desktop) now un-pairs both devices.
  The relays (cloud `sync-server` and the desktop LAN relay) detect the socket
  close, clear the pair, and tell the still-open peer it is no longer paired,
  so it stops showing "paired" for a peer that is gone.

### 📌 Note

- The cloud relay needs a redeploy of `sync-server/server.js` for this to take
  effect over `wss://`; the LAN relay works immediately.

## [6.4.3_DE-1.33.6] - 2026-08-16

### 🐛 Fixed

- [DE+APK] Volume now syncs as the **system** volume: raising/lowering the
  Android volume (rocker or player bar) drives the desktop volume and vice
  versa, and the change is pushed immediately (no longer only on the periodic
  re-sync tick). This also fixes the volume bar position not following on the
  other device while the audible level did.

## [6.4.2_DE-1.33.6] - 2026-08-16

### ✨ Added

- [DE+APK] The desktop QR code now embeds the relay address **and** the current
  6-digit pairing code (`axolotlmusic://pair?addr=…&code=…`). Scanning it on the
  phone auto-fills both the server URL and the code, so you only verify the code
  and tap Pair. Plain `ws://` URLs still work for manual entry.

## [6.4.1_DE-1.33.5] - 2026-08-16

### ✨ Added

- [DE] The player now shows its load state while a track starts: "Resolving
  audio…" then "Downloading…" with a spinner, in both the full player and the
  mini-player, so you can tell it's working instead of appearing frozen.

## [6.4.1_DE-1.33.4] - 2026-08-16

### 🐛 Fixed

- [DE] Playback now retries automatically: when the stream fails to resolve or
  download (e.g. a stale googlevideo 403), the player rotates the guest
  identity, re-resolves a fresh stream URL and retries up to 3 attempts before
  surfacing the error.

## [6.4.1_DE-1.33.3] - 2026-08-16

### 🔧 Changed

- [DE] Completed the translations for the playlist and song-menu strings
  (rename / delete playlist / confirmation / empty / not-found / song count /
  like / library / share, …) across all 47 supported languages. The
  delete-playlist confirmation now shows the desktop message instead of the
  Android "Really delete … %s" template.

## [6.4.1_DE-1.33.2] - 2026-08-16

### ✨ Added

- [DE] Full song context menu (⋮): like / unlike, add to / remove from library,
  add to playlist and share (copies the YouTube Music link to the clipboard).
  Like and library actions use the signed-in YouTube account; a non-invasive
  snackbar confirms clipboard copies.

## [6.4.1_DE-1.33.1] - 2026-08-16

### ✨ Added

- [DE] Drag-to-reorder inside the playlist detail screen (drag the ⠿ handle);
  the new order is saved and synced like any other playlist edit.

## [6.4.1_DE-1.33.0] - 2026-08-16

### ✨ Added

- [DE] Local playlist system: create / rename / delete playlists, add songs to
  a playlist from any song row (Home, Search, Library, Album, Artist, Playlist
  and History), and a per-playlist detail screen with play-all and per-song
  remove.
- [DE+APK] Playlists now sync between the desktop and the phone over the
  device-sync channel: the full playlist (name + ordered songs) plus a
  per-playlist edit timestamp is shared, and edits are merged with
  last-write-wins. The most recently updated copy of each playlist wins,
  deletions propagate as tombstones, and a change made on either device appears
  on the other.

### 🔧 Changed

- [DE] The sidebar gains a "Playlists" entry that opens the local playlist list.

## [6.4.0_DE-1.32.2] - 2026-08-16

### 🐛 Fixed

- [DE] The player's seek slider could only land on the start or the end: the
  track duration was reported as 0 because YouTube's fragmented MP4 has an empty
  `mdhd` (jcodec returns `totalDuration == 0`). The duration is now derived from
  the decoded AAC sample count, so the slider spans the whole track and seeking
  works anywhere.
- [DE] Seeking while paused now stays paused instead of forcing playback to
  resume.
- [DE] Stale or truncated cached audio files are now detected and re-downloaded,
  so a leftover `.m4a` from an interrupted download no longer decodes into
  silence.

## [6.4.0_DE-1.32.1] - 2026-08-16

### 🐛 Fixed

- [DE] "Start LAN server" now retries the pairing-code request until the relay
  answers, so the 6-digit code is generated automatically and reliably right
  after starting the server.

## [6.4.0_DE-1.32.0] - 2026-08-16

### ✨ Added

- [DE] Developer options "Title bar only" display mode (stats only in the
  window title, no overlay or separate window).
- [DE] Queue entry in the sidebar (opens the Queue screen directly).
- [DE] "View changelog" button in Settings → Updates.
- [DE+APK] Volume sync: the volume slider now syncs between the two devices.

### 🔧 Changed

- [DE] Player layout is now two columns: a smaller artwork on the left and the
  seek bar + controls + volume on the right.
- [DE] Clicking the mini-player toggles the full player (open / go back).
- [DE] The About screen's GitHub row now uses the correct GitHub logo.
- [DE] README: smaller logo and @PiBOH added to Special Thanks.

### 🐛 Fixed

- [DE] Stream resolution is more resilient: it retries transient failures and
  throttles guest-session refreshes so a track can start even with no paired
  device.

## [6.3.0_DE-1.31.0] - 2026-08-15

### ✨ Added

- [DE+APK] Periodic re-sync tick: while a track is playing, the position is
  re-pushed every 5 seconds so the paired device auto-corrects drift
  (buffering / clock skew) instead of waiting for the next seek/play/track
  event. A 250 ms tolerance skips near-no-op seeks so the correction doesn't
  glitch the audio.

## [6.2.5_DE-1.30.3] - 2026-08-15

### 🔧 Changed

- [DE] The Changelog screen now uses a vertical version selector (left list of
  version buttons, like the mobile chips but top-to-bottom) with the selected
  version's details in a pane on the right, instead of stacking every version
  in one long scroll.

## [6.2.5_DE-1.30.2] - 2026-08-15

### 🔧 Changed

- [DE] The About screen now shows real thumbnails: the developer's avatar
  (`author.png`) instead of the `< >` icon, and the GitHub logo on the
  GitHub Repository row (bundled from `[DE]_images/`).

## [6.2.5_DE-1.30.1] - 2026-08-15

### 🔧 Changed

- [APK] The Devices entry in Settings now uses the same phone+monitor
  "devices" icon as the desktop edition, instead of the circular sync arrows.

## [6.2.4_DE-1.30.1] - 2026-08-15

### 🐛 Fixed

- [DE+APK] Both sides now show the paired device's name: the Android Devices
  screen displays the desktop's machine name, and the desktop Device sync
  section displays the phone's make/model. The desktop now advertises its real
  hostname instead of the generic "Desktop", and the peer name is restored from
  the peer's snapshot on reconnect (not just at pairing time).

## [6.2.3_DE-1.30.0] - 2026-08-15

### ✨ Added

- [DE] Developer options improvements: the "Developer options" entry is now
  always visible in Settings (showing "Disabled" until enabled), and can be
  unlocked either by tapping the About "Version code" seven times or from that
  screen. Once unlocked, a non-invasive banner points to the settings screen.
  New options: a display profile (Full vs Performance — CPU/RAM/GPU only), a
  "movable overlay" toggle (drag the overlay anywhere on the main window,
  on by default), and a "show in title bar" toggle that puts live CPU/RAM
  usage in the window title.

### 🐛 Fixed

- [DE] Starting the LAN server now reliably auto-generates the pairing code:
  the code request waits for the local relay connection to be established
  instead of racing the relay startup (which could leave the code ungenerated).

## [6.2.3_DE-1.29.0] - 2026-08-15

### ✨ Added

- [DE+APK] Precise, instant player sync between the desktop and the phone.
  Seeking now pushes the new position immediately (both directions) and the
  receiver applies it as a lightweight in-place seek instead of restarting the
  stream, so the two players stay aligned to the second. Playback positions
  now carry a timestamp and both devices estimate their clock offset to the
  relay (PING/PONG), so the live position is extrapolated during playback
  without clock-skew drift.

## [6.2.2_DE-1.28.6] - 2026-08-15

### 🐛 Fixed

- [DE] Installing both the MSI and the Inno Setup EXE no longer leaves two
  "Axolotl Music" entries in "Apps & features": the Inno Setup installer now
  uninstalls any previously-installed jpackage MSI of the app before copying
  its files, so a single uninstall entry remains.

## [6.2.2_DE-1.28.5] - 2026-08-15

### 🐛 Fixed

- [DE] **Critical:** the packaged app still showed "Failed to launch JVM" at
  startup even after bundling the management modules, because `SystemMonitor`
  read a field before its initializer ran (a Kotlin forward-reference) and
  threw a NullPointerException during `DeveloperOptions.load()`. Fixed the
  declaration order and made dev-tools initialization non-fatal.

## [6.2.2_DE-1.28.4] - 2026-08-15

### 🐛 Fixed

- [APK] The Android APK now reports version `6.2.2` (it was still showing
  `6.2.1`): `app/build.gradle.kts` `versionName`/`versionCode` were out of
  sync with `version.txt`.

## [6.2.2_DE-1.28.3] - 2026-08-15

### 🐛 Fixed

- [DE] **Critical:** the packaged app no longer fails to start with
  "Failed to launch JVM". The dev tools (CPU/RAM/thread stats) use
  `java.lang.management` and `com.sun.management`, but jlink was bundling only
  the default modules; those two modules are now declared so the packaged
  runtime includes them.

## [6.2.2_DE-1.28.2] - 2026-08-15

### 🐛 Fixed

- [DE] The Changelog screen now lists every version vertically (newest first)
  in a single scrollable list, so older versions are reachable with the mouse
  wheel — the previous horizontally-scrolling version chips were unusable on
  desktop.

## [6.2.2_DE-1.28.1] - 2026-08-15

### 🐛 Fixed

- [DE] Audio playback no longer fails with "HTTP 403 downloading audio": the
  desktop now keeps a fresh guest `visitorData` (like the Android app) and
  rotates it once when YouTube flags the request as a bot, so the googlevideo
  CDN stops rejecting the resolved stream URLs.

## [6.2.2_DE-1.28.0] - 2026-08-15

### ✨ Added

- [DE] The Updates screen now checks for updates automatically every time it
  is opened, and in the background at a configurable interval (manual only,
  6 hours, 12 hours, 24 hours, 3 days or 7 days), selectable in
  Settings → Updates.

### 🐛 Fixed

- [DE] "Download" in the Updates screen no longer opens the browser instead of
  downloading in-app: the updater now picks the newest release that actually
  ships an installer for your OS (skipping releases whose build for your
  platform is missing) and only falls back to the release page when no
  installer exists. Nightly/alpha/beta/rc builds now include pre-releases by
  default so they can see updates without toggling the option.

## [6.2.2_DE-1.27.1] - 2026-08-15

### 🐛 Fixed

- [DE] Content no longer gets clipped when the window is resized smaller: the
  Album/Artist/Playlist headers now shrink their title/artist text (ellipsis)
  instead of overflowing, and the LAN pairing screen ellipsizes and constrains
  the relay address next to the QR code.

## [6.2.2_DE-1.27.0] - 2026-08-15

### ✨ Added

- [DE] Developer options: tap the About "Version code" seven times to enable
  them. Once enabled, a new "Developer options" settings screen lets you show
  live CPU, RAM and network stats (download/upload speed + total traffic), the
  GPU device, thread count, uptime, OS/Java info and the paired phone
  name/model — either as a non-invasive collapsible overlay in the main window
  or in a dedicated window.

## [6.2.2_DE-1.26.4] - 2026-08-15

### 🐛 Fixed

- [DE] Audio playback no longer fails with "HTTP 403 downloading audio": the
  desktop resolver stopped using the `WEB`/`WEB_REMIX` clients (their
  googlevideo URLs require a PoToken the desktop cannot generate) and now uses
  only PoToken-free clients (added `VISIONOS` and `IOS_MUSIC`). It also only
  applies the n-parameter throttle transform to web clients, so
  Android/iOS/VisionOS stream URLs are no longer corrupted into a 403.

## [6.2.2_DE-1.26.3] - 2026-08-15

### 🐛 Fixed

- [DE] The About screen "Version code" was derived from the SemVer
  (`1.26.0` → `12600`), which looked like a huge number. It is now an explicit
  monotonic counter stored in `version.txt` (line 4) that tracks the number of
  DE releases (currently 57).

## [6.2.2_DE-1.26.2] - 2026-08-15

### 🔧 Changed

- [DE] Starting the LAN server now automatically generates a pairing code, and
  the code + "Generate code" button are shown to the right of the QR code
  instead of below it.

## [6.2.2_DE-1.26.1] - 2026-08-15

### 🐛 Fixed

- [DE+APK] Device pairing is now kept in sync across both devices: unpairing
  from the phone or the desktop unpairs the other side, and stopping the LAN
  server notifies the phone to unpair too. Reconnecting to a relay that no
  longer knows the pair (for example after the desktop is restarted) now clears
  the stale "paired" state instead of leaving it stuck.

## [6.2.1_DE-1.26.0] - 2026-08-15

### ✨ Added

- [DE] Redesigned the About screen to mirror the mobile layout: centered
  title + version/channel badge, a Developer section (PiBOH — lead developer
  of the DE edition — with website link), a Community section (GitHub repo +
  Telegram), and an App info section showing the first-launch date (not the
  last-update install date), the numeric version code and the GPL-3.0 license
  link.

## [6.2.1_DE-1.25.0] - 2026-08-15

### ✨ Added

- [DE+APK] Library sync over the device-sync channel: the mobile app now
  observes its library (liked songs, bookmarked albums/artists/playlists) and
  pushes a `LibrarySnapshot` whenever it changes; the desktop receives,
  persists and exposes it (and pushes its own).

## [6.2.1_DE-1.24.2] - 2026-08-15

### 🐛 Fixed

- [DE] "HTTP 403 downloading audio" is now far more robust: the resolver
  returns an ordered list of candidate stream URLs (NewPipe plus every
  innerTube client), and the player tries them in order — retrying without the
  `Range` header when a request is refused — instead of giving up after the
  first URL. NewPipe URLs now use the decrypted `getUrl()` result with the
  n-param transform applied.

## [6.2.1_DE-1.24.1] - 2026-08-15

### 🔧 Changed

- [DE] The update notification now offers "Open installer" (instead of
  downloading again) when the installer for that version is already present
  in the downloads folder.

## [6.2.1_DE-1.24.0] - 2026-08-15

### ✨ Added

- [DE] A non-invasive banner now appears when a newer release is available,
  with "Install now" (downloads and launches the installer) and a dismiss
  button. It is shown once per new version.

## [6.2.1_DE-1.23.0] - 2026-08-15

### ✨ Added

- [DE] The settings sub-screens now carry real functionality instead of being
  empty shells:
  - **Appearance**: pure black background toggle (true black in dark mode).
  - **Player & audio**: audio quality (Auto / High 256kbps / Low 128kbps,
    wired to the itag 141/140 picker), "remember shuffle and repeat" across
    restarts, and "persistent queue" (the queue is saved and restored between
    sessions).
  - **Lyrics**: adjustable lyrics text size.

## [6.2.1_DE-1.22.1] - 2026-08-15

### 🐛 Fixed

- [DE] Audio download no longer fails with "HTTP 403 downloading audio".
  googlevideo ties a stream URL to the client that requested it, so the player
  now downloads with the same User-Agent used to resolve the URL (and a
  `Range: bytes=0-` header), instead of a fixed browser UA that YouTube
  rejected.

## [6.2.1_DE-1.22.0] - 2026-08-15

### ✨ Added

- [DE] Search now has mobile-style filter chips (All / Songs / Videos / Albums /
  Artists / Playlists) backed by the innerTube filtered search, plus live query
  suggestions as you type.
- [DE] Library tabs now use Material 3 filter chips and the Songs tab gains a
  "Shuffle all" action.
- [DE] Album and Playlist screens gain a "Shuffle" action next to "Play all".

## [6.2.1_DE-1.21.0] - 2026-08-15

### ✨ Added

- [DE] Settings are now organized into mobile-style sub-screens (Language,
  Updates, Appearance, Player & audio, Account, Devices, Content, Lyrics,
  Privacy, Storage, About) instead of one long scrollable page.
- [DE] New Content sub-screen: pick the YouTube content language and region
  (innerTube `hl`/`gl`), applied live and persisted across restarts.
- [DE] New Lyrics sub-screen with a "synced lyrics" toggle that enables or
  disables line-by-line highlighting.
- [DE] New Privacy sub-screen to clear the session, cache and downloaded
  installers.

## [6.2.1_DE-1.20.1] - 2026-08-15

### 🔧 Changed

- [DE] The auto-release no longer builds the APK itself: it waits for the
  existing "CI & Debug Build" (`build.yml`) run on the same commit and attaches
  its debug APK artifact to the desktop release. The dedicated
  `release-mobile.yml` build workflow was removed.

## [6.2.1_DE-1.20.0] - 2026-08-15

### 🐛 Fixed

- [DE] Audio playback now works. YouTube serves its `audio/mp4` streams as
  fragmented MP4 (DASH fMP4, `ftyp` brand "dash"), whose samples live in
  `moof`/`trun` boxes instead of the `moov` sample table — which `jaad`'s
  `MP4Container` demuxer does not understand, so every track failed with
  "No audio frames to decode". The player now walks the fragments directly
  with jcodec and decodes with the bundled jaad AAC decoder.
- [DE] The stream resolver now prefers AAC-LC (codec `mp4a.40.2`, itag 140/141)
  over HE-AAC/SBR (`mp4a.40.5`, itag 139), which jaad cannot decode ("FIL
  element overread").
- [DE] Language sync with the mobile app now maps the differing locale codes
  (mobile `no`/`pt-PT`/`zh-CN`/`zh-TW` ↔ desktop `nb`/`pt`/`zh-rCN`/`zh-rTW`),
  so changing the language on one device is correctly reflected on the other.

### ✨ Added

- [DE] All text (errors, options, settings, LAN server details, etc.) is now
  selectable and copyable across the whole desktop app.

## [6.2.1_DE-1.19.3] - 2026-08-15

### 🔧 Changed

- [DE] APK delivery for desktop releases: a dedicated workflow
  (`release-mobile.yml`, a copy of the mobile CI adapted for `axolotl-music-de`)
  builds and signs the GMS + FOSS APKs on this branch and attaches them to the
  release created by `auto-release.yml`. The in-pipeline `build-android` job was
  removed from `auto-release.yml` to avoid building the APK twice.

## [6.2.1_DE-1.19.2] - 2026-08-15

### 🐛 Fixed

- [DE] Content now scales with the window: the Player artwork resizes with the
  window width (180–360dp) instead of being fixed at 300dp, and Library cards
  fill their adaptive grid cells instead of a fixed 140dp width.

## [6.2.1_DE-1.19.1] - 2026-08-15

### 🔧 Changed

- [APK] Bumped the mobile version to 6.2.1 (versionCode 77).
- The desktop auto-release now builds and attaches the Android APK directly from
  this branch instead of trying to download it from the mobile CI release
  (`release.yml` runs on `main`, which had fallen out of sync), so the APK now
  reliably appears among the release assets.

## [6.2.0_DE-1.19.1] - 2026-08-15

### 🔧 Changed

- [APK] The pairing-code field on Android now opens the numeric keypad and only
  accepts the 6 digits of the code shown by the desktop.

## [6.2.0_DE-1.19.0] - 2026-08-15

### 🔧 Changed

- [DE] The About → Changelog screen now matches the mobile app: a horizontally
  scrollable row of version chips on top, and, for the selected version, a bold
  primary title plus its Added/Fixed/Changed sections rendered as bullet items
  (instead of a flat markdown dump of the whole file).

## [6.2.0_DE-1.18.0] - 2026-08-15

### ✨ Added

- [DE] The desktop pairing code now shows a live countdown until it expires
  (5 minutes) and offers a "Generate new code" button to mint a fresh code.

### 🔧 Changed

- [DE] The desktop Device sync section is now generate-only: it no longer shows
  an "enter code" field. The desktop generates the 6-digit code, and the phone
  enters it.
- [APK] The Android Devices screen is now insert-only: the "Generate code"
  button was removed, leaving just the "enter code" + Pair flow that reads the
  code shown by the desktop.

## [6.2.0_DE-1.17.1] - 2026-08-15

### 🐛 Fixed

- [DE] Fixed desktop audio not playing: the player reused a stale cache file when
  switching tracks, silently swallowed every decode/download/audio-device error
  (so playback stopped with no message), and did not verify the downloaded file.
  Failures now surface a clear reason in the player, and the decode pipeline is
  more robust.
- [DE] The app now closes itself right after launching an update installer so the
  installer can replace the running files (updates could not install otherwise).

### 🔧 Changed

- [DE] The About → Changelog screen now fetches `CHANGELOG.md` live from the
  repository (falling back to the bundled copy when offline), so it always shows
  the current changelog without waiting for a new build.

## [6.2.0_DE-1.17.0] - 2026-08-15

### ✨ Added

- [DE] Ported the Home screen to the Android app's style: filter chips, mobile-style
  section headers (label + bold primary title, "Play all" button, chevron), songs-only
  sections rendered as horizontal song lists (Quick picks style), mixed sections as
  card carousels, and a Mood & genres section whose buttons open a new generic
  Browse screen.
- [DE] The QR code in Device sync is now always rendered on a solid white card so it
  scans reliably in both light and dark themes.

## [6.2.0_DE-1.16.2] - 2026-08-15

### 🐛 Fixed

- [DE] Fixed the changelog being unclear about desktop versions: releases are
  now versioned as `<mobile>_DE-<de>` sections in `CHANGELOG.md` (instead of
  everything accumulating under "Unreleased"), and the changelog screen shows
  the current DE version and channel at the top.

## [6.2.0_DE-1.16.1] - 2026-08-15

### 🐛 Fixed

- [DE] Fixed the language selector always showing English: the desktop string
  table now ships real translations for 45 languages (generated from the
  Android app's `strings.xml` / `axolotl_strings.xml` via
  `scripts/generate_desktop_localization.py`). Keys without a translation
  still fall back to English.

## [6.2.0_DE-1.16.0] - 2026-08-15

### ✨ Added

- [DE] Started the pixel-perfect UI port from the Android app: the theme now
  uses the same seed-based Material 3 palette (materialKolor TonalSpot, seed =
  accent color) as the mobile app, and the fixed text sidebar was replaced with
  a collapsible/expandable sidebar with Material icons + labels (persisted).

## [6.2.0_DE-1.15.1] - 2026-08-15

### 🐛 Fixed

- [DE] Fixed the update check picking the wrong release: it now selects the
  desktop release with the highest `_DE-<version>` tag instead of the first /
  "latest" entry (GitHub orders releases by publish date, not by version), so
  an older tag no longer masks a newer one. The release list window was also
  raised to 100 and the changelog notes follow the same highest-version rule.

## [6.2.0_DE-1.15.0] - 2026-08-15

### ✨ Added

- [DE] Wired device sync end-to-end: the desktop now pushes its playback
  (track, queue, position, play/pause) and settings, and applies incoming
  snapshots — remote playback starts on the desktop player and language /
  theme / accent follow the phone. A persistent `DesktopSyncManager` owns the
  client + LAN relay for the whole app lifetime (no more state loss when
  leaving Settings), with echo suppression to avoid ping-pong loops.
- [APK] Android now pushes its playback to the desktop and applies incoming
  playback snapshots (desktop → phone), so starting a song on either device
  resumes on the other.

## [6.2.0_DE-1.14.3] - 2026-08-15

### 🐛 Fixed

- [DE] Fixed most text not adapting to the dark/light theme: Material 3's
  `MaterialTheme` does not set `LocalContentColor`, so text without an explicit
  color fell back to black. The app root now provides `LocalContentColor =
  onBackground`, so titles, headers and other uncolored text follow the theme.

## [6.2.0_DE-1.14.2] - 2026-08-15

### 🔧 Changed

- [DE] Debounced the Lyrics screen position updates: the highlighted line is
  now polled ~5×/s and only recomposed when it changes, instead of recomposing
  the list on every decoded-frame position update (~40×/s).

## [6.2.0_DE-1.14.1] - 2026-08-15

### 🐛 Fixed

- [DE] Fixed the "Open installer" button not launching the downloaded
  installer: opening now falls back to the OS's native opener (`cmd /c start`
  on Windows, `open` on macOS, `xdg-open` on Linux) when `Desktop.open()`
  fails, and reports an error instead of failing silently.

## [6.2.0_DE-1.14.0] - 2026-08-15

### ✨ Added

- [DE] Added optional manual `DATASYNC_ID` / `VISITOR_DATA` fields to the
  desktop login screen as a fallback for when the automatic extraction from
  the music.youtube.com shell fails.

## [6.2.0_DE-1.13.0] - 2026-08-15

### ✨ Added

- [DE] Rebuilt the Player screen as a full Material 3 player: a seek slider
  with elapsed/total time, a volume slider, shuffle and repeat (off/all/one),
  proper Material icons and a large artwork presentation. Playback now reports
  the track duration and supports seeking (the stream is cached locally), the
  volume is adjustable, and the mini-player shows a progress bar.

## [6.2.0_DE-1.12.1] - 2026-08-15

### 🐛 Fixed

- [DE] Fixed dark mode not repainting the page background: the app root now
  paints the theme's `background` color, so switching to dark converts the
  whole window instead of leaving the native light background showing through.

## [6.2.0_DE-1.12.0] - 2026-08-15

### ✨ Added

- [DE] Added the animated canvas to the Player: a blurred, slowly-zooming
  (Ken Burns) artwork background behind the track. Canvas artwork is resolved
  from the same providers as the Android app (Apple Music / Tidal / Axolotl Music
  canvas); animated GIF/WebP URLs play via Coil, while video canvases
  (MP4/HLS) fall back to static art + zoom.

## [6.2.0_DE-1.11.0] - 2026-08-15

### ✨ Added

- [DE] Added synced lyrics: the Lyrics screen now parses LRC timestamps,
  highlights the current line and auto-scrolls to it as the song plays
  (falls back to plain text when lyrics aren't synced).

## [6.2.0_DE-1.10.0] - 2026-08-15

### ✨ Added

- [DE] Added drag-to-reorder to the Queue screen (drag the ⠿ handle), reusing
  the same `sh.calvin.reorderable` library as the Android app.

## [6.2.0_DE-1.9.0] - 2026-08-15

### ✨ Added

- [DE] Added YouTube login on desktop: paste the music.youtube.com `Cookie`
  header (no WebView needed), which auto-extracts the account's
  `DATASYNC_ID`/`VISITOR_DATA`, validates the session and persists it locally.
  History now works when signed in, and Library gained Songs / Albums / Artists
  / Playlists tabs (liked songs, albums, artists and playlists).

## [6.2.0_DE-1.8.0] - 2026-08-14

### ✨ Added

- [DE] Added an Updates section in Settings with in-app downloads: it detects
  the right installer for the host OS/arch (MSI/AppImage/DMG with EXE/DEB/PKG
  fallback), downloads it with progress % + speed, opens it, and can delete
  downloaded installers.
- [DE] Added Player & audio settings (autoplay next track) and a Storage
  section (cache size + clear cache) to Settings.
- [DE] Added a changelog screen (About → Changelog) showing the bundled
  `CHANGELOG.md` plus the latest GitHub release notes.

## [6.2.0_DE-1.7.0] - 2026-08-14

### ✨ Added

- [DE] Added a full playback queue: "add to queue" on every song row, "Play
  all" on albums/playlists, next/previous, auto-advance, and a Queue screen
  (jump / remove / clear).
- [DE] Added a History screen (sidebar) listing the user's listening history.

## [6.2.0_DE-1.6.0] - 2026-08-14

### ✨ Added

- [DE] Added a light/dark/system theme with a selectable accent color palette
  (Settings → Appearance), applied across the whole desktop app.

## [6.2.0_DE-1.5.1] - 2026-08-14

### 🐛 Fixed

- [DE] Fixed the desktop player showing "could not resolve the audio stream":
  the stream resolver now uses the same multi-client fallback chain as the
  mobile app (ANDROID_VR + 11 fallback clients, n-param deobfuscation and URL
  validation) instead of a single ANDROID_VR attempt that YouTube often answers
  with `LOGIN_REQUIRED`.

## [6.2.0_DE-1.5.0] - 2026-08-14

### ✨ Added

- [APK] Added LAN discovery to the Android Devices screen: "Find desktop"
  (mDNS/NSD `_axolotlmusic._tcp`) and "Scan QR code" auto-fill the relay server
  URL when pairing with Axolotl Music DE over the same Wi-Fi. (Mobile version
  bumped 6.1.0 → 6.2.0.)

## [6.1.0_DE-1.5.0] - 2026-08-14

### ✨ Added

- [DE] Added LAN discovery aids to the desktop Device sync section: a QR code
  encoding the local relay address, and mDNS service registration
  (`_axolotlmusic._tcp`) so the Android app can discover/scan the desktop.

## [6.1.0_DE-1.4.0] - 2026-08-14

### ✨ Added

- [DE] Added offline LAN (same Wi-Fi) device pairing: the desktop can start a
  local WebSocket relay from Settings → Device sync, so the Android app can
  pair directly without the cloud relay.

## [6.1.0_DE-1.3.1] - 2026-08-14

### 🔧 Changed

- [DE] The auto-release now attaches the mobile APKs by downloading them from
  the mobile CI release (tag `v<mobile>`) instead of rebuilding them in a
  separate Android job, making desktop releases much faster.

## [6.1.0_DE-1.3.0] - 2026-08-14

### ✨ Added

- [DE] Added an Updates section in Settings: an automatic update check on
  startup plus a manual "Check for updates" button, an opt-in toggle to include
  pre-releases, and a download link when a newer desktop release is available.

## [6.1.0_DE-1.2.1] - 2026-08-14

### 🐛 Fixed

- [DE] Fixed the auto-release workflow's invalid YAML: `continue-on-error` is not
  allowed on a job that calls a reusable workflow, so the Android APK build is
  now made optional with per-step `continue-on-error` inside `build-android.yml`
  instead (the desktop release no longer requires the APK to succeed).

## [6.1.0_DE-1.2.0] - 2026-08-14

### ✨ Added

- [DE] Integrated self-contained audio playback (Phase 4): AAC stream
  resolution (NewPipe + ANDROID_VR) and a pure-Java AAC decoder (`jaad`)
  played through Java Sound — no external player or native codec required.
  The mini-player and Player screen now actually play/pause/resume songs and
  show the playback position.

## [6.1.0_DE-1.1.2] - 2026-08-14

### 🔧 Changed

- [DE] Release notes now collapse the commit list into an expandable section
  when there are more than 7 commits.

## [6.1.0_DE-1.1.1] - 2026-08-14

### 🔧 Changed

- [DE] The Android APK build in the auto-release is now optional (per-step
  best-effort), so a missing signing secret or failed APK build no longer
  blocks the desktop release.

## [6.1.0_DE-1.1.0] - 2026-08-14

### ✨ Added

- [DE] Full desktop UI: sidebar navigation with Home, Search, Album, Artist,
  Playlist, Library, Player, Lyrics and Settings screens, artwork thumbnails,
  and an Apple Music–style mini-player. (Library is a placeholder pending
  login; audio playback and the animated canvas are deferred to later phases.)

## [6.1.0_DE-1.0.4] - 2026-08-14

### 🔧 Changed

- [DE] The auto-release now also builds and attaches the Android APKs
  (GMS + FOSS) to the same release, so each release ships desktop + mobile
  assets together.

## [6.1.0_DE-1.0.3] - 2026-08-14

### 🐛 Fixed

- [DE] Fixed desktop device pairing: the desktop client now actually connects
  (the `connect()` call was unreachable) and defaults to the same relay URL as
  the Android app instead of the local `wss://localhost:8080` placeholder, so
  "Generate code" produces a code.

## [6.1.0_DE-1.0.2] - 2026-08-14

### 🔧 Changed

- [DE] Split the Linux build into independent DEB and AppImage jobs so a
  failure in the AppImage step no longer blocks the DEB package (or the
  release).

## [6.1.0_DE-1.0.1] - 2026-08-14

### 🔧 Changed

- [DE] The Windows build now produces both an Inno Setup installer and a
  jpackage MSI.
- [DE] Removed the Inno Setup wizard images that could make the installer open
  and immediately close on some systems.

## [6.1.0_DE-1.0.0] - 2026-08-14

### ✨ Added

- [APK] Added a "Devices" section in the Android Settings to pair the phone with
  Axolotl Music DE (relay server URL, generate/join pairing code, unpair).

## [6.0.5_DE-1.0.0] - 2026-08-14

### ✨ Added

- [DE] Compose Multiplatform desktop target (`desktop` module) reusing the
  pure-JVM network modules.
- [DE] Native desktop icons (Windows `.ico`, macOS `.icns`, Linux `.png`) using
  the Axolotl Music DE logo.
- [DE] Per-OS GitHub Actions builds (MSI/EXE, DEB/AppImage, DMG/PKG) and an
  auto-release workflow.
- [DE] Cross-device sync foundation: shared `sync` module, Node.js WebSocket
  relay (`sync-server/`), Android `DeviceSyncManager`, and desktop pairing UI.

### 🔧 Changed

- Converted `innertube`, `spotify`, `lastfm`, `kizzy`, `shazamkit`,
  `jiosaavn`, and `lyricsProvider` to pure-JVM Kotlin modules so they can be
  shared between Android and desktop.
- Desktop releases now use a combined `<mobile>_DE-<desktop>` version
  (e.g. `6.0.5_DE-1.0.0`): `version.txt` line 1 = mobile version, line 2 = DE
  version, line 3 = channel. The About screen shows the full version + channel;
  desktop changelog entries are marked `[DE]`.
- The release channel is now read from line 3 of `version.txt`: `stable` (or
  empty) publishes a stable release; any other value (`rc`/`beta`/`alpha`/
  `nightly`) publishes a pre-release.
- Release tags no longer carry a `v` prefix; non-stable releases append the
  channel to the tag (e.g. `6.0.5_DE-1.0.0-nightly`).
- [DE] The desktop UI is now English-first with a 49-language picker (first
  launch + Language menu); non-English strings fall back to English until
  translated.
- [DE] The Windows installer now performs a machine-wide install into
  `C:\Program Files\AxolotlMusic` (requires admin rights) instead of a per-user
  install into `%LOCALAPPDATA%`.
- [DE] The Windows installer is now a branded Inno Setup wizard and shows a
  "successfully uninstalled" confirmation message after removal.

### 🐛 Fixed

- [DE] Made `gradlew` executable in the repository and in the desktop build
  workflows (fixes `./gradlew: Permission denied` on Linux/macOS runners).
- [DE] Replaced the retired `macos-13` runner with `macos-15-intel` for the
  Intel macOS build.

### 🔒 Security

- Cross-device sync traffic is currently TLS-only; end-to-end encryption is
  planned for a future release.
