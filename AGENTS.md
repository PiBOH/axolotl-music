# AGENTS.md

Instructions for AI coding agents working in this repository.

## HARD RULE — original work only

**No file in this repository may copy, port, translate, decompile or otherwise
reuse any part of another music player** — its source code, resources, strings,
assets, UI, database schema, artwork or naming. Not now, and not in any future
change.

This is a copyright matter, not a style preference. A previous mobile edition of
this project was removed for exactly this reason and is not coming back: do not
restore it from an old copy, a stash, a fork, a backup folder or a search result,
do not "port", "cherry-pick" or "sync with upstream", and do not recreate the
retired branches.

If a task looks like it needs code from another player, do not use it: implement
the behaviour from public APIs and documentation, or stop and say the task needs
an original implementation.

The desktop edition, `main`, is **Axolotl Music DE** and nothing else: every file
there is original work under the rule above.

The Android edition is the one authorized exception, and it lives only on branch
`axolotl-music-apk`: it is a **clone of Metrolist** (`android/`), imported as it
is upstream and used with the authorization of Metrolist's original developer.
That import is therefore not this project's original work and is not held to the
rule above; this project's own contribution to it is the device-sync feature and
the version rule in § Versioning. `main` never contains `android/`, and no other
branch may import another player: a second exception is a decision for the owner,
not for an agent.

## 1. Project overview

Axolotl Music DE is a Compose Multiplatform music player for Windows, Linux and
macOS: a local library plus YouTube Music, Jellyfin, Navidrome and Subsonic
sources, synced lyrics, a JSON library store, device sync and an installer per
platform.

- **License**: GNU GPL v3.0 only (`GPL-3.0-only`, `LICENSE`). Reuse of this code
  follows that license; see `rules.md`.
- **Language/build**: Kotlin 2.x, Java 21 toolchain, Gradle Kotlin DSL.
- **Desktop UI**: Compose Multiplatform with Material 3 (expressive), a palette
  generated from the current artwork.
- **Audio engine**: libmpv through JNA (`data/player/mpv/`), streams resolved by
  `:innertube` and handed over with the headers mpv needs.
- **Storage**: one JSON store (`~/.axolotlmusic/device-sync.json`) plus
  `settings.json`; no database engine, no driver, no ORM.

## 2. Architecture and module structure

`settings.gradle.kts` declares `rootProject.name = "axolotl-music"` and these modules:

| Module | Type | Role |
|---|---|---|
| `desktop` | Kotlin JVM + Compose Multiplatform | The application (Windows / Linux / macOS) |
| `innertube` | Kotlin JVM | YouTube Music inner-API client |
| `lyricsProvider` | Kotlin JVM | Lyrics providers + shared lyric model |
| `spotify` | Kotlin JVM | Spotify auth + playlist import |
| `sync` | Kotlin JVM | Device-sync model + WebSocket client |
| `sync-server` | Node.js (not a Gradle module) | WebSocket relay for device pairing + mailbox |
| `listen-together-server` | Node.js (not a Gradle module) | Listen Together rooms (create, approve, relay, reconnect) |

Both Node services are ours, deployed on Render from `render.yaml` (services
`axolotl-device-sync` and `axolotl-listen-together`), and both are licensed
`GPL-3.0-only`. `listen-together-server/README.md` documents the room protocol; the
app's default addresses are the `wss://<service>.onrender.com` host names, and
Settings can override them.

Key paths:

- `desktop/src/main/kotlin/com/piboh/axolotl/desktop/` — the application
  (`data/`, `domain/`, `presentation/`, `platform/`, `ui/theme/`, `di/`).
- `desktop/src/main/composeResources/drawable/` — the 154 vector icons.
- `desktop/src/main/resources/icons/` — `icon.ico`, `icon.icns`, `icon.png`.
- `installer/windows/` — the Inno Setup script.
- `.github/workflows/` — CI (per-OS desktop builds + auto-release).

`innertube`, `lyricsProvider`, `spotify` and `sync` are **pure JVM**: do not
introduce Android or platform desktop dependencies there, or you break the build.

## 3. Code conventions and development guidelines

### Branches — one development branch

- `main` (default) — program code, docs, `version.txt`, workflows, releases.
- `gh-pages` — the website only. Its root **is** the site. A push there deploys
  through `pages-deploy.yml`, which also lives on `gh-pages` so the push carries
  its own workflow. The copy on `main` feeds `schedule` and `workflow_dispatch`.
