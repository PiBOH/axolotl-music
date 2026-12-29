# AGENTS.md

Instructions for AI coding agents working in this repository.

## HARD RULE — Original Work & Authorized Third-Party Scope

**Default Rule:** No file in this repository may copy, port, translate, decompile, or reuse source code, resources, strings, assets, UI, database schemas, artwork, or naming from any external music player unless explicitly listed in the **Authorized Exceptions** below.

* **No Retired Code:** Do not restore, cherry-pick, port, or sync code from retired mobile editions, old stashes, forks, backups, or retired branches.
* **Escalation Protocol:** If a task requires external code not listed below, **STOP** and ask the owner for explicit written permission before proceeding. If permission is granted, document the authorization in this file before writing code; otherwise, implement the feature from scratch using public APIs and official documentation.

---

### Authorized Exceptions

Only the following external sources and tools are permitted within their strictly defined scopes:

1. **Base Codebase — Desktop & Android (`MetrolistGroup/Metrolist`, Metrolist-KMP)**
   * **Scope:** Rebrand and reuse of the imported Metrolist tree (`android/`, `shared/`, `desktopApp/`) as the base for both Desktop and Android editions.
   * **Binding Conditions:** 
     * Keep all GPL-3.0 notices and credits intact (`contributorsde.json`, `thirdparty` group, About screen).
     * Keep Metrolist's **Donate** and **Lead Developer** URLs unchanged in both editions.
   * **Authorization Record:** Granted to the repository owner by `nyx` (Metrolist lead developer) on `2026-12-09`. (Note: `desktopApp` replaces the legacy DE line; as of `2026-12-13`, `android/desktopApp` is excluded from the APK branch).

2. **BitChord (`kushagrasinghx/BitChord`, release `v1.10.1` Hotfix) — UI, backend and desktop UI branch**
   * **Scope:** Verbatim import of BitChord `v1.10.1` Hotfix (commit `f4170ce`, on top of the earlier `06b6585` import) for the player UI module (`android/bitchordPlayer/` and the desktop `bitchordPlayer/` module, wired via `PlayerHost`), the Apple Wrapped style, and the BitChord desktop (UI) branch surface. Also verbatim import of BitChord's shared data, network and playback core into `desktopApp/src/jvmMain/kotlin/com/music/bitchord/` (moved verbatim from the retired `bitchordBackend/` module in beta18), which is the primary desktop audio stream resolver (InnerTubeX catalog, NewPipe failsafe) with Metrolist's latest video engine kept for music videos.
   * **Restrictions:** Do **not** import BitChord's general Android app, unrelated screens, telemetry, branding or general assets beyond the authorized UI module and shared backend core.
   * **Binding Conditions:** Keep license, provenance, and credit intact in `Licences_attributions.md` (the single reference) and in `desktop/src/main/resources/licenses/THIRD_PARTY_NOTICES.md`.
   * **Authorization Record:** Requested by owner on `2026-12-09`; extended by the owner on `2026-12-18` to the full BitChord `v1.10.1` Hotfix UI and backend, including the BitChord desktop (UI) branch (GPL-3.0).

3. **Vivi Music Canvas Engine (`vivizzz007/vivi-music`)**
   * **Scope:** Study of the owner's earlier Vivi Music canvas lookup method (catalogue match by title, artist and album, resolving animated artwork/canvas media) and its re-implementation in the desktop shared module (`MotionCanvasSources` and related canvas code), authorized by the owner on `2026-12-18`. No Vivi source file, asset or artwork is copied; the owner owns that edition.
   * **Binding Conditions:** Credit stays recorded in `Licences_attributions.md`.

4. **Icons & Animations (`cosmictaserdev-creator/Convx` & `BitChord`)**
   * **Primary:** Reusing Apple-style icons, animations, and related UI code from `cosmictaserdev-creator/Convx` is permitted.
   * **Fallback:** Reusing Apple-style icons from `BitChord` is permitted **only** when `Convx` lacks the required icon or animation.

5. **Echo Music**
   * **Scope:** Reusing code from `Echo music` is permitted (ensure license/attribution compliance).

6. **Analysis Tools (`reverse-engineer-anything` / `craft-anything`)**
   * **Scope:** Authorized for general use, **strictly prohibited** from being used to reverse-engineer or study Axolotl Music without the owner's express permission.

7. **Original Code:** Building features from scratch is always permitted and preferred.

---

### Branch & Repository Boundaries

This repository maintains two editions published under the same release (`version.apk.txt`, `version.de.txt` and release workflows):

| Branch | Edition | Package / Target | Strict Branch Rules |
| :--- | :--- | :--- | :--- |
| **`axolotl-music-de`** (default / `main`) | **Axolotl Music DE** (Windows, Linux, macOS) | Desktop installers | • Must **never** contain `android/` or Android builds.<br>• Carries original code + authorized Metrolist desktop base. |
| **`axolotl-music-apk`** | **Axolotl Music** (Android) | `com.piboh.axolotl` (`-gms.apk`, `-foss.apk`) | • Branched from desktop tree + `android/`, `version.apk.txt`/`version.de.txt` updates, and docs.<br>• Must **never** edit `desktop/icons/`.<br>• Root `./gradlew` must remain functional. |
| **`de-nightly`** | **Axolotl Music DE nightly** (build artefact) | Desktop packages | • Never edited by hand: `nightly-desktop.yml` replaces it with one commit holding the desktop assets and `nightly.json`.<br>• Desktop sibling of `apk-nightly`; no source code. |

#### Branding & Asset Integrity (Android)
* Every launcher icon variant (adaptive icon layers: background, foreground, monochrome, and alternate icons) must use **Axolotl Music** artwork.
* Any leftover Metrolist glyph in `mipmap-*` or `drawable*` is treated as a **bug** and must be replaced.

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
- **Audio engine**: the BitChord backend in `desktopApp` (InnerTubeX catalog, NewPipe failsafe) plus Metrolist's latest video engine for music videos, streamed through the shared player.
- **Storage**: Metrolist's shared Room database (`shared`) plus `settings.json`; `device-sync.json` (`~/.axolotlmusic/device-sync.json`) keeps the Device Sync pairing identity.

## 2. Architecture and module structure

`settings.gradle.kts` declares `rootProject.name = "axolotl-music"` and these modules:

| Module | Type | Role |
|---|---|---|
| `desktopApp` | Kotlin/JVM + Compose Multiplatform | The desktop application (Windows / Linux / macOS). Carries the desktop UI, the BitChord backend (`com/music/bitchord/`) and the Device Sync client (`com/piboh/axolotl/sync/`). |
| `shared` | Kotlin Multiplatform | Shared library, Room database, settings, models and UI used by both editions |
| `bitchordPlayer` | Kotlin Multiplatform | BitChord v1.10.1 Hotfix player UI module |
| `listenTogetherProto` | Kotlin Multiplatform | Listen Together protobuf models |
| `opusDecoder` | Kotlin Multiplatform | Opus decoder |
| `sync-server` | Node.js (not a Gradle module) | WebSocket relay for device pairing + mailbox |
| `listen-together-server` | Node.js (not a Gradle module) | Listen Together rooms (create, approve, relay, reconnect) |

`desktopOld/` is the retired legacy DE tree (the old `desktop/` module): it is
not in `settings.gradle.kts`, is not compiled and is kept for reference only.

Both Node services are ours, deployed on Render from `render.yaml` (services
`axolotl-device-sync` and `axolotl-listen-together`), and both are licensed
`GPL-3.0-only`. `listen-together-server/README.md` documents the room protocol; the
app's default addresses are the `wss://<service>.onrender.com` host names, and
Settings can override them.

