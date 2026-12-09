# BitChord player UI — imported source

This directory is a **verbatim copy** of BitChord's `sharedUi` module, imported so
the Apple Music v17 player in this app is the reference's own code instead of a
redraw of it.

## Provenance

| | |
|---|---|
| Project | BitChord — `https://github.com/kushagrasinghx/BitChord` |
| Commit | `06b6585` (main, 2026-12-09) |
| Original path | `sharedUi/` (module `:sharedUi`) |
| License | **GNU GPL v3.0** (`LICENSE` of that repository) |
| Imported | 2026-12-09, at the owner's request |
| Changes to the copied sources | none: packages, file names and comments are the reference's. |

BitChord is GPL-3.0 and this project is GPL-3.0-only, so the copy is
license-compatible; the credit is kept in
`desktop/src/main/resources/licenses/THIRD_PARTY_NOTICES.md` and the import is
recorded as an authorised exception in `AGENTS.md`. No file of BitChord's
Android app, its database or its network layer is part of this copy: only the UI
module, and only for the player.

## What is here

`src/` holds that module as it was: `commonMain`, `jvmSharedMain`, `androidMain`
and `jvmMain`. The player is
`src/jvmSharedMain/kotlin/com/music/bitchord/ui/player/` — `NowPlayingScreen.kt`
(4 767 lines), `PlayerLyrics.kt` (3 330), `PlayerControls.kt` (2 399),
`PlayerQueue.kt` (1 249), `PlayerHost.kt` (552) and `PlayerState.kt` (371),
with the marks in `ui/icons/`, the chrome in `PlayerChrome.kt` and the
animations in `PlayerSkipMotion.kt`, `PlayerPlayPauseMotion.kt` and
`SongInfoTransition.kt`.

## Why it does not compile yet

The module declares `api(project(":shared"))` — BitChord's application core:
models (`Song`), lyrics types, settings, playback interfaces, its database and
its YouTube client, 143 Kotlin files. That core is not part of this copy and
must not be, because this app's core is Metrolist's.

`PlayerHost` is the seam BitChord itself built for exactly this: an interface
that answers where settings live, what an audio output is, how a looping clip is
decoded. Wiring it needs

1. the data types the player draws (`Song`, `LyricLine`, `PlaybackSettings` and
   the enums around them) either imported from BitChord's `shared` or mapped
   from this app's own models at the boundary, and
2. one `PlayerHost` implementation over this app's `PlayerViewModel` and
   `PlayerSession`.

Until that exists the module is not listed in `android/settings.gradle.kts`, so
the app's build is unaffected.

## Status

- [x] Verbatim copy of `sharedUi` recorded here, with its license and credit.
- [x] Module added to `android/settings.gradle.kts` and built by this app's
      toolchain: `:bitchordPlayer:compileAndroidMain` is green, with the app's
      Compose 1.13, Coil 3.6, Haze 1.3 and AGP 9 multiplatform-library plugin.
- [x] The data types the player draws imported from BitChord's `shared`:
      `Models.kt` (`Song`), the lyric types, the player settings enums, the
      queue helpers, `NerdStats`, `StreamFormat`, `SourceTrackKeys`, `LocaleTags`
      and `CanvasArtwork`. The screens and network providers were not copied.
- [ ] `PlayerHost` implemented over `PlayerViewModel` / `PlayerSession`: settings,
      the playhead, the queue, likes, the audio output picker, the party state,
      artwork and messages. Most members carry defaults, so the first pass is
      about twenty of them.
- [ ] The player style `APPLE` pointed at `NowPlayingScreen`, with `Song`
      built from this app's track at the boundary and lyrics mapped to
      `LyricLine`.