- `axolotl-music-apk` — the Android app: Metrolist imported as it is under
  `android/`, plus this project's device sync. It is a branch off `main`, so the
  desktop tree is still present and still builds with the root `./gradlew`;
  `android/` is an **independent Gradle build** with Metrolist's own wrapper and
  settings file, so the two never share one. Build the APK with
  `cd android && ./gradlew :androidApp:assembleDebug --no-configuration-cache`
  (JDK 25.0.5.1 or newer — upstream rejects 25.0.5 — plus SDK platform
  android-37.1, NDK 30.0.16248370 and CMake 4.1.2; the flag is required because
  KSP cannot cache its Room argument under a checkout path with spaces).
  `android/AXOLOTL.md` records the import, the two upstream files adapted to
  such a path and the measured result. The application is `com.piboh.axolotl`,
  labelled `Axolotl Music`, and ships as two signed flavors — `gms` (keeps the
  Play Services car descriptor) and `foss` (removes it) — built with
  `:androidApp:assembleGmsRelease :androidApp:assembleFossRelease`; the signing
  key comes from `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and
  `KEY_PASSWORD`, and the keystore itself is never committed.
  Imported from `https://github.com/mostafaalagamy/Metrolist`, branch `main`,
  commit `647341ac5144952750b0e6e4810423da732112ba` (29 Nov 2026).
- **No scratch branches, ever**: do the work on `main` and verify it through the
  normal pipeline.
- The official repository is **`PiBOH/axolotl-music`**. Every link in code, docs,
  the installer and CI points there: `https://github.com/PiBOH/axolotl-music`,
  `.../blob/main/<file>`, `.../releases`, `.../issues`.

### Commits

- Conventional Commits (`feat:`, `fix:`, `ci:`, `refactor:`, `docs:`, `chore:`,
  `perf:`) with an optional scope, e.g. `feat(sync): …`.
- Keep the subject near 50 characters and put the rest — what changed and why —
  in the body after a blank line.
- **No co-author trailer and no "generated with" line.** Never add
  `Co-Authored-By:`, whoever the tool is.
