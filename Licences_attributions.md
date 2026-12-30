# Licences and attributions

This file is the **single reference** for every third-party and other licence
and attribution in both editions of Axolotl Music:
`https://github.com/PiBOH/axolotl-music/blob/axolotl-music-de/Licences_attributions.md`.
The same file is replicated verbatim on `axolotl-music-apk`. It is the one
index a reader needs: every other licence note in the repository points here,
and no other file keeps a competing list. It exists so a reader can see, in one
place, what is bundled, under which licence, and where the full text is kept.

It is an index, not a second source of truth:

- the application shows these attributions in **Settings → About → Licences &
  attribution**, built from the in-app slice
  `desktop/src/main/resources/licenses/THIRD_PARTY_NOTICES.md` and
  `contributorsde.json`;
- the licence texts themselves are bundled in
  `desktop/src/main/resources/licenses/texts/` and, on the Android branch, in
  `android/androidApp/src/main/assets/licenses/`;
- where a component's licence is not recorded in this repository, the entry
  names the upstream project instead of asserting a licence it cannot support.

The launcher icon family, the in-app mark and every generated image are drawn
from the single master `icon_dark.png` in the repository root, supplied by the
owner. The master is used as it is: it is never recoloured, filtered or
arbitrarily cropped, and no artwork from another player is part of it.

Axolotl Music is released under the **GNU General Public License, version 3 only**
(`GPL-3.0-only`, see `LICENSE`).

## Third-party notices

Axolotl Music DE is licensed under the GNU General Public License, version 3 only (`GPL-3.0-only`; see `LICENSE`) and includes third-party open-source components, each under its own license as listed below.

Portions of this software were originally contributed to the public PixelPlayer repository under the MIT License. Those contributions remain licensed under the MIT License, and their notice is preserved as required in `licenses/AXOLOTL_CONTRIBUTORS.txt`. The MIT License is compatible with the GPL-3.0, so those portions are distributed here as part of a GPL-3.0-only program. Portions of the logic and architecture are derived from PixelPlayerOSS, which is GPL-3.0.

The full text of every license listed here is bundled in `licenses/texts/`.

## PixelPlayer contributors

| Component | Source / Repository | License |
| --- | --- | --- |
| PixelPlayer Contributors | Theo Vilardo & open-source contributors · `https://github.com/PixelPlayerHQ/PixelPlayer` | MIT License |
| PixelPlayerOSS (Upstream Android) | Theo Vilardo · maintained by lostf1sh · `https://github.com/PixelPlayerHQ/PixelPlayerOSS` | GPL-3.0 |
| PixelPlayer Desktop (reference for the desktop edition and its lyrics system) | adlifarizi · `https://github.com/adlifarizi/PixelPlayerDesktop` | GPL-3.0 |

## Metrolist (desktop and Android base)

The desktop and Android editions build on Metrolist (Metrolist-KMP), imported
with the authorization of its original developer and distributed under the
GPL-3.0 Metrolist already carries. The Android app on branch `axolotl-music-apk`
is a clone of Metrolist, imported under `android/` and used with the
authorization of its original developer. Its notices and credit stay intact
(`contributorsde.json`, group `thirdparty`, and the About screen). On the
desktop edition the latest Metrolist music-video engine is ported
(`MusicVideoResolver`, `MusicVideoCounterpart`, the shared/Android/iOS/desktop
`VideoPlayer` and desktop `LoopingVideoInput`) for songs that have a music
video.

| Component | Source / Repository | License |
| --- | --- | --- |
| Metrolist (desktop and Android base) | mostafaalagamy & contributors · `https://github.com/mostafaalagamy/Metrolist` | GPL-3.0 |
| Metrolist (`android/`) | mostafaalagamy & contributors · `https://github.com/mostafaalagamy/Metrolist` | GPL-3.0 |
| InnerTubeX | MetrolistGroup · `https://github.com/MetrolistGroup/innertubex` | GPL-3.0 |

## BitChord, Vivi Music and the Apple player credits

BitChord (`kushagrasinghx/BitChord`, release `v1.10.1` Hotfix, commit
`f4170ce`, on top of the earlier `06b6585` import; earlier reference commit
`a085ac6`): UI — verbatim import of the BitChord `v1.10.1` Hotfix player UI
module (`android/bitchordPlayer/` on the Android branch and `bitchordPlayer/`
on the desktop branch, wired through `PlayerHost`), the Apple Wrapped style,
and the BitChord desktop (UI) branch surface, plus the glass shapes, iOS switch
and iOS menu panel ports on Android. Backend — verbatim import of BitChord's
shared data, network and playback core into the desktop `bitchordBackend/`
module (InnerTubeX stream catalog, NewPipe failsafe and URL probing), used as
the primary desktop audio stream resolver with Metrolist's resolver as
last-resort fallback. Authorized by the owner on 2026-12-09 and extended on
2026-12-18 to the full `v1.10.1` Hotfix UI, backend and desktop (UI) branch.

