# Axolotl Music DE — dev guide

How to set up a working copy of the desktop edition.

## Prerequisites

- **JDK 21 or newer** (`java -version`); the Gradle toolchain targets 21.
- Windows, Linux or macOS on a desktop.
- On Windows, `libmpv-2.dll` is downloaded by `:desktop:setupMpvWindows` during
  the build, so no manual step is needed.
- Optional: Node 18+ if you work on `sync-server/` or `listen-together-server/`.

## Clone and build

```bash
git clone https://github.com/PiBOH/axolotl-music
cd axolotl-music
./gradlew :desktop:run
```

Useful tasks:

```bash
./gradlew :desktop:compileKotlin       # typecheck a change
./gradlew :desktop:test                # store and view-model tests
./gradlew :desktop:createDistributable # app image under build/compose/binaries
```

## Working on the app

- The window, the shortcuts and the startup flags live in
  `desktop/src/main/kotlin/Main.kt`.
- Screens are in `desktop/src/main/kotlin/com/piboh/axolotl/desktop/presentation/`.
- The JSON store is `data/store/LocalLibraryStore.kt`; the options file is
  `data/preferences/` plus `SettingsFile`.
- Read `AGENTS.md` before changing code: it carries the conventions (commit
  style, `version.txt`, tooltips, icons, performance) and the rule that this
  repository is original work only.

## Headless checks

```bash
./gradlew :desktop:run --args="--benchmark-first-frame"     # prints TIME_TO_FIRST_FRAME and exits
./gradlew :desktop:run --args="--verify-store-write"        # real write through the app's graph
./gradlew :desktop:run --args="--cards-render-check"        # renders the settings cards
```

## The two servers

```bash
cd sync-server && npm install && npm start            # device pairing + mailbox
cd listen-together-server && npm install && npm start # Listen Together rooms
node scripts/check-listen-together.js ws://127.0.0.1:8080
```

Both are deployed from `render.yaml`.