- Commit and push after every change (the project's standing rule).
- A change to program code, workflows, `installer/`, `version.txt`, icons or the
  shared JVM modules is released with a commit message starting with `v` plus the
  full version from `version.txt`: `v<prefix>_DE-<de>[-<channel>]: <short
  description>`. Documentation-only changes (README, AGENTS.md, CHANGELOG.md,
  TODO.md) do not take the `v` prefix. The website lives on `gh-pages` and does
  not either.
- **Website changes are silent**: a site commit is pushed on `gh-pages` and
  nothing else in the repository mentions it — no changelog entry, no TODO item,
  no release note.

### Versioning

`version.txt` is the single source of truth. It holds six values on `main`, one
per line: 1. release prefix version, 2. prefix version code, 3. prefix channel,
4. DE version, 5. DE version code, 6. DE channel. Branch `axolotl-music-apk`
carries a **seventh** value, the APK build digit, after the six above.
`version.txt` comments start with `#` and are ignored.

The **desktop edition** is `2.0.0-beta<N>`: line 4 stays `2.0.0`, line 6 carries
`beta<N>`, and every released change bumps `N` by one and the code on line 5.
The human-readable release string is `<prefix>_DE-<de>-<channel>` — for example
`6.0.8.11_DE-2.0.0-beta1` — and it is the `v` commit prefix. A docs-only change
bumps nothing.

The **APK edition** does not use that version. Value lines 1-3 of `version.txt`
carry it: line 1 the full `x.y.z.w`, line 2 its version code, line 3 its channel
(`dev`). The first three numbers are Metrolist's and are never rewritten; only
the fourth moves per update we ship, and line 2 with it.
`androidApp/build.gradle.kts` reads both lines straight in, so the name and the
code in the built APK are always the file's.

### Android edition — build, version, icon

- **One package, one label.** `applicationId` is `com.piboh.axolotl` and the
  label is `Axolotl Music` for both flavors (`gms`, `foss`); the desktop edition's
  group is `com.piboh.axolotl.desktop`, so the two never collide on a machine.
- **The APK reads `version.txt` lines 1-3.** Line 1 is the full `x.y.z.w` and
  becomes `versionName`, line 2 is `versionCode`, line 3 the channel. The first
  three digits are Metrolist's and are never rewritten; the fourth digit and the
  version code move together, by one, on every APK we ship.
- **Both flavors are built at the same time** from the same code, signed with the
  keystore already in the repository secrets, and none of them is published
  unless `aapt2 dump badging` reports `com.piboh.axolotl` with the name and code
  of `version.txt`.
- **The launcher icon family is this project's own artwork**: the mark of
  `desktop/icons/logo_axolotl.png` over the backgrounds the picker offers
  (`Axolotl`, `Axolotl Night`, `Axolotl Day`, `Axolotl Aurora`, `Axolotl Mono`).
  Metrolist artwork in `res/mipmap-*` or `res/drawable*` is a defect, not a
  detail: those directories carry our mark and nothing else.
- **The family is generated, not hand-drawn**: `android/scripts/generate_app_icons.py`
  lifts the mark out of the logo once and writes the layers — the raster mark per
  density (`drawable-{mdpi..xxxhdpi}/ic_launcher_mark.png`, 64 dp inside the
  108 dp canvas so every launcher mask keeps a margin), the gradient and solid
  backgrounds, and both the `mipmap-anydpi-v26` adaptive icons and the
  `mipmap-anydpi` layer-lists for older launchers. A new variant is added in one
  change: the generator's `VARIANTS`, the `AppIcon` enum in `IconUtils.kt`, the
  `activity-alias` in `AndroidManifest.xml` and its label in
  `shared/src/commonMain/composeResources/values/strings.xml`.
- The script only reads `desktop/icons/` and only writes inside
  `android/androidApp/src/main/res/`; `desktop/icons/` is never edited from this
  branch, and no generator output is committed outside that directory.

### Icons — one source of truth, one audit

- **Two layers, and a name lives in one of them.** In-app glyphs come from
  `MetrolistIcons`, `MetrolistIconsOutlined`, `MetrolistIconsFilled`,
  `MetrolistIconsRounded` and `MetrolistIconsBrand` in
  `shared/src/commonMain/kotlin/com/metrolist/shared/ui/icons/`; each one is built
  by `materialSymbol()` from a 960-unit Material Symbols path into a 24 dp
  `ImageVector`, so it scales to any size without a density folder. Everything the
  launcher, the notification, the widget and the splash draw is a resource in
  `androidApp/src/main/res/{drawable*,mipmap*,raw}`.
- **The visual set is the desktop edition's.** The same Material Symbols the
  desktop ships as `ic_rounded_*` in `desktop/src/main/composeResources/drawable/`,
  and the same mark: the resource layer is generated from
  `desktop/icons/logo_axolotl.png`. A new glyph is the desktop's glyph added here,
  never a second, unrelated drawing.
- **Every reference is checked**: `python android/scripts/icon_audit.py` from the
  repository root, no Gradle needed. It reads every `R.drawable|mipmap|raw.<name>`,
  every `@drawable/…`/`@mipmap/…` in the manifest and the resource XML, and every
  `Res.drawable.<name>` in the shared code, resolves each name in the module that
  owns it, and exits 1 on: a name with no asset (`MISSING`); an asset that draws
  nothing — 0 bytes, a broken PNG, a `<vector>` with no path, a `<bitmap>` with no
  `android:src`, an adaptive icon with no layer (`EMPTY`); a `@drawable/` layer
  inside a resource XML that is not there (`DANGLING`); an `AppIcon` variant
  without its preview, its `mipmap-anydpi-v26` adaptive icon or its manifest
  `activity-alias` (`APP ICON`); a `BuiltinPlaylist` icon identifier that neither
  `libraryCover` nor `autoPlaylistIconStyle` handles, which would render the
  generic queue glyph (`PLAYLIST ICON`); or a missing desktop mark or density
  (`DESKTOP MIRROR`). A green run prints what it covered: 262 references, 77
  asset files, 5 launcher variants, 8 playlist identifiers, 0 problems.
- **A new icon is added by name and then checked.** Put the file in the right
  `res` folder (any density, any flavor) or add the symbol to the generated icon
  objects, reference it, and run the audit. The compiler already catches a name
  that does not exist; the audit catches the ones that compile and draw nothing,
  which is the case that goes unnoticed.
- **A new launcher variant** still touches four places — the generator's
  `VARIANTS`, the `AppIcon` enum, the `activity-alias` and its label — and the
  audit checks all four.
- **An icon that resolves must also paint.** `IconRenderCheckTest`
  (`androidApp/src/test/kotlin/com/metrolist/android/icons/`) composes the real
  render path on Robolectric's native graphics, reads the pixels back and fails
  on a cell that holds no mark: every `ImageVector` in `MetrolistIcons`
  (`Outlined`, `Filled`, `Rounded`, `AutoMirrored` and the brand marks included),
  the two `androidApp` drawables drawn through `painterResource` — the Android
  Auto category row and each launcher-icon preview — and the eight builtin
  playlist covers. `theCheckRejectsWhatItIsMeantToCatch` proves the predicate
  itself: a transparent tint, an `alpha = 0f` layer and a `size(0.dp)` box are
  all reported blank. Run it with `cd android && ./gradlew
  :androidApp:testFossDebugUnitTest --tests
  "com.metrolist.android.icons.IconRenderCheckTest"`; the unit tests carry the
  merged Android resources (`testOptions.unitTests.isIncludeAndroidResources`),
  which the renderer needs.
- **`painterResource` loads a vector XML or a raster, never a `<bitmap>` wrapper.**
  The ink mark used to be `drawable/ic_launcher_mark_ink.xml`
  (`<bitmap android:src="@drawable/ic_launcher_mark" android:tint="…">`): a
  launcher draws it, `painterResource` cannot, and it threw
  `IllegalArgumentException: Only VectorDrawables and rasterized asset types are
  supported`, so the `Axolotl Day` and `Axolotl Mono` previews of the icon picker
  and the onboarding logo on a light theme never painted. The generator writes
  `drawable-{mdpi..xxxhdpi}/ic_launcher_mark_ink.png` in the ink colour instead,
  and no XML wraps a bitmap.

### Device Sync — the relay client

- **Two different features, two different names.** *Device Connect* is
  Metrolist's local-network pairing (`shared/src/*/…/deviceconnect`: LAN sockets,
  no server, its own settings). *Device Sync* is this project's relay pairing with
  the desktop edition (`shared/src/*/…/devicesync`, default
  `wss://axolotl-device-sync.onrender.com`). They share no code, state or
  setting, and a change to one never edits the other.
