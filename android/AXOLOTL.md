# Axolotl Music APK — provenance and layout

This branch, `axolotl-music-apk`, is the Android edition of Axolotl Music.
It is not the desktop edition: `main` and its tree are untouched here.

## Where the code comes from

The Android application is **Metrolist**, imported as it is upstream:

- repository: `https://github.com/mostafaalagamy/Metrolist`
- branch `main`, commit `647341ac5144952750b0e6e4810423da732112ba` (29 Nov 2026)
- submodules populated in place, at their pinned commits:
  `metroproto` (`c65557e90e90c23e62101e69bbdc98af9f6c7ce5`) and
  `opusDecoder/src/main/jni/libopus` (`a8b2545eec71e0f53ecead2d583e7b6baa42684d`)
- imported verbatim under `android/`; only what this file lists differs
- used with the authorization of Metrolist's original developer
- license: GPL-3.0, as shipped in `android/LICENSE`; the credit required by
  AGENTS.md lives in
  `desktop/src/main/resources/licenses/THIRD_PARTY_NOTICES.md`

Upstream files keep their own names and contents, including `android/README.md`,
`android/LICENSE` and `android/AGENTS.md`. When upstream and this file disagree,
this file wins for the branch and the upstream one stays as documentation of the
imported project. The two submodules are committed as plain directories: this
branch has no `.gitmodules`, so a clone gets the sources directly.

## Layout

`android/` is an **independent Gradle build**: its own `settings.gradle.kts`,
its own `gradlew` and its own module set (`:shared`, `:androidApp`,
`:desktopApp`, `:listenTogetherProto`, `:opusDecoder`, `:metroproto`). The
repository root keeps the desktop build, so the two never share a settings file:

- desktop: `./gradlew :desktop:assemble` from the repository root
- Android: `cd android && ./gradlew :androidApp:assembleDebug`

## Version

The APK version is Metrolist's own `x.y.z` plus a fourth digit of ours:

- `x.y.z`: `appVersion` in `android/gradle.properties`, upstream's value
  (`14.0.1` at this import). Never rewritten by us.
- the whole version and the code: value lines 1 and 2 of the repository's
  `version.txt` (`14.0.1.2` and `155002` today),
  read by `android/androidApp/build.gradle.kts`.
- line 3 is the APK channel (`dev`), and only the fourth number of line 1 moves
  between our updates, with line 2 following it.

Bump the fourth number on line 1, and line 2 with it, when the APK changes.

## What Axolotl Music adds

- the project's own identity: `applicationId = com.piboh.axolotl` (the same
  developer namespace as the desktop edition's `com.piboh.axolotl.desktop`;
  the Kotlin namespace stays `com.metrolist.android`) and the launcher label
  `Axolotl Music`;
- the two shipping variants, `gms` and `foss`, of the same application: `gms`
  keeps the Google Play Services car descriptor, `foss` removes it through
  `androidApp/src/foss/AndroidManifest.xml`;
- the update check: `AppUpdateManager` reads `PiBOH/axolotl-music` instead of
  Metrolist's repository, picks the flavor of the installed build, and takes the
  version from the APK asset name because our releases carry the desktop tag;
  `ReleaseVersion` gained the fourth number for that (`14.0.1.2`), and a
  three-number version still compares as before. Donate and Lead Developer keep
  their original Metrolist links;
- the release signing, read from the environment (`KEYSTORE_PATH`,
  `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) — the keystore itself is
  never committed;
- the version wiring above;
- two adaptations so the build survives a checkout path that contains spaces
  (this repository lives under `.../8 - GitHub PiBOH/...`):
  - `shared/build.gradle.kts` drops the `room.schemaLocation` KSP argument when
    the path has whitespace, because KSP rejects an argument containing it; the
    schema export is skipped there instead of failing the build;
  - `opusDecoder/src/main/jni/CMakeLists.txt` omits the
    `-ffile-prefix-map=<checkout>` flag in that case, because clang receives it
    unquoted from Ninja and cannot parse it;
  - the build has to run with `--no-configuration-cache`, because the KSP task's
    Room argument cannot be serialized under a path with spaces.
- next block of work: the device-sync feature — pairing, presence and playback
  snapshots against `sync-server`, sharing the `:sync` protocol the desktop
  edition already speaks.

Nothing else: no desktop code, no Vivi-derived code, no second player.

## Build

Metrolist's root `build.gradle.kts` requires **JDK 25.0.5.1 or newer** and checks
it at configuration time; the Android SDK needs platform `android-37.1`,
build-tools, NDK `30.0.16248370` and CMake `4.1.2` (declared in
`android/gradle/libs.versions.toml`).

```bash
export JAVA_HOME="/path/to/jdk-25.0.5.1"      # 25.0.5+8 is rejected by upstream
export ANDROID_HOME="$LOCALAPPDATA/Android/Sdk"
cd android

# Debug build of one variant
./gradlew :androidApp:assembleGmsDebug --no-configuration-cache

# Signed release, both variants (the keystore comes from the environment)
export KEYSTORE_PATH=/path/to/release.keystore KEYSTORE_PASSWORD=… KEY_ALIAS=… KEY_PASSWORD=…
./gradlew :androidApp:assembleGmsRelease :androidApp:assembleFossRelease --no-configuration-cache
# → android/androidApp/build/outputs/apk/{gms,foss}/release/
```

Verified on 29 Nov 2026: `BUILD SUCCESSFUL in 11m 19s`, exit 0, and
`aapt2 dump badging` on the result reports
`versionCode='155001' versionName='14.0.1.1'`.

Signing for a release build uses the `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`,
`KEY_ALIAS` and `KEY_PASSWORD` environment variables of the upstream build.

## Desktop base — authorization (2026-12-09)

The owner asked Metrolist's main developer, **nyx**, for permission to build the
desktop edition on this imported tree. He authorized the rebrand. The record
lives in the repository's `AGENTS.md`, under *Authorization record — Metrolist
desktop base*; this section only records the consequences for this tree:

- **Scope:** the reuse covers `shared/` and `desktopApp/`, the Kotlin
  Multiplatform desktop edition of Metrolist, as the base of Axolotl Music on
  Windows, Linux and macOS, under this project's name and icon.
- **Condition:** the donation links stay. *Donate* and *Lead Developer* keep
  their Metrolist URLs, in the APK and on the desktop. The GPL-3.0 notices and
  the credits do not move either.
- **One desktop line.** The owner chose that this base replaces the current
  desktop edition; it is not a second app, and there is no second set of
  installers.
- **Device sync stays.** The client already lives in
  `shared/src/commonMain/.../devicesync/` on Ktor WebSocket, so the desktop host
  reuses it together with `DeviceSyncApplyPolicy` and its tests. Our `sync/`
  module (OkHttp) retires then; the `sync-server` relay and its wire format do
  not change.

Nothing is migrated yet: this is the authorization and the plan.
