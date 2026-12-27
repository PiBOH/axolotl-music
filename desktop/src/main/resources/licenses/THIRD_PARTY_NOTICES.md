# Third-Party Notices

Axolotl Music DE is licensed under the GNU General Public License, version 3 only (`GPL-3.0-only`; see `LICENSE`) and includes third-party open-source components, each under its own license as listed below.

Portions of this software were originally contributed to the public PixelPlayer repository under the MIT License. Those contributions remain licensed under the MIT License, and their notice is preserved as required in `licenses/AXOLOTL_CONTRIBUTORS.txt`. The MIT License is compatible with the GPL-3.0, so those portions are distributed here as part of a GPL-3.0-only program. Portions of the logic and architecture are derived from PixelPlayerOSS, which is GPL-3.0.

The single repository-wide licence reference is
[`Licences_attributions.md`](../../../../../Licences_attributions.md) on branch
`axolotl-music-de`, replicated verbatim on `axolotl-music-apk`. This file is
the compact in-app slice rendered by Settings → About; every entry here must
also be recorded there, and new entries are added there first.

The full text of every license listed here is bundled in `licenses/texts/`.

## PixelPlayer contributors

| Component | Source / Repository | License |
| --- | --- | --- |
| PixelPlayer Contributors | Theo Vilardo & open-source contributors · `https://github.com/PixelPlayerHQ/PixelPlayer` | MIT License |
| PixelPlayerOSS (Upstream Android) | Theo Vilardo · maintained by lostf1sh · `https://github.com/PixelPlayerHQ/PixelPlayerOSS` | GPL-3.0 |

## Metrolist (Android branch)

The Android app on branch `axolotl-music-apk` is a clone of Metrolist, imported
under `android/` and used with the authorization of its original developer. It is
distributed under the GPL-3.0 Metrolist already carries.

| Component | Source / Repository | License |
| --- | --- | --- |
| Metrolist (`android/`) | mostafaalagamy & contributors · `https://github.com/mostafaalagamy/Metrolist` | GPL-3.0 |

The Apple-style player marks (the lyrics bubble, its quotation marks and the
three-row queue list) of `V17AppleGlyphs` on the Android branch are adopted from
BitChord at the owner's request, and its marks are GPL-3.0 like this project:

| Component | Source / Repository | License |
| --- | --- | --- |
| BitChord icon set (`V17AppleGlyphs`) | Kushagra Singh & contributors · `https://github.com/kushagrasinghx/BitChord` | GPL-3.0 |
| BitChord player UI (`android/bitchordPlayer`, imported verbatim at commit `06b6585`: `NowPlayingScreen`, `PlayerLyrics`, `PlayerControls`, `PlayerQueue`, `PlayerHost`, their icons, chrome and motion) | Kushagra Singh & contributors · `https://github.com/kushagrasinghx/BitChord` | GPL-3.0 |
| Zemer Cipher (`android/zemerCipher`, WebView BotGuard PoToken generator and player cipher) | ZemerTeam · `https://github.com/ZemerTeam/zemer-cipher` | GPL-3.0 |

The v17 player's transport and pause marks — the overlapping double triangles
and the two rounded bars of `V17AppleGlyphs` — are copied from Convx at the
owner's request, at the sizes measured on it: 39.5 x 22.5 dp for the skip mark
and two 12 x 36 dp bars for the pause.

| Component | Source / Repository | License |
| --- | --- | --- |
| Convx transport marks (`V17AppleGlyphs`) | cosmictaserdev-creator · `https://github.com/cosmictaserdev-creator/Convx` | see repository |
| Convx HIG credits glyphs (`HigGlyphs`: star, filled star, ellipsis, from `core/hig`) | cosmictaserdev-creator · `https://github.com/cosmictaserdev-creator/Convx` | Apache-2.0 |

On 2026-12-24 the owner authorized cloning Convx's Apple player v17 into the Android edition (branch `axolotl-music-apk`, imported at commit `00377fe3b6ff63dfaa8abb385c6035eb137a596f`): the `Player_v2` player, its queue and lyrics pages, the supporting player UI code and its v17 player settings, with those settings integrated into this app's settings. Its code is GPL-3.0 like this project; files taken from `core/hig` stay under Apache-2.0.