- **The wire format belongs to the relay.** `DeviceSyncMessageTypes` and the field
  names in `DeviceSyncEnvelope`/`DeviceSyncSnapshot` are the ones in
  `sync-server/` and in the desktop client (`sync/src/main/kotlin/com/piboh/axolotl/sync/`):
  renaming a field here makes the desktop stop reading it. Both ends ignore
  unknown fields, so a newer desktop may add one without breaking the phone.
- **One client per process**, reached through `AndroidDeviceSync.controller`; the
  settings page renders `DeviceSyncController.State` and never opens its own
  socket, so leaving the page does not drop the pairing.
- **Presence is per device, the pairing is per pair.** `pair_joined` carries
  both a `pairId` (the pairing) and a `peerDeviceId` (the other device), and a
  `presence` message is about one device id: the peer's online/offline state is
  matched against the stored `peerDeviceId`, never against the `pairId`, and a
  presence about this phone's own `deviceId` is ignored instead of turning the
  peer off.
- **A received snapshot moves the phone.** `AndroidDeviceSyncRuntime`
  (`androidApp/.../devicesync/`) is installed once by the app shell, so a
  snapshot is applied wherever the user is, not only while the settings page is
  open. `DeviceSyncApplyPolicy` (in `shared`, so the rules have a unit test)
  holds the desktop's: last-write-wins on `updatedAt` (a snapshot older than the
  last applied or older than this phone's own last push is dropped), the
  position is `positionMs` plus the time since `positionAtMs` only while the peer
  is playing and not resolving, an exact seek for `userSeek` or a drift over
  1.2 s — only on the track the snapshot names, because a peer that sends a
  track without its queue must not move whatever the phone is playing — and no
  play/pause while either side is still loading the audio.
  `DeviceSyncApplyPolicyTest` covers those three rules as decisions, and
  `DeviceSyncApplierTest` covers them as *effects* on the phone's player.
  Queue, index and position change; the phone's volume, repeat and shuffle stay
  its own. The phone still pushes on the *Send my playback* button only, so two
  devices cannot echo a snapshot back and forth.
- **The player is the only copy.** `DeviceSyncSnapshotApplier` installs the
  queue, seeks and plays through `PlayerConnection` (`playQueueFromRemote`,
  `seekToFromRemote`, `setPlayingFromRemote`), re-reads `currentSong` after the
  queue load so the seek lands on the track that load made current, and keeps no
  separate playback state. The settings page renders `DeviceSyncController.State`
  and the last received title as a delivery receipt; it never holds a second,
  visual-only playback.
- **The screen is registry-built and reachable.** The page lives in
  `shared/…/ui/settings/DeviceSyncSettings.kt` as
  `SettingsUiRegistryBuilder.deviceSyncPage`, registered by
  `SharedIntegrationsScreen` under `SettingsPageId.DEVICE_SYNC` (tone `CYAN`,
  `Devices` icon), and the Android host supplies it in
  `androidApp/…/ui/screens/settings/IntegrationsScreen.kt`. It shows this
  device's name and relay, the connection state, the peer with its online flag,
  the last snapshot's device and track, and the actions that do something: the
  enable switch, the pairing code, join, send, fetch, unpair.
- **The application is shared and tested.** The decide-and-apply loop is
  `shared/…/devicesync/DeviceSyncApplier.kt`, over a `DeviceSyncSink` port
  (`queueIds`, `currentTrackId`, `isPlaying`, `isLoading`, `currentPositionMs()`,
  `playQueue`, `seekTo`, `setPlaying`); the Android half is only the adapter in
  `androidApp/…/devicesync/DeviceSyncSnapshotApplier.kt`. `DeviceSyncApplierTest`
  (commonTest, run by `:shared:testAndroidHostTest`) feeds a snapshot in and
  asserts the phone ends on the peer's queue, the peer's index and its
  `userSeek` **exactly** (`42_123L`, not rounded), that an older `updatedAt`
  changes nothing, that nothing plays while `isResolving` is true, and that the
  echo of this phone's own push is dropped.
