# Licences and attributions

This file is the repository-wide index of every third-party component both
editions of Axolotl Music carry. It exists so a reader can see, in one place,
what is bundled, under which licence, and where the full text is kept.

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
| Vivi Music (the owner's earlier edition) | `vivizzz007/vivi-music` | The owner's own work; no file is reused here | The *information architecture* of the settings screen only — which settings sit together, in what order, at what depth, and which of those rows open a page or a dialog of their own — re-expressed from scratch in this repository's own types. No code, string, asset, layout or artwork from it is present in either edition. Observed both in a temporary clone outside the repository and on the owner's device, and walked page by page on the device for the distribution (2026-12-04). |
| BitChord | Installed app `com.music.bitchord` on the owner's device; source `kushagrasinghx/BitChord` at commit `a085ac6` | GPL-3.0 | The Apple Music style full player, mini player and the year-in-review story (segmented progress, one fact per card, opening year card, busiest-day and golden-hour cards, artist and song reveals, exploration counters and the closing summary) were inspected on the device, recorded card by card and checked frame by frame against the extracted video frames, then rewritten from scratch with this repository's own composables, icons and strings. The same holds for the Replay's card order, its decorations (the tilted cover mosaic, the rings, the year dot grid, the hour clock, the arcs behind the covers and the confetti) and its tap-only advance. The same applies to the player's opening and closing motion (the artwork growing into place, the downward drag with its threshold and its spring back, measured from a screen recording) and to the inline queue (the artwork collapsing to a row, the *Coda* heading and the list above the unchanged controls), the transport bar (the two rounded double chevrons either side of the play/pause glyph, the accent-filled scrubber with its elapsed and remaining times, the volume track) and the utility row (the lyrics button, the grouped shuffle / queue-count / repeat pill and the queue button that carries the artwork's accent), plus the mini player's pill shape, its rounded double skip and the thin progress line along its bottom edge. Ported into the Android edition under the owner's explicit authorization, with the source read from a temporary clone outside this repository: the corner geometry (`ContinuousCornerShape` and `SquirclePillShape`) is `android/shared/src/commonMain/kotlin/com/metrolist/shared/ui/glass/GlassShapes.kt`, the iOS switch is `shared/ui/components/IosSwitch.kt`, which the settings switch reaches through `ExpressiveSwitch`, and the iOS menu panel (`shared/ui/glass/IosMenu.kt`) draws the player's overflow actions, with the floating navigation bar restyled on the same corners and glass in `shared/ui/navigation/FloatingNavigationBar.kt`. No screenshot, font or drawable from it ships in either edition. |
| backdrop | `Kyant0/backdrop` v2.0.0, vendored as source | Apache-2.0 | The liquid glass pipeline under the player and mini player: layer capture, `RenderEffect` blur, `RuntimeShader` lens refraction, the directional highlight and the shadow. Vendored (not an AAR) so it compiles against this project's Compose, with the package renamed to `com.metrolist.shared.ui.glass.backdrop` and the backdrop resolution scale kept. |
| PixelPlayer Contributors | `PixelPlayerHQ/PixelPlayer` | MIT | Portions originally contributed to the public PixelPlayer repository; notice preserved in `licenses/AXOLOTL_CONTRIBUTORS.txt`. |
| PixelPlayerOSS (upstream Android) | `PixelPlayerHQ/PixelPlayerOSS` | GPL-3.0 | Portions of the logic and architecture of the desktop edition are derived from it. |
| Metrolist (Android edition) | `mostafaalagamy/Metrolist` | GPL-3.0 | The Android tree under `android/` is a fork imported with its original developer's authorisation; its notices and credit are kept intact (`contributorsde.json`, group `thirdparty`, and the About screen). Nothing else on that branch is copied from another player. |
| InnerTubeX | `MetrolistGroup/innertubex` (`com.github.MetrolistGroup.innertubex`) | GPL-3.0 | YouTube Music client used by the fork. |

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
