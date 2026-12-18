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
  attribution**, built from `desktop/src/main/resources/licenses/THIRD_PARTY_NOTICES.md`
  and `contributorsde.json`;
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
(`GPL-3.0-only`, see `LICENSE`). Every component below is compatible with that
licence or is used in a way that keeps it.

## Lineage and upstream projects

| Component | Source | Licence | What is used |
| --- | --- | --- | --- |
| Vivi Music (the owner's earlier edition) | `vivizzz007/vivi-music` | The owner's own work | The settings *information architecture* (which settings sit together, in what order and at what depth) was studied and re-expressed from scratch in this repository's own types (2026-12-04). On 2026-12-18 the Vivi canvas engine method was studied and re-implemented in the desktop shared module: a Vivi catalogue lookup that matches a track by title, artist and album (diacritic-insensitive, strict three-way match) and resolves its animated canvas artwork. No Vivi file, asset or artwork is copied into this repository. |
| BitChord (`kushagrasinghx/BitChord`, `v1.10.1` Hotfix, commit `f4170ce`) | Source and installed app `com.music.bitchord`; earlier reference commit `a085ac6` | GPL-3.0 | UI: verbatim import of the BitChord `v1.10.1` Hotfix player UI module (`android/bitchordPlayer/` on the Android branch and `bitchordPlayer/` on the desktop branch, wired through `PlayerHost`), the Apple Wrapped style, and the BitChord desktop (UI) branch surface, plus the glass shapes, iOS switch and iOS menu panel ports on Android. Backend: verbatim import of BitChord's shared data, network and playback core into the desktop `bitchordBackend/` module (InnerTubeX stream catalog, NewPipe fallsafe and URL probing), used as the primary desktop audio stream resolver with Metrolist's resolver as last-resort fallback. Authorized by the owner on 2026-12-09 and extended on 2026-12-18 to the full `v1.10.1` Hotfix UI, backend and desktop (UI) branch. |
| PixelPlayer Contributors | `PixelPlayerHQ/PixelPlayer` | MIT | Portions originally contributed to the public PixelPlayer repository; notice preserved in `licenses/AXOLOTL_CONTRIBUTORS.txt`. |
| PixelPlayerOSS (upstream Android) | `PixelPlayerHQ/PixelPlayerOSS` | GPL-3.0 | Portions of the logic and architecture of the desktop edition are derived from it. |
| Metrolist (`mostafaalagamy/Metrolist`, Metrolist-KMP) | `mostafaalagamy/Metrolist` | GPL-3.0 | Base codebase for the desktop and Android editions, imported with the original developer's authorisation (2026-12-09). The Android tree under `android/` is a fork; its notices and credit are kept intact (`contributorsde.json`, group `thirdparty`, and the About screen). On the desktop edition the latest Metrolist music-video engine was ported (`MusicVideoResolver`, `MusicVideoCounterpart`, the shared/Android/iOS/desktop `VideoPlayer` and desktop `LoopingVideoInput`) for songs that have a music video. |
| InnerTubeX | `MetrolistGroup/innertubex` (`com.github.MetrolistGroup.innertubex`) | GPL-3.0 | YouTube Music client used by the fork. |

## Additional third-party credits

| Component | Source | Licence |
| --- | --- | --- |
| BitChord icon set (`V17AppleGlyphs`) and player UI icons | `kushagrasinghx/BitChord` | GPL-3.0 |
| Convx transport marks (`V17AppleGlyphs`) | `cosmictaserdev-creator/Convx` | See repository |
| Convx HIG credit glyphs (`HigGlyphs`) | `cosmictaserdev-creator/Convx` | Apache-2.0 |
| Zemer Cipher (BotGuard PoToken and player cipher, Android) | `ZemerTeam/zemer-cipher` | GPL-3.0 |
| ViviMusic Canvas catalogue (motion artwork index) | `ViviMusicGroup/vivimusicanvas` | GPL-3.0 |
| Tidal public catalogue (motion artwork lookup) | `https://api.tidal.com` | Tidal terms of service |

## Bundled fonts

| Asset | Source | Licence |
| --- | --- | --- |
| Google Sans Flex (`gflex_variable.ttf`) | `fonts.google.com/specimen/Google+Sans+Flex` | SIL Open Font License 1.1 |
| Material Symbols (the in-app glyph set) | `fonts.google.com/icons` | Apache-2.0 (`android/assets/material-symbols/LICENSE`) |

## Native binaries and data shipped with the application

| Component | Where | Licence |
| --- | --- | --- |
| libmpv (`libmpv.so.2`, `mpv-2.dll`) | desktop audio engine | LGPL-2.1-or-later / GPL-2.0-or-later (build dependent) |
| FFmpeg, through JavaCV | desktop transcoding and tagging | LGPL-2.1-or-later / GPL-2.0-or-later (build dependent) |
| yt-dlp sidecars | desktop stream resolution | Unlicense |
| bgutil YouTube POT provider | desktop stream resolution | See `bgutil-ytdlp-pot-provider` upstream |
| `metro-wv2-helper.exe` | desktop WebView2 helper | Built from this repository's own sources |
| SQLite | desktop library store (`sqlite-jdbc`) | Public domain (SQLite), Apache-2.0 (JDBC driver) |

## Desktop edition — user interface and Compose

| Library | Coordinates | Licence |
| --- | --- | --- |
| Compose Multiplatform (Desktop) | `org.jetbrains.compose:compose-desktop` | Apache-2.0 |
| Compose Material 3 | `androidx.compose.material3` | Apache-2.0 |
| Skiko (Skia Multiplatform Graphics) | `org.jetbrains.skiko:skiko-awt` | Apache-2.0 |
| NavigationEvent Compose | `androidx.navigationevent:navigationevent-compose` | Apache-2.0 |
| Reorderable LazyList | `sh.calvin.reorderable:reorderable` | Apache-2.0 |
| MaterialKolor (M3 dynamic colours) | `com.materialkolor:material-kolor` | MIT |
| FileKit (native file picker) | `io.github.vinceglb:filekit-dialogs` | MIT |
| Lottie Compose | `com.airbnb.android:lottie-compose` | Apache-2.0 |
| Smooth corner rect | `com.github.racra:smooth-corner-rect-android-compose` | See upstream |

## Desktop edition — audio metadata and platform integration

| Library | Coordinates | Licence |
| --- | --- | --- |
| JAudioTagger | `net.jthink:jaudiotagger` | LGPL-3.0 |
| Vorbis Java Core | `org.gagravarr:vorbis-java-core` | Apache-2.0 |
| Java Native Access (JNA) | `net.java.dev.jna:jna` | LGPL-2.1 / Apache-2.0 |
| Directory Watcher | `io.methvin:directory-watcher` | Apache-2.0 |
| DBus Java Core (MPRIS / Linux) | `com.github.hypfvieh:dbus-java-core` | LGPL-3.0 / Apache-2.0 |
| Nucleus (tray, decorated window, media controls, launcher) | `dev.nucleusframework:*` | See upstream |

## Data, serialization and networking

| Library | Coordinates | Licence |
| --- | --- | --- |
| Kotlin Standard Library | `org.jetbrains.kotlin:kotlin-stdlib` | Apache-2.0 |
| Kotlin Coroutines (core, swing, guava) | `org.jetbrains.kotlinx:kotlinx-coroutines-*` | Apache-2.0 |
| Kotlinx Serialization JSON | `org.jetbrains.kotlinx:kotlinx-serialization-json` | Apache-2.0 |
| SnakeYAML | `org.yaml:snakeyaml` | Apache-2.0 |
| OkHttp | `com.squareup.okhttp3:okhttp` | Apache-2.0 |
| Ktor client and server | `io.ktor:*` | Apache-2.0 |
| Koin (core, compose, android) | `io.insert-koin:*` | Apache-2.0 |
| kotlinx-datetime | `org.jetbrains.kotlinx:kotlinx-datetime` | Apache-2.0 |
| Multiplatform Settings | `com.russhwolf:multiplatform-settings*` | Apache-2.0 |
| jsoup (HTML parsing) | `org.jsoup:jsoup` | MIT |
| NewPipeExtractor | `com.github.TeamNewPipe:NewPipeExtractor` | GPL-3.0 |
| ONNX Runtime (compile-only, BitChord backend) | `com.microsoft.onnxruntime:onnxruntime` | MIT |
| Coil 3 (image and artwork loading) | `io.coil-kt.coil3:*` | Apache-2.0 |

## Text parsing and romanization

| Library | Coordinates | Licence |
| --- | --- | --- |
| Kuromoji IPADIC (Japanese) | `com.atilika.kuromoji:kuromoji-ipadic` | Apache-2.0 |
| Pinyin4j (Chinese) | `com.belerweb:pinyin4j` | BSD |
| TinyPinyin | `com.github.promeG:tinypinyin` | Apache-2.0 |
| ICU4J (Unicode / text) | `com.ibm.icu:icu4j` | Unicode-3.0 / ICU licence |

## Android edition — platform and runtime

| Library | Coordinates | Licence |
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
| Shimmer (Compose placeholder) | `com.valentinilk.shimmer:compose-shimmer` | See upstream |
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
added to `THIRD_PARTY_NOTICES.md` (and to the About screen it feeds) in the same
change that fixes it.