- **The phone publishes on its own.** `AndroidDeviceSyncRuntime` watches the
  current track, the play state and the loading flag, and one second after a
  change pushes the whole session — `PlayerConnection.deviceSyncPlayback()`
  reads the real queue, its index and the position, with
  `isResolving = isPlaybackLoading` — only while the relay is enabled and paired.
  The push stamps `updatedAt` from the phone's clock (and `positionAtMs` with
  it) and records it in `lastLocalPushAtMs`, which is what makes the relay's echo
  of that push stale by the same rule the desktop applies.
- Pairing bookkeeping is data, not an option: `deviceSyncDeviceId`,
  `deviceSyncPairId`, `deviceSyncPeerDeviceId` and `deviceSyncPeerName` stay out
  of `settings.json`;
  `deviceSyncEnabled` is the only mirrored option.
- **The relay sleeps on the free plan.** The first handshake may take up to 75 s
  while Render wakes the service, the client retries with backoff and pings every
  25 s; a slow first connection is expected, not an error to report to the user.
- A change here is verified by compiling `:androidApp:compileFossDebugKotlin` and
  by pairing against the live relay; a protocol change that was only compiled is
  not a verified change.

### Android settings — structure and credits

- **One registry, one screen.** The root screen and every page come from
  `shared/src/commonMain/…/ui/settings/` (`MetrolistSettingsRegistry.kt` builds the
  pages, `SettingsRegistrySchema.kt` holds `SettingsPageId`, the search and the
  ordering, `SharedSettingsScreen.kt` draws it), so the phone and the other
  mobile targets render the same settings. Android-only pages (storage, backup,
  updates, Android Auto, devtools, benchmark, integrations) are hosts in
  `androidApp/src/main/kotlin/com/metrolist/android/ui/screens/settings/`.
- The root is grouped by what the option is for, not by module: *Interface*
  (appearance, content), *Playback* (player, lyrics), *Privacy & security*,
  *Storage & data*, *Application & about* (updates, Android Auto, supported
  links, about, devtools). A new page joins a group; it never becomes a new
  section in the root.
- **About carries Axolotl's own links first.** `aboutCommunityLinks` in
  `shared/…/ui/screens/AboutContent.kt` lists the developer (PiBOH), the site, the
  source and the community; these are the only links in the About body.
- **Metrolist is a credit, not the app.** Its authors, its community links and
  the license live behind the clickable row **"Where Axolotl is built on"**
  (`about_built_on`), which opens a sheet built from `AboutContributors` and
  `aboutMetrolistCommunityLinks`. Donations stay pointed at Metrolist's
  developers, and the sheet is the only place the old brand appears besides the
  donation links.
- **The brand is one string.** `app_name` in
  `shared/src/commonMain/composeResources/values/strings.xml` is `Axolotl Music`;
  About, share sheets and onboarding read it, so a new surface never hard-codes a
  name. `settings_about_title` is `About Axolotl Music`.

### Android settings and About — the render check

- **Composed, not merely compiled.** `SettingsRenderCheckTest`
  (`androidApp/src/test/kotlin/com/metrolist/android/settings/`) renders the real
  `SharedSettingsScreen` and the real `AboutScreen` on Robolectric's native
  graphics and asserts on the result: the five root groups are on screen, every
  row the viewport draws whole has a non-zero box and visible ink in its icon
  gutter (the row's left 48 dp, compared against the row's own container colour,
  so a tint equal to the surface fails), every registry category opens its
  sub-menu and each of those sections composes its rows and returns to the menu
  on Back, and each of the eight host-provided categories composes its page.
  About must display the developer,
  website, repository and community entries, call back with
  `https://github.com/PiBOH` when the developer entry is clicked, keep
  Metrolist's donation links, and *Where Axolotl is built on* must open a sheet
  with the upstream authors, the fork-licence note and Metrolist's Discord, from
  which Metrolist's creator card and its donation action are reachable.
- **How to run it:** `cd android && ./gradlew
  :androidApp:testFossDebugUnitTest --tests
  "com.metrolist.android.settings.SettingsRenderCheckTest"`. It needs the Compose
  test library and the activity it launches
  (`androidx.compose.ui:ui-test-junit4` and `:ui-test-manifest` on the unit-test
  and debug classpaths) plus the merged resources
  (`testOptions.unitTests.isIncludeAndroidResources`).
- **A row the viewport clips is not sampled**, so a sliver cannot be read as a
  missing icon; the check reads only the rows the screen draws whole.
- **A category is a sub-menu, not a wall of switches.** A registry page with
  more than one section opens on those sections: one row each, title and
  description, chevron. The section's real rows sit one tap behind it, the top
  bar carries the section title there, and its back arrow returns to the menu
  before it closes the page. A page with a single section, and every
  host-provided page (`custom = true`: storage, backup, updates, Android Auto,
  supported links, integrations, device sync), is drawn as it always was. A
  search result opens the section that holds its row, so nothing is lost behind
  the extra step — that is `openGroupId` in `SettingsPageList`.