Key paths:

- `desktopApp/src/jvmMain/kotlin/com/metrolist/desktop/` — the application (state, UI, Device Sync runtime, updates).
- `desktopApp/src/jvmMain/kotlin/com/music/bitchord/` — BitChord backend sources (audio stream resolver, InnerTubeX, NewPipe failsafe).
- `desktopApp/src/jvmMain/kotlin/com/piboh/axolotl/sync/` — Device Sync wire model, WebSocket client and relay default URL.
- `shared/src/commonMain/kotlin/` — shared Metrolist base (models, Room database, settings, UI, settings registry).
- `desktopOld/` — retired legacy DE tree; not compiled.
- `installer/windows/` — the Inno Setup script.
- `.github/workflows/` — CI (per-OS desktop builds + auto-release).

`desktopApp` is a JVM module; the multiplatform code lives in `shared`,
`bitchordPlayer`, `listenTogetherProto` and `opusDecoder`. Do not introduce
Android-only dependencies into the shared modules or the desktop breaks.

## 3. Code conventions and development guidelines

### Skills — look for one before starting a task

- **Before the first file of a task is read, search the skill ecosystem for one
  that covers it**: `npx skills find <keywords of the objective>` (the
  leaderboard at <https://skills.sh/> lists the most installed ones) and, when a
  matching skill exists, load it and follow it. Re-deriving knowledge a skill
  already carries is not a virtue.
- Skills live outside the tracked tree: `npx skills add <owner/repo@skill> -g -y`
  installs them for the user, and a project-local copy belongs in the ignored
  `.agents/skills/`. A third-party skill is never committed, quoted into a
  source file or shipped in a release.
- **A skill is knowledge, never permission.** Nothing it says overrides the HARD
  RULE at the top of this file, the version scheme, the attribution rules or the
  security rules: a skill that proposes copying another player's code, assets,
  strings or screens — including "clone this app 1:1" recipes — is not used for
  that part of the task, and the work is done from public documentation instead.
- **Two skills are mandatory on every task, in both editions** (owner's rule,
  2026-12-13). Every `[APK]` change on `axolotl-music-apk` and every `[DE]`
  change on `axolotl-music-de` starts with them loaded:
  - **`ponytail`** (`emilkowalski`-class skill, installed for the user) — the
    laziest solution that works: reuse before new code, stdlib before a
    dependency, one line before fifty, deletion over addition. A change that
    grows past the minimum says so in one line and picks the smaller shape.
  - **`fast-anything`** (`https://github.com/EL4CTEO/fast-anything`, install
    with `npx skills add EL4CTEO/fast-anything --skill fast-anything --yes`) —
    profile before claiming a speed-up. `fast-anything scan -- android` ranks the
    app's own methods with simpleperf over adb; on the desktop it profiles the
    real command (`fast-anything scan -- ./gradlew :desktop:run`). A performance
    claim comes from its numbers, never from a guess.
  Neither skill overrides the HARD RULE, the version scheme or the attribution
  rules, and no skill is committed into the tree.
- Installed for this project's goals (2026-12-05): `vercel-labs/skills@find-skills`
  to discover the rest, `emilkowalski/skills@apple-design` and
  `emilkowalski/skills@improve-animations` for fluid motion (springs, velocity,
  interruptibility), `arvindrk/extract-design-system` to pull spacing, radii and
  type out of a reference, and `android/skills@jetpack-compose-performance` for
  the cost of a Compose recomposition. They apply to the surfaces this project
  draws in the Apple shape (the v17 player, the mini player, Replay); they are
  not a licence to import the reference's code.

### Reuse before you build

- **Before implementing anything, look for the code that already does it.** The
  same pass that studies the task checks the shared `Settings` fields, the state
  objects, the old `desktop/` module and the frozen VIVI edition for an existing
  setting, helper or screen to reuse; the players did exactly that with the
  settings they read. Reuse it, and say in one line what was reused: new code is
  the last option, not the first.

### Branches — one development branch

- `axolotl-music-de` (default) — program code, docs, `version.de.txt`, workflows,
  releases. It is the desktop line under its current name: every link,
  workflow and release points here. It carries only `version.de.txt`;
  `version.apk.txt` is ignored on this branch and the release workflows
  materialize it from `axolotl-music-apk` for release naming.
- **`gh-pages` is the published build, never an edited copy.** The website is
  generated from `axolotl-music-de` by `site/build.py`, and `pages-deploy.yml`
  publishes that one build twice: it force-pushes the built `_site` tree to
  `gh-pages` (the inspectable record, and what a branch-configured Pages would
  serve) and deploys the same tree as the Pages artifact. Never edit a file on
  `gh-pages` and never commit a built page on any other branch; change
  `site/build.py` and let the workflow rebuild it.
- `axolotl-music-apk` — the Android app. It is a clone of Metrolist (its
  original developer authorized it) plus this project's device-sync feature, and
  it carries no desktop code; `axolotl-music-de` never holds an Android build.
  `android/` is an **independent Gradle build** with Metrolist's own wrapper and
  settings file, so the two never share one. Build the APK with
  `cd android && ./gradlew :androidApp:assembleDebug --no-configuration-cache`
  (the JDK gate reads `java.runtime.version` and requires Java 25, update 5,
  build 1 or newer, so this machine's `25.0.5+8` passes while a plain `25.0.5`
  still fails; plus SDK platform android-37.1, NDK 30.0.16248370 and CMake
  4.1.2; the flag is required because KSP cannot cache its Room argument under
  a checkout path with spaces).
  `android/AXOLOTL.md` records the import, the two upstream files adapted to
  such a path and the measured result. The application is `com.piboh.axolotl`,
  labelled `Axolotl Music`, and ships as two signed flavors — `gms` (keeps the
  Play Services car descriptor) and `foss` (removes it) — built with
  `:androidApp:assembleGmsRelease :androidApp:assembleFossRelease`; the signing
  key comes from `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and
  `KEY_PASSWORD`, and the keystore itself is never committed.
  Imported from `https://github.com/mostafaalagamy/Metrolist`, branch `main`,
  commit `647341ac5144952750b0e6e4810423da732112ba` (29 Nov 2026).
- `de-nightly` — the nightly build-artefact branch, the desktop sibling of
  `apk-nightly`: one commit per `nightly-desktop.yml` run carrying the desktop
  installers/packages and `nightly.json` (version, DE version, channel, commit,
  build time, size and SHA-256 of every asset). Never edit files there; the
  workflow replaces the branch whole on every run.
- **No scratch branches, ever**: do the work on `axolotl-music-de` and verify it through the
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
- A change to program code, workflows, `installer/`, `version.de.txt` or
  `version.apk.txt`, icons or the shared JVM modules is released with a commit
  message starting with `v` plus the full version built from
  `version.apk.txt` line 1 and `version.de.txt` lines 1 and 3:
  `v<apk>_DE-<de>[-<channel>]: <short description>` (for example
  `v14.1.0.5_DE-2.0.0-beta15: ...`). Documentation-only changes (README,
  AGENTS.md, CHANGELOG.md, TODO.md, `site/`) do not take the `v` prefix, and
  neither does a commit on `gh-pages`, which the workflow writes from the build.
- **Website changes are silent**: a commit that only touches `site/`,
  `.github/workflows/pages-deploy.yml` or the copy the generator reads is not
  mentioned anywhere else — no changelog entry, no TODO item, no release note.
  The site redeploys by itself.

### Versioning

The old single version file is gone. Each branch carries only its own edition's
file; the other edition's file is never committed there:

- `version.de.txt` — desktop edition, authoritative on `axolotl-music-de`: line 1
  `2.0.0`, line 2 the DE version code, line 3 the channel (`beta<N>`). The
  human-readable desktop version is `2.0.0-beta<N>`; every released desktop
  change bumps the code on line 2 and `N` on line 3 by one. A docs-only change
  bumps nothing.
- `version.apk.txt` — Android edition, authoritative on `axolotl-music-apk`: line
  1 the full `x.y.z.w` (Metrolist's first three digits plus our fourth), line 2
  its version code, line 3 its channel (`dev`). The first three digits are
  Metrolist's and are never rewritten; only the fourth moves per update we ship,
  together with line 2. `android/androidApp/build.gradle.kts` reads this file
  directly.

Comments start with `#` and are ignored. The human-readable release string is
`<version.apk.txt line 1>_DE-<version.de.txt line 1>` with `-<channel>` appended
when the desktop channel is not `stable` — for example
`14.1.0.5_DE-2.0.0-beta15` — and it is the `v` commit prefix. On
`axolotl-music-de` `version.apk.txt` is in `.gitignore`: every desktop workflow
(`auto-release.yml`, `build-desktop-*.yml`, `nightly-desktop.yml`) fetches it
from `axolotl-music-apk` with `git show FETCH_HEAD:version.apk.txt` before Gradle,
packaging, release naming or the site build reads it, so the APK line 1 always
comes from the branch that owns it. `axolotl-music-apk` mirrors `version.de.txt`
from `axolotl-music-de` as before. Every Gradle reader, packaging script,
workflow and site generator reads these two files; nothing reads the removed
file.

### Releases

- **One release per tag carries every edition.** It holds the desktop
  installers (`.exe`, `.msi`, `.deb`, `.rpm`, `.AppImage`, `.dmg`, `.pkg`, the
  AUR archive), the install guide, and — from the Android branch —
  `AxolotlMusic-<x.y.z.w>-gms.apk` and `-foss.apk`. There is no separate APK
  release: one release is one download page.
- **A release without both APKs is a red release.** `Auto Release` calls
  `build-apk.yml` as a release job: it checks out `axolotl-music-apk`, builds and
  signs the `gms` and `foss` variants and fails unless both carry
  `com.piboh.axolotl` with the `versionName` and `versionCode` of `version.apk.txt`
  lines 1-2. The publish job needs that job, and it re-checks both asset names
  before it writes `SHA256SUMS`. Never attach an APK to a release by hand: an
  asset someone uploaded is not a release the pipeline produced.
- `SHA256SUMS` covers every asset, the APKs included. It is generated with the
  release, never edited by hand afterwards.
- **The Windows setup has one way in that is not a question and one that is.**
  `[Icons]` writes `{group}\Axolotl Music` unconditionally, for all users, and the
  desktop entry only through the `desktopicon` task, which stays `Flags: unchecked`,
  so a silent install never puts a shortcut on the desktop the user did not ask
  for. The setup compiles with `Compression=lzma2/max` and `SolidCompression=yes`.
  Changing either pair is a release blocker.
- **`PiBOH/axolotlmusic_bot` posts from its own poll, not from here.** It runs
  `upload-release.yml` on its own hourly cron and posts whatever release it
  finds, so a new asset needs no bot change. This repository keeps no dispatch
  workflow for it, needs no `BOT_DISPATCH_TOKEN` and never starts the bot from a
  release: a red run asking for a cross-repository token is a rule violation,
  not a missing secret.

### Android edition — build, version, icon

- **One package, one label.** `applicationId` is `com.piboh.axolotl` and the
  label is `Axolotl Music` for both flavors (`gms` and `foss`); the debug build
  is the only one with a suffix and a `Debug` label. The desktop edition's group
  is `com.piboh.axolotl.desktop`, so the two never collide on a machine.
- **The APK reads `version.apk.txt` lines 1-3.** Line 1 is the full `x.y.z.w` and
  becomes `versionName`, line 2 is `versionCode`, line 3 the channel. The first
  three digits are Metrolist's and are never rewritten; the fourth digit and the
  version code move together, by one, on every APK we ship — starting from
  Metrolist's own code plus one.
- **Both flavors are built at the same time.** `build-apk.yml` is a matrix over
  `gms` and `foss` with `fail-fast: false`; each job signs with the committed
  secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`,
  the same keystore the desktop release uses) and refuses to upload unless
  `aapt2 dump badging` reports `com.piboh.axolotl` with the name and code of
  `version.apk.txt` and `apksigner verify` accepts the signature. No keystore is
  generated, committed or pasted anywhere else.
- **Settings are grouped.** The APK's settings root keeps the same labelled-group
  architecture as the desktop root (Interface, Playback, Privacy & security,
  Storage & data, App & about) instead of one flat list; the grouping and the
  order are this project's contribution, written in `android/shared`, while the
  screens Metrolist already carries stay its code under its licence and its
  notices. The update check points at `PiBOH/axolotl-music`; *Donate* and
  *Lead Developer* keep their Metrolist links and Metrolist's credit.
- The launcher icon, its background, its foreground and its monochrome layer
  draw the Axolotl Music logo; see the HARD RULE above.
- **The app ships one launcher icon.** `logo.png` at the repository root is the
  single master, supplied by the owner and never edited. There is no alternate
  icon and no picker (the owner's decision of 2026-12-13): the `AppIcon` enum
  holds one entry, `AndroidManifest.xml` holds one `activity-alias`
  (`MainActivityOriginal`) and the theme section lists no *App icon* row. A
  device that still has a retired alias enabled is moved back to the one icon
  when the app starts. Metrolist artwork in `res/mipmap-*` or `res/drawable*` is
  a defect, not a detail: those directories carry our mark and nothing else.
- **There is no transparency pass: `logo.png` already has none.** The owner's
  file is the mark on a transparent background, and it is the one master. The
  script never removes, adds or re-cuts a background; it crops to the pixels the
  file draws and scales them by one factor. The monochrome layer is that file's
  own alpha channel in a single colour, which is what a themed icon is.
- **The mark sits in the adaptive icon's safe zone.** A launcher shows the middle
  72 dp of the 108 dp canvas and masks it, and the platform's safe zone is a
  66 dp circle. The artwork is scaled to 48 % of the canvas and centred, so its
  furthest pixel stays inside that circle for both logos and never reaches past a
  mask. The tile behind it is this project's dark `#0B0B10`, because the master
  carries no background of its own.
- **The icon and the About logo are generated, not hand-drawn**:
  `android/scripts/generate_app_icons.py` reads that one master and writes the
  layers — the raster mark per density
  (`drawable-{mdpi..xxxhdpi}/ic_launcher_mark.png`, the whole artwork at 108 dp),
  the silhouette as `ic_launcher_mark_mono.png`, the solid background, and both
  the `mipmap-anydpi-v26` adaptive icon and the `mipmap-anydpi` layer-list for
  older launchers. The same run writes the About screen's
  `shared/src/commonMain/composeResources/drawable/logo.png` — the transparent
  mark, so the About card can tint it with the palette — which makes the mark in
  the app and the icon on the launcher one picture. It also writes the Android
  TV banner (`mipmap-xhdpi/tv_banner.png`), the nine iOS alternate icons
  (`*.appiconset/AppIcon.png`, opaque because iOS forbids transparency) and the
  Flatpak set (`android/flatpak/com.piboh.axolotl.desktop.{png,svg}`). The
  builtin playlist covers are **Metrolist's own artwork**, copied from upstream
  and never redrawn here.
- The script only reads `logo.png` and only writes inside
  `android/androidApp/src/main/res/`, `android/shared/src/commonMain/composeResources/drawable/`
  and the other generated paths it names; `desktop/icons/` is never edited from
  this branch, and the master itself is never modified.

- **Every icon the app asks for is checked.** `android/scripts/icon_audit.py` on
  branch `axolotl-music-apk` reads every `R.drawable|mipmap|raw` and `@drawable/…`
  reference in the Android code, the manifest and the resource XML, every
  `Res.drawable` reference in `android/shared`, the `AppIcon` variant with its
  preview and its `activity-alias` entry, the `BuiltinPlaylist`
  cover identifiers and the desktop mark the APK is generated from. It
  resolves each name in the module that owns it and exits 1 on a name with
  no asset, an asset that draws nothing (0 bytes, a broken PNG, a `<vector>`
  with no path, a `<bitmap>` with no `android:src`, an adaptive icon with no
  layer), a `@drawable/` layer pointing nowhere and a playlist identifier no
  cover handles; a green run prints 264 references, 77 asset files, 5
  variants and 8 playlist identifiers. Run it from the repository root with
  `python android/scripts/icon_audit.py`; it needs no Gradle.
  The render-level counterpart is `IconRenderCheckTest` in androidApp:
  `cd android && ./gradlew :androidApp:testFossDebugUnitTest --tests "com.metrolist.android.icons.IconRenderCheckTest"`
  composes the same glyphs, the Android Auto row, the launcher-icon picker
  previews and the eight playlist covers, reads the pixels back and fails when a
  cell holds no mark. It is what proves that an icon that resolves also paints:
  `painterResource` loads a vector XML or a raster, never a `<bitmap>` wrapper,
  and a wrapper is exactly what made the ink mark throw before.
- **The settings and About screens are checked as they are drawn.**
  `SettingsRenderCheckTest` in androidApp composes the real settings root,
  its thirteen categories and `AboutScreen` on Robolectric, asserts every
  row the viewport draws whole carries ink in its icon gutter, and opens
  *Where Axolotl is built on* to find the upstream authors, the licence note
  and Metrolist's donation action: `cd android && ./gradlew
  :androidApp:testFossDebugUnitTest --tests
  "com.metrolist.android.settings.SettingsRenderCheckTest"`.
- **The reference's page map, read on the device (2026-12-04).** Every root
  category was opened on the phone and recorded, so a later change compares
  against the shape that exists rather than a guess: *Account* (profile, Sync
  Library Now, Integrations → General/Discord/Last.fm/Spotify), *Appearance*
  inline with Theme, App Font and Mini-player rows and Player background style,
  Thumbnail corner radius, Player button colours, Mini player swipe
  sensitivity, Default open tab, Grid cell size, Display density as dialogs or
  pages of their own, *Player and audio* (Audio quality, JioSaavn Settings,
  SponsorBlock, Motion Artwork — and no equalizer row), *Content* inline
  (General, Data Saver, Artist page), *AI Lyrics Translation* inline,
  *Privacy* inline (Listen history, Search history, Misc), *Listening summary*
  and *Storage* and *Backup and restore* as their own screens, *About*. The
  reference's root has no Device Sync entry: that page is this app's.
- **A settings category opens on its settings.** `SettingsPageList` in
  `android/shared` draws every section of a page inline, one under the other,
  each under its small heading, and Back closes the page in one step. That is
  the shape the reference shows (Appearance: Theme, then Mini-player, on the
  same scroll); the render check reaches every row of every section by
  scrolling the page. The desktop settings keep their own v1.55 sub-menu
  screens in `presentation/screens/settings/`.
- **No credential reaches a push.** `python scripts/secret_scan.py` reads the
  tracked files and exits 1 on a key, token or webhook; the one allowlisted
  value is the public YouTube web client key of the imported Android tree,
  and this file records why. GitHub secret and code scanning must stay empty.
- **Device sync is tested where it is applied.** The APK's receive half
  lives behind a `DeviceSyncSink` port (`DeviceSyncApplier` in
  `android/shared`), so a feed-in test asserts the effects rather than the
  decisions: the peer's queue, its index, its `userSeek` exactly, an older
  `updatedAt` ignored and no playback while `isResolving`. The phone also
  publishes its own session a second after a track or play-state change,
  with the real queue and index, only while paired. The wire format and the
  three rules are the desktop's; this pass changed no desktop behaviour.
- **The in-app glyphs are the desktop's symbols.** `MetrolistIcons` and its
  Outlined, Filled, Rounded and Brand sets in
  `android/shared/src/commonMain/kotlin/com/metrolist/shared/ui/icons/` are
  960-unit Material Symbols built into 24 dp `ImageVector`s, the same set the
  desktop ships as `ic_rounded_*` in
  `desktop/src/main/composeResources/drawable/`; a new glyph is added there
  and here, never drawn twice.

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
  (`DESKTOP MIRROR`). A green run prints what it covered: 230 references, 69
  asset files, 1 launcher variant, 8 playlist identifiers, 0 problems.
- **A new icon is added by name and then checked.** Put the file in the right
  `res` folder (any density, any flavor) or add the symbol to the generated icon
  objects, reference it, and run the audit. The compiler already catches a name
  that does not exist; the audit catches the ones that compile and draw nothing,
  which is the case that goes unnoticed.
- **A second launcher icon is a decision for the owner, not a task.** Adding
  one means a variant in the generator's `VARIANTS`, an entry in the `AppIcon`
  enum, an `activity-alias` and its label, and it reverses the single-icon rule
  above.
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

### Device Sync — the shared protocol

- **One protocol, two apps.** The desktop client lives in
  `desktopApp/src/jvmMain/kotlin/com/piboh/axolotl/sync/` with the engine in
  `desktopApp/src/jvmMain/kotlin/com/metrolist/desktop/sync/`
  (`DesktopSyncManager`, `LanSyncRelay`, `SyncIdentityStore`,
  `DeviceSyncRuntime`) and its page in
  `desktopApp/.../ui/screens/settings/DeviceSyncScreen.kt`; `sync-server/` and
  the phone's client (`android/shared/…/devicesync/` on branch
  `axolotl-music-apk`) use the same message types and field names: `pair_request`,
  `pair_join`, `sync_push`, `sync_pull`, `unpair` and `ping` out; `pair_code`,
  `pair_joined`, `pair_error`, `sync`, `no_snapshot`, `pong` and `presence` in.
  Both ends ignore unknown fields, so a field added on one side does not break
  the other; renaming one is a protocol break.
- **`DeviceSyncSnapshot.playback` is the unit that moves a player**: the track,
  the position with `positionAtMs` and `userSeek`, `isResolving`, `isPlaying`,
  and the queue with its index and title. Pairing bookkeeping (device id, pair
  id, peer name) is data, not an option.
- **A received snapshot drives the real player, never a view.** The rules are
  one policy per side; the phone's is `DeviceSyncApplyPolicy`, with
  `DeviceSyncApplyPolicyTest` as its record. Last-write-wins on `updatedAt` (not
  older than the last applied snapshot and not older than this device's own
  last push); the position advanced by the time since `positionAtMs` only while
  the peer plays and is not resolving; an exact seek for `userSeek` or a drift
  over 1.2 s, applied only on the track the snapshot names, so a peer that sends
  a track without its queue cannot move whatever is playing; and no play/pause
  while either side is still loading. Queue, index and position move; a
  device's own volume, repeat and shuffle stay its own.
- **Presence is per device.** `pair_joined` carries both a `pairId` (the pairing)
  and a `peerDeviceId` (the other device); a `presence` message is about one
  device id, matched against the stored peer id, never against the pair id.
- **The relay sleeps on the free plan**: a first handshake may take up to 75 s
  while Render wakes it, the client retries with backoff and pings every 25 s.

### Device Sync — the Android relay client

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

### Website — generated from the repository, mandatory

The site at <https://piboh.github.io/axolotl-music/> is **built, never
hand-written**, and these rules are part of the project, not advice:

- `site/build.py` is the only authoring surface: `site/assets/` holds the
  stylesheet and the script, everything else is generated into `_site/`, which
  is ignored by git. Never edit a file under `_site/` — it is deleted and
  rewritten on every build — and never commit a built page.
- **Every fact on the site comes from the repository or from the release.**
  Versions and channels from `version.apk.txt` (APK lines 1-3) and
  `version.de.txt` (desktop lines 1-3), release notes from `CHANGELOG.dev.md` and `CHANGELOG.md`, features
  from the `README.md` feature table, install steps from `INSTALL-GUIDE.md`,
  credits from `contributorsde.json` and
  `desktop/src/main/resources/licenses/THIRD_PARTY_NOTICES.md`, and
  the download list from the latest published release through the Releases API.
  A version number typed into an HTML file, a hardcoded asset list or a size
  copied by hand is a defect: fix the generator, not the page.
- **The build is part of the pipeline and stays green.** `pages-deploy.yml`
  builds the site from `axolotl-music-de` on every change to a file the site
  reads, after every successful release, and on demand; it then checks the
  output (desktop version and channel, APK version, all pages, every changelog
  entry) before publishing. A red run is fixed, never skipped: no `continue-on-error`,
  no `if: always()` on the deploy, no removing a check to make it pass.
- Layout follows the sections the site already has: home (hero, stats, the
  showcase tabs, four feature cards, the downloads for Windows, macOS, Linux and
  Android, and *What changed*), features, download (every asset with its size
  and SHA-256), changelog with one page per month, install, licenses, **terms**
  and the 404 page. Adding a page means adding it to `NAV`, to the pages dict and
  to the build check in the same change, so the deployed site is verified, not
  assumed.
- **The showcase is interactive without a framework.** One tab per README block,
  `role="tab"`/`role="tabpanel"`, switched by the stylesheet and a dozen lines in
  `app.js`, with the arrow keys moving between tabs. It renders the repository's
  own feature list; nothing about it is a screenshot or a placeholder.
- **Both themes, from the same variables.** Dark is the stylesheet's default, a
  `prefers-color-scheme: light` block serves a light system with no script at all,
  and the *Theme* button in the top bar overrides and remembers the choice in
  `localStorage`. A colour written outside the variable block is a defect: it
  works in one theme and breaks in the other.
- **The footer carries the project's identity, not only the repository.**
  Developer PiBOH, GitHub, Releases, Community (discussions), the website itself,
  *Support Metrolist* (the donation link, which stays Metrolist's), Licenses and
  Terms. The site never uses another player's name as its own.
- **`terms.html` is a real page**, generated like the rest: the licence of the
  software, where the downloads come from and how to verify them, the
  third-party services the app can connect to, what the site stores (only the
  chosen theme), and where to report a problem. It is linked from the footer of
  every page and from the top bar.
- The site is **read-only towards the release**: it links to assets, it never
  uploads, re-tags or edits one, and it never attaches an asset to a release.
- The logo and the favicon are copied at build time from
  `desktop/icons/logo_axolotl.png` and `logo_axolotl.ico`. The site work never
  edits, renames or regenerates anything in `desktop/icons/`.
- Pages serves from **GitHub Actions** (`build_type=workflow`); the artifact is
  what the live site is, and `gh-pages` carries the identical tree. If the deploy
  fails with "Get Pages site failed", the Pages source or the `pages: write` /
  `id-token: write` permissions are wrong — fix the setting, do not hand-upload a
  copy.
- **The build checks its own output.** `python3 site/build.py --out _site` exits
  1 when a page is missing, a page lost its stylesheet link, a link is `href="#"`,
  the home page does not reach `terms.html`, or a version from `version.apk.txt` or
  `version.de.txt` is absent. The check runs inside the build, so the workflow gets it for free and
  the run fails instead of publishing a page that cannot be used.

### The website lives in the desktop branch

`site/` exists only on `axolotl-music-de`: that branch builds the site with
`python3 site/build.py --out _site` and `pages-deploy.yml` publishes that build
to `gh-pages` and as the Pages artifact at
<https://piboh.github.io/axolotl-music/>. Nothing here is edited for a release:
the download list and both versions come from the Releases API and
`version.apk.txt`/`version.de.txt` at build time, so a new APK reaches the site and the changelog by existing.

### Relay and Render

- Both Node services are Blueprints described by `render.yaml`
  (`axolotl-device-sync`, `axolotl-listen-together`), on the **free plan**. A
  service is changed by committing that file, not by hand in the dashboard, and
  no service is ever moved to a paid plan or recreated under another name.
- The app's default addresses are the `wss://<service>.onrender.com` hostnames.
  A relay that has to be repaired is repaired on Render from `render.yaml` and
  then verified with a real connection from the app; a dashboard deploy that
  was not followed by that check is not a fix.
- **A Docker service's build context is part of the service.** Each server
  directory carries its own `Dockerfile`, which copies `server.js` from the
  build root, so `dockerfilePath` and `dockerContext` always name the same
  directory. A context left at the repository root compiles nothing and fails
  in about fifteen seconds with `failed to calculate checksum of ref ...
  "/server.js": not found`; that exact failure kept the relay down, and it is a
  settings bug, not a Render outage and not a missing secret.
- A blueprint instance is not the service. The instance records the repository
  and branch it syncs from, and a rename leaves it pointing at a name Render can
  no longer read ("Error Fetching Branch") while the services it created keep
  working; the service's own Settings are the truth when the two disagree.
- **The live instance is `axolotl-servers` (`exs-dc7e9rt9fdbs73a9rcs0`)**: repo
  `PiBOH/axolotl-music`, branch `axolotl-music-de`, blueprint path `render.yaml`,
  auto sync on. Its services show `Blueprint managed`. The previous instance
  (`exs-dac9mp15efls73dju1s0`) was disconnected, never deleted, after the rename:
  an instance's repository cannot be changed, and disconnecting keeps its
  resources and their hostnames alive.
- A new instance created from this repo **adopts** services whose names match the
  manifest (`Associate existing services`), so repointing the relay never needs
  the running service to be deleted: `axolotl-device-sync` kept its hostname and
  answered `/health` with 200 throughout the repair. Deleting a service is still
  forbidden — it frees the name and breaks every paired client.
- A relay counts as repaired only when all three checks pass: the Blueprint sync
  ends with its success card (the failure state is the red `event-card-icon`), the
  service reads `Live` on the newest commit it deployed (`TRIGGER Blueprint`), and
  `GET /health` answers `200 ok`. A WebSocket probe must send a `deviceId`:
  `{"type":"ping","deviceId":"<id>"}` gets `{"type":"pong"}` back, while the
  same ping without it is dropped silently and looks like a dead relay.

### README

The root `README.md` follows the layout of `PiBOH/Arena-AI`: a centred logo and
name, badges (release, downloads, license, last commit, platform and stack), an
About paragraph, a two-column feature table, Install, Build from source,
Versioning and automatic releases, Project structure, Privacy, License and a
support footer. Facts in it come from `version.apk.txt`, `version.de.txt` and the workflows, never
from memory.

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

**Single reference:** [`Licences_attributions.md`](Licences_attributions.md) on
`axolotl-music-de`
(`https://github.com/PiBOH/axolotl-music/blob/axolotl-music-de/Licences_attributions.md`)
is the **single reference** for every third-party and other licence or
attribution in the repository. The same file is replicated verbatim on
`axolotl-music-apk`. Update the desktop copy first and mirror it on the APK
branch in the same change. No other file keeps a competing licence list: the
in-app About data (`THIRD_PARTY_NOTICES.md`, `contributorsde.json`), README
notes, source headers and `rules.md` may point to it or carry the in-app slice,
but any licence or credit they mention must already be in
`Licences_attributions.md`, and new entries are added there first.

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

**A citation is filed there by default.** When a change needs to credit a
library, a font, a binary, a data set, an upstream project or a person, the
agent adds it to `THIRD_PARTY_NOTICES.md` or `contributorsde.json` in the same
change, without being asked and without opening a new credits screen, a README
section or an About paragraph for it. A citation that exists only in a commit
message, a release note or the chat is a citation that does not exist.

### Settings structure

- **The settings root follows the Android settings information architecture**,
  written here from scratch: labelled blocks (Your library, Personalization,
  Connected services, Data & updates, About, then the hidden System block), one
  row per category with a round icon, a title, a one-line summary and a chevron,
  and a detail page per category grouped the same way.
- **This grouping is the one documented exception to the HARD RULE of this
  file**, and it is narrow: what is borrowed is the *information architecture* —
  which settings sit together, in what order, at what depth. Nothing else is.
  No layout file, drawing, icon, string, colour or line of code from another
  player enters this repository, and no other player's settings screen is
  opened, cloned, ported or used as a source while working on it. The reference
  is Android's own settings conventions and Material 3 list rows. If a task
  looks like it needs more than the grouping, it needs an original design and
  the owner is asked first.
- The root ends with **Updates**, not System: the Updates row opens the real
  update page (installed and latest version, release notes, download, install)
  and its back arrow returns to the root.
- **System is a hidden category.** It is not in the root and not in the search
  until the app logo in `About` has been clicked seven times
  (`developerOptionsUnlocked` in `settings.json`). Once unlocked it is the last
  block of the root.
- System holds exactly two rows: the **performance monitor** (animations, JVM
  heap, startup and playback timing) and the **developer options**.
- A dead control is not a smaller change than a wrong one: an option that is
  not wired to `UserSettings`, to a real action or to a real page is removed,
  not left greyed out or hidden behind a placeholder label.

### Android settings — structure and credits

- **One registry, one screen.** The root screen and every page come from
  `shared/src/commonMain/…/ui/settings/` on `axolotl-music-apk` (`MetrolistSettingsRegistry.kt`
  builds the pages, `SettingsRegistrySchema.kt` holds `SettingsPageId`, the search
  and the ordering, `SharedSettingsScreen.kt` draws it), so the phone and the
  other mobile targets render the same settings. Android-only pages (storage,
  backup, updates, Android Auto, devtools, benchmark, integrations) are hosts in
  `androidApp/src/main/kotlin/com/metrolist/android/ui/screens/settings/`.
- **The root is Metrolist 14.1.0's root.** On 2026-12-13 the owner had this
  screen reset and rebuilt from upstream's own registry, so
  `rememberMetrolistSettingsRegistry` is upstream's file with three changes of
  this project in it: `DEVICE_SYNC` joins *Playback*, the update page is its own
  last section (*Updates*, because an update does not belong under the app's
  about), and that page is registered only when the host supplies the relay.
  The five headed groups are Interface, Playback, Privacy & security, Storage &
  data and Application & about; the root filters out a page the host does not
  offer, so a card is never empty. A new page joins an existing group; a new
  root section is a decision for the owner.
- **The root offers no launcher-icon picker.** The app ships one mark, the
  master `logo.png`, so the theme section lists no *App icon* row: the generator
  writes the one adaptive icon and its monochrome layer, and the launcher always
  uses the master itself, never a recoloured copy.
- **The player has an alternate Apple Music layout.** `PlayerType.APPLE` opens
  `ApplePlayerScreen` (`shared/ui/player/ApplePlayerScreen.kt`), drawn from
  scratch in the reference's shape: full-bleed artwork, title and artist with an
  overflow circle, one lyric line, a thin scrubber with both times, a wide
  transport row, a volume bar and a utility row. It enters with the artwork
  growing into place, follows a downward drag and closes past 80 dp or a fast
  flick (measured on the reference: 44 dp springs back, 91 dp closes), and its
  queue opens *inside* the player — the artwork collapsing to a compact row,
  a *Coda* heading with the item count, the list, then the unchanged controls.
  Title and artist are one line each everywhere (player, queue row, mini bar),
  so a long name ellipsises instead of wrapping. It drives the same
  `PlayerViewModel` and `PlayerSession` as the Metrolist player, so there is no
  second playback. `MiniPlayerType.APPLE` is its mini player, and it is the
  *shared* `AppleMiniPlayer` row in `shared/ui/components/MiniPlayer.kt` that the
  Android host delegates to (the host has its own modern/expressive rows), so
  the phone and the desktop draw one bar: dark surface, artwork, two lines of
  white and grey text, bare play and skip glyphs.
- **The Apple player is the v17 layout, rebuilt to its measured geometry.**
  `ApplePlayerScreen` is drawn from scratch in that shape: the sleeve is crisp
  in the upper 42% of the screen and, below it, the same sleeve sits under a
  frosted glass whose blur grows in bands (18 → 40 → 80 dp, masked from 40 to
  47% and from 44 to 52% of the height) from just above the title to its maximum
  just above the inline lyric line — the artwork dissolves into its own colour
  instead of sitting under a black veil. A centred *Playing from <queue>* line
  reads `uiState.queueTitle`; the title is one line with a star
  (`uiState.isLiked`) and one 34 dp overflow circle; then the artist row, the
  inline lyric line, the 6 dp seek bar, both times at 12 sp, a transport row of
  53/74/53 dp areas with the arrows inset 47 dp (centres 73.5/180/286.5 dp), the
  volume bar, a 48 dp utility row with 24 dp glyphs (lyrics, devices, queue) and
  the output line under it. It fetches its own words (`viewModel.loadLyrics` in a
  `LaunchedEffect(song?.id)`), so the inline line is not empty until the lyrics
  page has been opened. A downward drag closes it past 80 dp or 1200 px/s, and
  the sheet enters with the artwork growing from 0.86.
- **The transport is the filled, lightly rounded double triangle.** The two side
  buttons draw `V17DoubleArrow`: two filled triangles whose corners are rounded
  and whose tips meet, at the reference's own 47 × 26 dp, mirrored with
  `scaleX = -1f` for *previous*. Play and pause are `Rounded.PlayArrow` and
  `Rounded.Pause`, the filled Material Symbols with rounded corners, 88 dp in
  the 74 dp box (30.5 × 38 dp of ink against the reference's 31.5 × 38). The
  Material Symbols `fast_forward` glyph was measured first and rejected: it
  reads 40 × 25 dp with a gap between its halves that the reference does not
  draw. It is not the bar-and-triangle skip glyph the Metrolist player uses, and
  the mini player still draws that one.
- **The volume bar is the phone's own media stream.** `PlayerSession` and
  `PlaybackController` carry `deviceVolume` / `setDeviceVolume` (absent by
  default), and on Android `PlayerConnection` implements them over `AudioManager`'s
  `STREAM_MUSIC`: it reads the stream's level, writes the level rounded to the
  stream's own steps, and keeps the flow current from a `ContentObserver` on
  `Settings.System`, so the hardware volume keys move the bar and the bar moves
  the keys' value — one slider, as in the reference. `MODIFY_AUDIO_SETTINGS` is
  declared for it. The player-gain path stays for the platforms without a system
  stream (`setVolume` → `PlayerConnection.setVolume`, `PlayerState.setVolumeLevel`,
  iOS `MusicPlayer.setVolume`), and the v17 bar uses the device stream whenever
  it exists. **During development and test the phone stays at volume 0 and the bar
  is never dragged to the right.**
- **The two bars take the accent of the artwork.** The seek bar is 6 dp with
  30 dp side margins, the volume bar 6 dp between two 16 dp speaker glyphs, and
  both draw `accent` over `accent.copy(alpha = 0.38f)` — the reference tints
  them from the cover, never from the theme's primary. The scrubber previews
  while dragging and seeks once on release.
- **Its three modes are one player.** `AnimatedContent` swaps them in 220 ms:
  the player, the lyrics (`ActiveLyricsLine` and `LyricsViewWithPosition`) and
  the queue (`QueueScreen`), all reading the same `PlayerViewModel`, so nothing
  derives a second playback state. The lyrics header carries a collapse button
  and a `NavigationBackHandler`, so Back returns to the player before the sheet
  closes; the queue keeps `QueueScreen`'s own close handler.
- **It degrades with the sound and never lies.** The artwork desaturates, the
  utility row dims and the transport shows *play* while the track is paused; a
  spinner replaces the transport while `uiState.isResolving`; the utility
  actions stay enabled in pause, because opening the lyrics is not playback.
  The overflow opens the platform `PlayerMenu` and the devices entry opens a
  sheet over the real `castDevices`/`castState` with `castTo`,
  `disconnectCast` and `startCastDiscovery`. Verified on a phone on 2026-12-06
  (player, both times, star, lyrics and its collapse, queue, player menu, drag
  to close), with the build installed from `:androidApp:assembleFossDebug`.
- **Wrapped has two styles, and the Apple one is a story.** `WrappedStyle.METROLIST`
  is the chaptered year-in-review with the palette in `WrappedVisuals.kt`;
  `WrappedStyle.APPLE` (labelled *Apple Replay* in Appearance → Theme) opens
  `AppleReplayStory` (`shared/ui/wrapped/AppleReplayStory.kt`), a nine-second
  per-card story over the same yearly snapshot: segmented progress, the opening
  year card, busiest day, golden hour, artist and song reveals, exploration
  counters and the closing summary, with the left third going back and the rest
  moving on. Both read `HistoryStatisticsSnapshot`, so the numbers always agree.
- **A row that opens a page in the reference opens a page here.** Appearance
  keeps only rows that lead somewhere: *Theme & Colors* (`SettingsPageId.THEME_COLORS`,
  with the theme mode, palette, theme color, Material You, UI enhancements and
  Wrapped style), *Fonts*, *Player style*, *Artwork* and *Mini-player*, each a
  page with its own title and one Back. A row the reference opens as a dialog
  uses this app's dialog too — the mini-player swipe sensitivity is a slider
  dialog (`slider(`), not an inline slider — and a choice row keeps its
  choice dialog. *Player and audio* follows the same rule: *SponsorBlock* is
  a page (`SPONSOR_BLOCK`) that holds its switch, while *Audio quality*
  stays the choice dialog the reference opens. The reference rows with no
  counterpart preference here — JioSaavn Settings, the Motion artwork source
  and the video SponsorBlock categories — are not invented. The render check
  opens *Theme & Colors* from Appearance and *SponsorBlock* from Player, and
  fails if their controls are drawn inline in the parent again.
- **The row order is upstream's.** `SettingsOrdering.kt` is upstream 14.1.0's
  file, so every page lays its rows out the way Metrolist does. The
  `SettingsLayout` table this project kept from 14.0.1 is deleted with it: that
  order is no longer this app's, and a page that diverges from upstream is a
  defect unless the owner asks for it.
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

### Android settings — every row acts

**No row without a consumer.** A row is a promise: it writes a preference and
code outside the settings screens reads it. A row that only stores a value, a
page nothing navigates to and an option kept "for later" are the same defect, so
there is no "coming soon" entry anywhere — an unimplemented feature gets no row.
This rule governs the Metrolist-based app on `axolotl-music-apk`, and it is the
same standard the desktop settings are held to.

- The check is mechanical and lives with the app: `python
  android/scripts/settings_audit.py` (exit 1 on a problem) prints every
  preference the registry wires with the code that reads it, and `--markdown
  android/SETTINGS-AUDIT.md` writes the table that ships as
  `android/SETTINGS-AUDIT.md` on that branch. It looks for `settings.<x>`,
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

### Android settings and About — the render check

- **Composed, not merely compiled.** `SettingsRenderCheckTest`
  (`androidApp/src/test/kotlin/com/metrolist/android/settings/`) renders the real
  `SharedSettingsScreen` and the real `AboutScreen` on Robolectric's native
  graphics and asserts on the result: the root groups' rows (Interface, Playback with **Device Sync**, Privacy & security, Storage & data, Application & about, then the Updates section) are on screen in that order, every
  row the viewport draws whole has a non-zero box and visible ink in its icon
  gutter (the row's left 48 dp, compared against the row's own container colour,
  so a tint equal to the surface fails), every registry category draws all of
  its sections' rows inline in one scroll and no section heading doubles as a
  row that opens a section, Appearance opens *Theme & Colors* as its own page
  (and the theme rows are no longer inline in Appearance), and each
  host-provided category composes its page. About must
  display the developer, website, repository and community entries — the last
  one labelled with the Telegram brand it opens — call back with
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
- **A category is one page of sections, not a menu of them.** A registry page
  with several sections draws those sections inline: the section heading
  (`SettingsItemGroup`, small grey text), then that section's card of rows, then
  the next heading. There is no intermediate row per section, the title stays
  the category's, and Back closes the page in one step. A search result scrolls
  straight to its row. Every host-provided page (`custom = true`: storage,
  backup, updates, Android Auto, supported links, integrations, device sync)
  keeps its own layout.
- **The layout follows the owner's earlier edition, the code is this
  repository's.** The category → inline sections → settings shape was rebuilt from the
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
  Sites → Secrets. `version.apk.txt`, `version.de.txt`, the changelogs, the tests and the docs
  carry none, and a test that needs a key takes it from the environment and skips
  without it.
- **The check before a push** is `python scripts/secret_scan.py` from the
  repository root: tracked files only, no dependency, exit 1 on a hit. It looks
  for a private key block, a cloud or chat token, a Google API key, a Discord
  webhook and a `password=`/`api_key=` assignment with a real-looking value.
- **A dependency advisory** is fixed by moving to the patched version, not by
  suppressing the alert. A false positive is dismissed on the alert itself with
  the reason, and that decision is written in this file with its date.
- **Known exception (2026-12-02) — alert #1 resolved as false positive
  (2026-12-18):** `AIzaSyDyT5W0Jh49F30Pqqtyfdf7pDLFKLJoAnw`, in
  `BotGuardPoTokenMinter.kt` and `PageBoundPoTokenMinter.kt` of the imported
  Android tree. It is the YouTube web client key, public by design: it names the
  innertube client and authorises no user. It is allowlisted by value in
  `scripts/secret_scan.py`, so any other key in those files is still reported,
  and no keystore, account or relay credential is added next to it. Secret
  scanning alert #1 was reviewed and resolved as `false_positive` on
  2026-12-18; `python scripts/secret_scan.py` reports no credentials.

### Cleanup — before every release commit, and when asked

A release commit leaves no scratch behind on the machine. Do this **before** a
commit that carries program code, and any time the owner asks for a cleanup or
sends `/clean`:

1. `cd android && ./gradlew --stop` — stop the Gradle daemons, here and in
   every worktree (`./gradlew --stop` at the root and in `.worktrees/de`).
2. Remove the outputs the work produced, all regenerable: the root `build/`
   (screenshots, logs, extracted upstream trees, one-off scripts written for the
   task), `android/.gradle` and `android/*/build`, and in a worktree
   `.worktrees/de/build`, `.worktrees/de/.gradle` and `.worktrees/de/.kotlin`.
3. Remove the caches those builds filled, because they are what actually takes
   the disk. On this machine that is where the space of C: comes back:
   - Gradle and JVM: `~/.gradle/caches`, `~/.gradle/daemon`, `~/.gradle/wrapper`,
     `~/.gradle/compose-jb`, `~/.gradle/build-scan-data`, `~/.gradle/kotlin-profile`,
     `~/.kotlin`, `~/.m2`, `~/.javacpp`, `~/.openjfx`, `~/.skiko`.
   - adb and emulator: `~/.android/cache`, `~/.android/build-cache`, the AVD under
     `~/.android/avd/` (`*.avd`), and from `%LOCALAPPDATA%/Android/Sdk` the parts the
     build does not need: `emulator`, `system-images`, `sources`, and every
     `build-tools/<v>` and `platforms/android-<v>` older than the ones
     `android/gradle.properties` and `build.gradle.kts` name (37.0.0, android-37.1 on
     2026-12-29). The current build-tools, NDK and CMake stay.
   - Node and Python: the npm cache (`%LOCALAPPDATA%/npm-cache`, `~/.npm`), any
     `*.tsbuildinfo` or `node_modules/.cache` a TypeScript build wrote, `~/.cache/pkg`,
     `%LOCALAPPDATA%/pip`, `%LOCALAPPDATA%/ms-playwright`.
   - The desktop app's own caches: `~/.axolotlmusic/cache`, `javafx-cache`,
     `javacpp`, `image_cache`, `animated_artwork_cache`, `~/.cache/metrolist`,
     `~/.cache/bitchord`.
   - The agent's own caches: the leftover installer in
     `%LOCALAPPDATA%/codebufffreebuff-desktop-updater` (renamed
     `@codebufffreebuff-desktop-updater` since) and the Chromium caches under
     `%APPDATA%/Freebuff` (`Cache`, `Code Cache`, `GPUCache`, and the like), which
     are locked while the app runs and go on the next pass.
   - The scratch files this work created under `.ignore/`.
   Measured once: about **9.5 GB** in `~/.gradle` from one day of APK builds. On
   2026-12-29 this list freed about **11 GB** on C: (20.5 GB free afterwards).
   Keep `~/.android/adbkey`. Never the owner's own files (Downloads, Documents,
   app data).
4. `adb kill-server` (`%LOCALAPPDATA%/Android/Sdk/platform-tools/adb.exe` on this
   machine) — no adb server is left running.
5. Remove the temporary folders the work created. Scratch goes under `.ignore/`
   at the workspace root (gitignored) or under `%TEMP%`, and nowhere else: a
   temporary folder left in the repository tree, a worktree or any other place
   is a mistake and is deleted before finishing. Under `%TEMP%` remove only the
   entries this work created, never the running tool's own live folders. Clean
   up what the work put in `.ignore/`; `/clean` removes only those scratch files
   and leaves the rest of `.ignore/` (including the owner's `.ignore/portable-axl`)
   alone.
6. Check `git status` for stray files and remove them from the working tree.

**Only `.ignore/` and `%TEMP%` are scratch.** Temporary files, downloads,
screenshots, logs and one-off scripts for a task go under `.ignore/` at the
workspace root, which is gitignored, or under `%TEMP%`. Never write scratch
files into a tracked folder, a worktree or `/tmp`; never move the owner's files
under `.ignore/` or `%TEMP%` into the repository, and never delete what belongs
to the owner there.

Never remove `.git`, a file the owner supplied (`logo.png` and the other brand
masters), anything under `desktop/icons/`, an Android SDK part the build needs
(current build-tools, NDK, CMake, platform-tools), the owner's data (Downloads,
Documents, browser profiles, `Packages`, `%APPDATA%/Telegram Desktop`), the
system files (`hiberfil.sys`, `pagefile.sys`) or a directory the owner made
(`.ignore/`, `.worktrees/`) without asking first. Say what was removed and what
was kept, with the gigabytes. The cost of the next build is the point of
the step: caches are rebuilt, not shipped.

### Pre-commit checklist

Before any code commit: `version.de.txt` bumped (and `version.apk.txt` synced when
it changed on the APK branch), `CHANGELOG.md` entry written,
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

### Desktop interaction — the two invariants

- **One playback state, and it follows the sound.** Every player surface
  (`MiniPlayerBar`, the mini window, `ExpandedPlayerScreen`) reads
  `PlayerViewModel.playerInfo`, and `PlaybackStateHolder` copies it from
  `AudioEngine.playbackState`, so there is one source and nothing derives a
  second one. A moving `time-pos` is proof that audio runs, so
  `playbackStateOnProgress` (`data/player/mpv/MpvAudioEngine.kt`) turns
  `BUFFERING`/`PAUSED` into `PLAYING` when the playhead advances and leaves the
  state alone while mpv reports `pause=yes`. **Proven:** removing that line makes
  `PlaybackStateOnProgressTest > aMovingPlayheadMeansTheTrackIsPlaying` fail
  (`org.opentest4j.AssertionFailedError`, exit 1) and it passes with the line.
  `PlaybackBarStateTest` plays a real track through `MainAppScaffold`, reads the
  bar's own control ("Pause") and clicks it back.
- **The intro is the screen, not a scrim over the shell.** `AppRoot`
  (`presentation/screens/AppRoot.kt`) owns the one decision the window root
  makes between `IntroSplash` and the shell; `Main.kt` hands it the collected
  settings and the scaffold as its slot, so a test drives the real root with
  injected state and no window. `AppRootFirstClickTest` composes it with the
  intro up, asserts the shell's control does not exist (`assertDoesNotExist` on
  `mini-bar-play-pause`), dismisses the intro with "Click to skip", then asserts
  the first press on the bar performs its action. **Proven:** restoring the old
  composition (shell composed under the intro) makes it fail with `Reason: Did
  not expect any node but found '1' node that satisfies: (TestTag =
  'mini-bar-play-pause')`, exit 1.
- **No other layer fills the window and takes presses.** An audit of the shell
  (`clickable` next to `fillMaxSize` across `presentation/screens` and
  `presentation/components`) finds only `IntroSplash`; the two other hits are
  thumbnail overlays inside dialogs. A new full-window layer is a sibling of
  `AppRoot`, never a `clickable` surface above the shell.
- **What stays untestable:** the AWT/OS layer. A window that is not focused can
  take the activating click before Compose sees it, and no Compose test drives
  real window activation. The manual check for that half is: start the app, put
  another window in front, then click a control on the return — it must act on
  that first click.
- Run the invariants with `./gradlew :desktop:test --tests
  "com.piboh.axolotl.desktop.compose.*" --tests
  "com.piboh.axolotl.desktop.data.player.mpv.PlaybackStateOnProgressTest"`.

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
- A lyrics change is verified on the packaged app: `--verify-backend-playback` (a real
  remote fetch, the synced line count and the active line at a known playhead) plus
  `:lyricsProvider:test`. Compiling is not evidence that lyrics still work.
- On branch `axolotl-music-apk`, `cd android && ./gradlew :androidApp:assembleDebug`
  must end with exit 0 and write `android/androidApp/build/outputs/apk/debug/`;
  check the built APK's version with `aapt2 dump badging` (or the build log) —
  `versionName` must be Metrolist's `x.y.z` plus the digit from `version.apk.txt`.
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