| Component | Source / Repository | License |
| --- | --- | --- |
| Convx Apple player v17 (`Player_v2`, queue, lyrics page, supporting player UI code and v17 player settings) | cosmictaserdev-creator · `https://github.com/cosmictaserdev-creator/Convx` | GPL-3.0 |
| Convx player glyph drawables (`convx_*.xml`, copied from Convx's `flamingo_*` play, pause, rewind, forward, favorite, more and volume vectors) | cosmictaserdev-creator · `https://github.com/cosmictaserdev-creator/Convx` | GPL-3.0 |
| Convx hero foot live blur (`ConvxHeroBlur.kt`, adapted from Convx's `ArtistHero.kt` `heroFootLiveBlur` and `HeroBlurShader`) | cosmictaserdev-creator · `https://github.com/cosmictaserdev-creator/Convx` | GPL-3.0 |
| Convx Canvas source (`MotionCanvasSources.convx`, the `artwork-reference.koiiverse.cloud` endpoint and its `s`/`a`/`al` query shape from Convx's `ArtistVideoCanvasProvider`) | cosmictaserdev-creator · `https://github.com/cosmictaserdev-creator/Convx` | GPL-3.0 |
| ViviMusic Canvas catalogue (motion artwork index, read by the APK) | ViviMusicGroup · `https://github.com/ViviMusicGroup/vivimusicanvas` | GPL-3.0 |
| Tidal public catalogue (motion artwork lookup, read by the APK) | Tidal · `https://api.tidal.com` | Tidal terms of service |

The v17 player's Apple Music background and its quality badge are vivi music's
own: the clear sleeve over its blurred self, masked by the same four-stop
gradient, and the hairline pill under the scrubber at its own measurements. Its
transport and action marks are the ones above.

| Component | Source / Repository | License |
| --- | --- | --- |
| vivi music Apple background and quality badge | vivizzz007 · `https://github.com/vivizzz007/vivi-music` | GPL-3.0 |

Bundled fonts:

| Asset | Source | License |
| --- | --- | --- |
| Google Sans Flex (`gflex_variable.ttf`) | `https://fonts.google.com/specimen/Google+Sans+Flex` | SIL Open Font License 1.1 |

Native runtime audio engine:

| Component | Source / Repository | License |
| --- | --- | --- |
| libmpv (`libmpv.so.2`, `mpv-2.dll`) | `https://github.com/mpv-player/mpv` | LGPL-2.1-or-later / GPL-2.0-or-later |

User interface and Compose Multiplatform:

| Library | Coordinates / Source | License |
| --- | --- | --- |
| Compose Multiplatform (Desktop) | `org.jetbrains.compose:compose-desktop` | Apache-2.0 |
| Compose Material 3 | `androidx.compose.material3` | Apache-2.0 |
| Skiko (Skia Multiplatform Graphics) | `org.jetbrains.skiko:skiko-awt` | Apache-2.0 |
| NavigationEvent Compose | `androidx.navigationevent:navigationevent-compose:1.1.1` | Apache-2.0 |
| Reorderable LazyList | `sh.calvin.reorderable:reorderable:2.4.3` | Apache-2.0 |
| MaterialKolor (M3 Dynamic Colors) | `com.materialkolor:material-kolor:2.0.2` | MIT |
| FileKit (Native File Picker) | `io.github.vinceglb:filekit-dialogs:0.16.0` | MIT |

Audio metadata and platform integration:

| Library | Coordinates / Source | License |
| --- | --- | --- |
| JAudioTagger | `net.jthink:jaudiotagger:3.0.1` | LGPL-3.0 |
| Vorbis Java Core | `org.gagravarr:vorbis-java-core:0.8` | Apache-2.0 |
| Java Native Access (JNA) | `net.java.dev.jna:jna:5.16.0` | LGPL-2.1 / Apache-2.0 |
| Directory Watcher | `io.methvin:directory-watcher:0.19.1` | Apache-2.0 |
| DBus Java Core (MPRIS / Linux) | `com.github.hypfvieh:dbus-java-core:5.1.0` | LGPL-3.0 / Apache-2.0 |

Data, serialization and networking:

| Library | Coordinates / Source | License |
| --- | --- | --- |
| Kotlin Standard Library | `org.jetbrains.kotlin:kotlin-stdlib` | Apache-2.0 |
| Kotlin Coroutines | `org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1` | Apache-2.0 |
| Kotlin Coroutines Swing | `org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.1` | Apache-2.0 |
| Kotlinx Serialization JSON | `org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0` | Apache-2.0 |
| SnakeYAML | `org.yaml:snakeyaml:2.4` | Apache-2.0 |
| OkHttp Client | `com.squareup.okhttp3:okhttp:4.12.0` | Apache-2.0 |
| Koin Core & Compose | `io.insert-koin:koin-core:4.0.2` | Apache-2.0 |

Text parsing and romanization:

| Library | Coordinates / Source | License |
| --- | --- | --- |
| Kuromoji IPADIC (Japanese) | `com.atilika.kuromoji:kuromoji-ipadic:0.9.0` | Apache-2.0 |
| Pinyin4j (Chinese) | `com.belerweb:pinyin4j:2.5.1` | BSD |
| ICU4J (Unicode / Text) | `com.ibm.icu:icu4j:76.1` | Unicode-3.0 / ICU License |