- **The layout follows the owner's earlier edition, the code is this
  repository's.** The category → sub-menu → settings shape was rebuilt from the
  owner's own earlier player (`vivizzz007/vivi-music`, the DE 1.56.0-beta1 tree
  kept outside this repository in the owner's workspace), expressed in the
  registry's own types and Axolotl's theme roles. No file of that tree is copied
  into this repository, its brand appears in neither the UI nor the changelog,
  and the HARD RULE still stands: this is the owner's own work, never a third
  party's.
- **What the check enforces** is the property that matters: every registry
  category opens its sections, every section composes rows with a real box that
  paint, and About credits Axolotl first and Metrolist behind one entry.

### Security and quality alerts — always

Every change leaves the repository's alerts closed: secret scanning
(`https://github.com/PiBOH/axolotl-music/security/secret-scanning`), code
scanning and Dependabot must show nothing open, and a hit is fixed, never
ignored.

- **A credential never enters a tracked file.** A key, token, cookie, keystore
  password or private endpoint belongs in an ignored `.env`, a GitHub secret or
  Sites → Secrets. `version.txt`, the changelogs, the tests and the docs carry
  none, and a test that needs a key takes it from the environment and skips
  without it.
- **The check before a push** is `python scripts/secret_scan.py` from the
  repository root: tracked files only, no dependency, exit 1 on a hit. It looks
  for a private key block, a cloud or chat token, a Google API key, a Discord
  webhook and a `password=`/`api_key=` assignment with a real-looking value.
- **A dependency advisory** is fixed by moving to the patched version, not by
  suppressing the alert. A false positive is dismissed on the alert itself with
  the reason, and that decision is written in this file with its date.
- **Known exception (2026-12-02):** `AIzaSyDyT5W0Jh49F30Pqqtyfdf7pDLFKLJoAnw`,
  in `BotGuardPoTokenMinter.kt` and `PageBoundPoTokenMinter.kt` of the imported
  Android tree. It is the YouTube web client key, public by design: it names the
  innertube client and authorises no user. It is allowlisted by value in
  `scripts/secret_scan.py`, so any other key in those files is still reported,
  and no keystore, account or relay credential is added next to it.

### Android settings — every row acts

**No row without a consumer.** A row is a promise: it writes a preference and
code outside the settings screens reads it. A row that only stores a value, a
page nothing navigates to and an option kept "for later" are the same defect, so
there is no "coming soon" entry anywhere — an unimplemented feature gets no row.

- The check is mechanical: `python android/scripts/settings_audit.py` (exit 1 on
  a problem) prints every preference the registry wires with the code that reads
  it, and `--markdown android/SETTINGS-AUDIT.md` writes the table that ships as
  `android/SETTINGS-AUDIT.md`. It looks for `settings.<x>`,
  `Settings.shared.<x>` and `… by Settings.shared::x` outside the row
  declarations and outside the test sources, resolves the preferences read
  through a computed property (`val isX get() = …`), and reports the four
  dishonest shapes: no consumer, desktop-only, unreachable page, duplicate row
  id.
- **State (2026-12-02):** 207 preferences; 195 read by code that runs on the
  phone; 12 desktop-only; 0 without a consumer; every `SettingsPageId`
  reachable. The desktop-only twelve never render on Android: `matugenTheme`,
  `appLayout`, `floatingSearch`, `enableSystemWindowFrame`,
  `disableWaylandScaleFix`, `minimizeToTrayOnClose`,
  `desktopTrayToggleOnClick`, `cropAlbumArt` and `swapPlayerControls` sit inside
  `if (host.platform == SettingsPlatform.DESKTOP)`; `artistIconSource` and
  `artistBannerSource` render only when the host supplies their choices, which
  the phone does not; `enableLogging` is behind `host.platform != ANDROID`.
- **One option, one row.** Five row ids occur twice and always in mutually
  exclusive branches, so the old screen shows no duplicate: `defaultOpenTab` and
  `forceBottomNavBar` (desktop tab group vs phone tab group), `playerStyle` and
  `playerArtwork` (desktop vs non-desktop player group) and
  `showSecondaryLyrics` (the if/else of romanisation-as-main). Adding a second
  row for an existing preference is a regression the audit reports.
- **A suspect is not a defect.** Check the three shapes the script resolves and
  a quick reading misses: the computed accessor (`isPlayerCastButtonVisible`,
  `isCanvasEnabled`, `expressiveMiniPlayerButtons`), the delegate
  (`var x by Settings.shared::x`, as `ScrobbleManager` and `PlayerState` do) and
  the platform guard. Only then decide between wiring the row and removing it.