| Component | Source / Repository | License |
| --- | --- | --- |
| BitChord (`kushagrasinghx/BitChord`, `v1.10.1` Hotfix) | Kushagra Singh & contributors · `https://github.com/kushagrasinghx/BitChord` | GPL-3.0 |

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
| Convx player glyph drawables (`android/androidApp/src/main/res/drawable/convx_*.xml`, copied from Convx's `flamingo_*` play, pause, rewind, forward, favorite, more and volume vectors) | cosmictaserdev-creator · `https://github.com/cosmictaserdev-creator/Convx` | GPL-3.0 |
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
| Vivi Music (the owner's earlier edition) | vivizzz007 · `https://github.com/vivizzz007/vivi-music` | The owner's own work |

The settings *information architecture* (which settings sit together, in what
order and at what depth) was studied and re-expressed from scratch in this
repository's own types (2026-12-04). On 2026-12-18 the Vivi canvas engine method
was studied and re-implemented in the desktop shared module: a Vivi catalogue
lookup that matches a track by title, artist and album (diacritic-insensitive,
strict three-way match) and resolves its animated canvas artwork. No Vivi file,
asset or artwork is copied into this repository.

## Bundled fonts

| Asset | Source | License |
| --- | --- | --- |
| Google Sans Flex (`gflex_variable.ttf`) | `https://fonts.google.com/specimen/Google+Sans+Flex` | SIL Open Font License 1.1 |
| Material Symbols (the in-app glyph set) | `https://fonts.google.com/icons` | Apache-2.0 (`android/assets/material-symbols/LICENSE`) |

## Native runtime audio engine

| Component | Source / Repository | License |
| --- | --- | --- |
| libmpv (`libmpv.so.2`, `mpv-2.dll`) | `https://github.com/mpv-player/mpv` | LGPL-2.1-or-later / GPL-2.0-or-later |
| FFmpeg, through JavaCV | desktop transcoding and tagging | LGPL-2.1-or-later / GPL-2.0-or-later (build dependent) |
| yt-dlp sidecars | desktop stream resolution | Unlicense |
| bgutil YouTube POT provider | desktop stream resolution | See `bgutil-ytdlp-pot-provider` upstream |
| `metro-wv2-helper.exe` | desktop WebView2 helper | Built from this repository's own sources |
| SQLite (library store, `sqlite-jdbc`) | desktop library store | Public domain (SQLite), Apache-2.0 (JDBC driver) |

## User interface and Compose Multiplatform

| Library | Coordinates / Source | License |
| --- | --- | --- |
| Compose Multiplatform (Desktop) | `org.jetbrains.compose:compose-desktop` | Apache-2.0 |
| Compose Material 3 | `androidx.compose.material3` | Apache-2.0 |
| Skiko (Skia Multiplatform Graphics) | `org.jetbrains.skiko:skiko-awt` | Apache-2.0 |
| NavigationEvent Compose | `androidx.navigationevent:navigationevent-compose:1.1.1` | Apache-2.0 |
| Reorderable LazyList | `sh.calvin.reorderable:reorderable:2.4.3` | Apache-2.0 |
| MaterialKolor (M3 Dynamic Colors) | `com.materialkolor:material-kolor:2.0.2` | MIT |
| FileKit (Native File Picker) | `io.github.vinceglb:filekit-dialogs:0.16.0` | MIT |
| Lottie Compose | `com.airbnb.android:lottie-compose` | Apache-2.0 |
| Smooth corner rect | `com.github.racra:smooth-corner-rect-android-compose` | see upstream |

## Audio metadata and platform integration

| Library | Coordinates / Source | License |
| --- | --- | --- |
| JAudioTagger | `net.jthink:jaudiotagger:3.0.1` | LGPL-3.0 |
| Vorbis Java Core | `org.gagravarr:vorbis-java-core:0.8` | Apache-2.0 |
| Java Native Access (JNA) | `net.java.dev.jna:jna:5.16.0` | LGPL-2.1 / Apache-2.0 |
| Directory Watcher | `io.methvin:directory-watcher:0.19.1` | Apache-2.0 |
| DBus Java Core (MPRIS / Linux) | `com.github.hypfvieh:dbus-java-core:5.1.0` | LGPL-3.0 / Apache-2.0 |
| Nucleus (tray, decorated window, media controls, launcher) | `dev.nucleusframework:*` | see upstream |

## Data, serialization and networking

| Library | Coordinates / Source | License |
| --- | --- | --- |
| Kotlin Standard Library | `org.jetbrains.kotlin:kotlin-stdlib` | Apache-2.0 |
| Kotlin Coroutines | `org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1` | Apache-2.0 |
| Kotlin Coroutines Swing | `org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.1` | Apache-2.0 |
| Kotlinx Serialization JSON | `org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0` | Apache-2.0 |
| SnakeYAML | `org.yaml:snakeyaml:2.4` | Apache-2.0 |
| OkHttp Client | `com.squareup.okhttp3:okhttp:4.12.0` | Apache-2.0 |
| Koin Core & Compose | `io.insert-koin:koin-core:4.0.2` | Apache-2.0 |
| Ktor client and server | `io.ktor:*` | Apache-2.0 |
| kotlinx-datetime | `org.jetbrains.kotlinx:kotlinx-datetime` | Apache-2.0 |
| Multiplatform Settings | `com.russhwolf:multiplatform-settings*` | Apache-2.0 |
| jsoup (HTML parsing) | `org.jsoup:jsoup` | MIT |
| NewPipeExtractor | `com.github.TeamNewPipe:NewPipeExtractor` | GPL-3.0 |
| ONNX Runtime (compile-only, BitChord backend) | `com.microsoft.onnxruntime:onnxruntime` | MIT |
| Coil 3 (image and artwork loading) | `io.coil-kt.coil3:*` | Apache-2.0 |

## Text parsing and romanization

| Library | Coordinates / Source | License |
| --- | --- | --- |
| Kuromoji IPADIC (Japanese) | `com.atilika.kuromoji:kuromoji-ipadic:0.9.0` | Apache-2.0 |
| Pinyin4j (Chinese) | `com.belerweb:pinyin4j:2.5.1` | BSD |
| TinyPinyin | `com.github.promeG:tinypinyin` | Apache-2.0 |
| ICU4J (Unicode / Text) | `com.ibm.icu:icu4j:76.1` | Unicode-3.0 / ICU License |

## Android edition — platform and runtime

| Library | Coordinates / Source | License |
| --- | --- | --- |
| AndroidX Core, Activity, Lifecycle, Browser, WorkManager | `androidx.core`, `androidx.activity`, `androidx.lifecycle`, `androidx.browser`, `androidx.work` | Apache-2.0 |
| AndroidX Media3 (ExoPlayer, session, UI, datasource, decoder) | `androidx.media3:*` | Apache-2.0 |
| AndroidX Room and SQLite | `androidx.room3:*`, `androidx.sqlite:sqlite-bundled` | Apache-2.0 |
| AndroidX DataStore | `androidx.datastore:datastore-preferences` | Apache-2.0 |
| AndroidX Navigation3 and NavigationEvent | `androidx.navigation3:*`, `androidx.navigationevent:*` | Apache-2.0 |
| AndroidX Core SplashScreen | `androidx.core:core-splashscreen` | Apache-2.0 |
| desugar_jdk_libs (Java library desugaring) | `com.android.tools:desugar_jdk_libs_nio` | GPL-2.0 with the Classpath exception |
| Hilt / Dagger (dependency injection) | `com.google.dagger:hilt-android` | Apache-2.0 |
| Shizuku (privileged APIs) | `dev.rikka.shizuku:*` | Apache-2.0 |
| Coil 3 (image loading) | `io.coil-kt.coil3:*` | Apache-2.0 |
| Timber (logging) | `com.jakewharton.timber:timber` | Apache-2.0 |
| Kaml (YAML) | `com.charleskorn.kaml:kaml` | Apache-2.0 |
| Kotlinx Protobuf / protobuf-javalite | `com.google.protobuf:protobuf-javalite` | BSD-3-Clause |
| ZXing core and Android Embedded | `com.google.zxing:core`, `com.journeyapps:zxing-android-embedded` | Apache-2.0 |
| uCrop (image cropping) | `com.github.yalantis:ucrop` | Apache-2.0 |
| Shimmer (Compose placeholder) | `com.valentinilk.shimmer:compose-shimmer` | see upstream |
| Markdown renderer (Mikepenz) | `com.mikepenz:multiplatform-markdown-renderer*` | Apache-2.0 |
| NewPipeExtractor | `com.github.TeamNewPipe:NewPipeExtractor` | GPL-3.0 |
| Guava | `com.google.guava:guava` | Apache-2.0 |
| Commons Lang | `org.apache.commons:commons-lang3` | Apache-2.0 |
| Brotli decoder | `org.brotli:dec` | MIT |
| JUnit (test only) | `junit:junit` | EPL-1.0 |

## How to verify a copy you downloaded

Every release publishes `SHA256SUMS` next to the installers and the two APKs.
The site's *Terms* page documents where the downloads come from and how to verify
them; the signature of both APKs can be checked with
`apksigner verify --print-certs AxolotlMusic-<version>-<flavour>.apk`.

## Reporting an attribution problem

If a component is missing from this index, or an entry names the wrong licence,
open an issue at `https://github.com/PiBOH/axolotl-music/issues` with the
component and its source. A missing attribution is a defect, not a detail: it is
added to `Licences_attributions.md` (and its in-app slice
`THIRD_PARTY_NOTICES.md`) in the same change that fixes it.