- **Removing a row** means removing everything that exposes it — the `switch(`,
  its `SettingsPageId`, the `customPage(` that lists it, its strings and the
  host action or `hostChoices` entry that reaches it — not only the widget.

### CHANGELOG and TODO

Two files, one record:

- `CHANGELOG.dev.md` is the record. One dated entry per release, newest first,
  under `## [<release string>] - YYYY-MM-DD`, with the whole story of the change
  and no word limit. Sub-headings are `### ✨ Added`, `### 🔧 Changed` and
  `### 🐛 Fixed`; each bullet starts with its tag: `[DE]` for the desktop
  edition, `[APK]` for the Metrolist-based app, `[BOT]` and `[SITE]` for the
  tooling.
- `CHANGELOG.md` is **generated** from it: `python scripts/split_changelog.py`.
  Never edit it by hand; regenerate it in the same commit as the entry it comes
  from, so the two never drift.
- `TODO.md` is kept current on every change to the program: `[x]` done, `[~]` in
  progress, and new items when something is left to do.
- An `AGENTS.md`-only change never goes in the CHANGELOG.

### Attributions — one home, mandatory

**Every credit in the app lives inside `Settings > About > Licenses &
attribution`** (`LicensesDetailScreen`) and nowhere else: a third-party library,
a font, a bundled binary, a data set, an upstream project, a code contributor and
a person the mobile side credits are one of

- a row in `desktop/src/main/resources/licenses/THIRD_PARTY_NOTICES.md`, with its
  name, source and license name; or
- an entry in `contributorsde.json`, with `group` one of `developer`,
  `supporter`, `contributor` or `thirdparty`.

That screen is the default home of every citation: a new dependency, asset or
credit without its row there is an unfinished change, not a smaller one. About
keeps the maintainers card and the link to it, and no other screen invents its
own credits list.

### Settings structure

- The settings root ends with **Updates**, not System: the Updates row opens the
  real update page (installed and latest version, release notes, download,
  install) and its back arrow returns to the root.
- **System is a hidden category.** It is not in the root and not in the search
  until the app logo in `About` has been clicked seven times
  (`developerOptionsUnlocked` in `settings.json`).
- System holds exactly two rows: the **performance monitor** (animations, JVM
  heap, startup and playback timing) and the **developer options**.

### The website lives in the desktop branch

`site/` exists only on `axolotl-music-de`: that branch builds the site with
`python3 site/build.py --out _site` and `pages-deploy.yml` publishes that build
to `gh-pages` and as the Pages artifact at
<https://piboh.github.io/axolotl-music/>. Nothing here is edited for a release:
the download list and both versions come from the Releases API and `version.txt`
at build time, so a new APK reaches the site and the changelog by existing.

### Pre-commit checklist

Before any code commit: `version.txt` bumped, `CHANGELOG.md` entry written,
`TODO.md` updated, the affected module compiled, and the change pushed with the
`v` prefix when it reaches program code.

### Documentation language

Everything that lands in the repository is written in **English**: `README.md`,
`INSTALL-GUIDE.md`, `development_guide.md`, `ERRORS.md`, `CHANGELOG.md`,
`TODO.md`, `AGENTS.md`, `rules.md`, the generated package descriptions, code
comments, KDoc/KDoc-style block comments and the `_guide` text of data files such
as `contributorsde.json`. The owner writes to the agent in Italian and the agent
may answer in Italian, but no prose in the repository is in another language.
The only exceptions are a person's own name and a license text, which is copied
verbatim.

### Desktop UI rules

- **Material 3, expressive.** Colour is a scheme role (`primary`,
  `onSurfaceVariant`, `surfaceContainerHigh`, `outlineVariant`), never a literal at
  the call site: raw colours live in `ui/theme/Color.kt` alone. A corner comes
  from `MaterialTheme.shapes`; a bare `14.dp` is a defect. A text style derives
  from `MaterialTheme.typography`.
- **Tooltips on every button.** An icon or button is wrapped in
  `AppTooltip(text) { … }` with the short English name of the action; it draws
  nothing for a blank string, so a placeholder is not a tooltip.
- **A truncated text says the whole of itself on hover**, through `AppTooltip` as
  well. An ellipsis with nothing behind it is a defect.
- **Scrollbars**: the window has exactly one of its own, `ExpressiveScrollBar`,
  used by the long lists it was built for. Do not add a bar to a short list.
- **Distinct icons for distinct actions**: queue `queue_music`, playlist
  `playlist_play`, add-to-playlist `playlist_add`, right panel `vertical_split`,
  library `library_music`, menu `more_vert`, settings `settings`. Icons are vector
  drawables named `ic_<style>_<material_symbol_name>.xml` in
  `desktop/src/main/composeResources/drawable/`, taken from Material Symbols by
  name; there is no `Icons.Default.*` call in this module. An Apple Music surface
  uses the Apple glyphs.
- **Button emphasis**: the main action is a filled `Button`; a peer action with
  no primary next to it is a tonal one; the second action beside a filled one, a
  dismiss and a standalone destructive action are `TextButton`. Never an
  `OutlinedButton` unless the owner asks for one.
- **Motion** is written at the call site in the band the neighbouring screen
  uses: panels and overlays `AnimatedVisibility` at 180-350 ms, a hover/press a
  spring (`FastOutSlowInEasing` at 160 ms in `AppTooltip`), and no infinite
  animation that does not stop with playback and a minimized window.
- Dialogs are `AlertDialog`; one with a field calls `TrackDialogInput()` so the
  window shortcuts do not fire while it is focused.
- The module has no string resources: user-facing text is an English literal at
  the call site, sentence case.

### Performance

- 120 FPS or it is not finished: the renderer is forced (`-Dskiko.renderApi`,
  Direct3D on Windows, Metal on macOS, OpenGL elsewhere) and vsync stays on.
- A resize is a layout, not a repaint storm: `Main.kt` debounces `WM_SIZE` by
  180 ms. `--fps-log=<file>` records the frames actually produced, and a
  performance claim is made with that log, not by feel.
- UI models are `@Immutable`/`@Stable`; the playhead, seek bar and synced lyrics
  read their value inside the leaf that draws them (`graphicsLayer`, `Canvas`,
  `derivedStateOf`); every `LazyColumn`/`LazyRow` carries a `key` and a
  `contentType`; JSON, network calls and colour extraction run off the main
  thread; no `Modifier.blur` on anything that redraws with the playhead.

### Storage and privacy

- One JSON store: `LocalLibraryState` in `data/store/`, written under the
  `localLibrary` key of `~/.axolotlmusic/device-sync.json`. A write is a synced
  temporary file plus a rename, the previous file is kept as `.bak`, and an
  unparseable file is moved aside and the backup tried before starting empty.
  Never add a database dependency, driver, ORM or a database-backed cache.
- `settings.json` mirrors options only, keyed with the app's camelCase field
  names, and is watched so a hand edit is applied immediately. A new option is
  classified as an option (mirrored) or data (excluded): credentials, API keys,
  histories, queue/library/playlists, pairing bookkeeping and window geometry are
  data and never go in that file.
- The YouTube session is sealed at rest (`SessionVault`: DPAPI on Windows,
  AES-256-GCM under the keychain/Secret Service elsewhere). `YtLog` and the debug
  log pass every line through `SecretRedactor`. Neither a full backup nor a
  section export contains the session.

### Verification

- `./gradlew :desktop:compileKotlin` after a desktop change;
  `./gradlew :desktop:test` for the store and view-model tests.
- `./gradlew :desktop:run` or the packaged app in
  `build/compose/binaries/main/app/AxolotlMusic/` when the change reaches the
  shell or playback.
- Headless harnesses that exit non-zero on failure: `--verify-backend-playback`
  (catalogue, stream, libmpv playback, lyrics, both screens composed),
  `--verify-app-flow` (the same through the running app), `--verify-store-write`
  and `--store-state`, `--verify-update-checksum`, `--session-vault-check`,
  `--youtube-accounts-check`, `--webview-self-test`, `--cards-render-check`,
  `--benchmark-first-frame`.
- On branch `axolotl-music-apk`, `cd android && ./gradlew :androidApp:assembleDebug`
  must end with exit 0 and write `android/androidApp/build/outputs/apk/debug/`;
  check the built APK's version with `aapt2 dump badging` (or the build log) —
  `versionName` must be Metrolist's `x.y.z` plus the digit from `version.txt`.
- `scripts/verify-release.ps1` verifies a built installer end to end: version
  resource, SHA-256, image payload, packaged WebView, install, startup, uninstall
  and restore. `-SkipInstaller` checks the image and the WebView only.
- Never claim a screen looks right without looking at it, and never claim a
  speed-up without a measurement.

## 4. Golden rule: "if it works, don't touch it"

Do not refactor, rename, reformat or "clean up" code that the task does not
require. Match the conventions of the file you edit and leave untouched code
alone.

## 5. Localization

The desktop module has no Android string resources and no localization keys:
user-facing text is English at the call site. `scripts/` carries the generators
and audits used when translations were produced; they are optional tooling, not
part of the build, and a change to them must not change the app.

## 6. GitHub Issues

The tracker lives in `PiBOH/axolotl-music`; every `#N` in the changelog, the docs
and the code refers to that numbering. Issue bodies are written in English for a
template that asks for one, and the reply to a reporter never quotes their
message verbatim.

## 7. Ask before assuming

When the task is ambiguous, the change is destructive or the intent is not
recoverable from the repository, ask the owner instead of guessing. A change to
`LICENSE`, a version scheme, or a released asset is a decision for the owner, not
for an agent.
