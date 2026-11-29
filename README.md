<p align="center">
  <img src="desktop/src/main/resources/icons/icon.png" width="120" alt="Axolotl Music DE">
</p>

<h1 align="center">Axolotl Music DE</h1>

<p align="center">
  A desktop music player for Windows, Linux and macOS, built with Kotlin and Compose Multiplatform.
</p>

---

Axolotl Music DE plays what is on your disk and what is on YouTube Music in one
window, with synced lyrics, a queue you can rearrange, and a palette that comes
from the cover of the track that is playing. **DE** stands for *Desktop
Edition*: this repository is that edition only, and it is the only thing it
builds.

## What it does

- **Your library** — add folders, scan once, then browse songs, albums, artists,
  genres, folders and playlists. Missing files can be relinked, duplicates
  grouped and removed, and the library is checked for broken covers and orphan
  playlist entries.
- **YouTube Music** — search the catalogue, open albums and artists, follow and
  edit your playlists, sign in from inside the app or import a browser session,
  and keep several accounts without restarting.
- **Other servers** — Jellyfin, Navidrome and Subsonic libraries sit next to the
  local one.
- **Lyrics** — `.lrc` files first, then the online providers, with a romanized
  line under the original for Japanese, Korean, Cyrillic, Hindi and Punjabi
  scripts.
- **Player** — queue with shuffle and repeat, crossfade, equalizer, sleep timer,
  mini player, media keys, an expanded "now playing" surface and a full-screen
  lyrics view.
- **Listen Together** — host a room, approve who joins, and let everyone follow
  the same queue through our own relay.
- **Devices** — pair two installs and keep queue, playlists and history in step,
  over the relay or on the local network.
- **Backups** — a weekly full backup, a manual full-device export and
  per-section exports, all restorable from Settings.
- **Look and feel** — Material 3 expressive, dynamic colour from the artwork,
  vector icons, and a rendering path that targets 120 FPS.

## Requirements

| | |
|---|---|
| OS | Windows 10/11, a modern Linux desktop, macOS (Apple silicon or Intel) |
| JDK | 21 or newer |
| Build tool | the Gradle wrapper in the repository |
| Node | 18+ only if you work on the two servers |

On Windows, `libmpv-2.dll` is downloaded by `:desktop:setupMpvWindows` during
the first build, so nothing has to be installed by hand.

## Run it

```bash
git clone https://github.com/PiBOH/axolotl-music
cd axolotl-music
./gradlew :desktop:run
```

Package it:

```bash
./gradlew :desktop:createDistributable    # app image under build/compose/binaries
./gradlew :desktop:windowsInstaller       # build/installer/AxolotlMusic-<version>-setup.exe
```

The installers for every system are on the
[releases page](https://github.com/PiBOH/axolotl-music/releases); the step by
step walkthrough is in [INSTALL-GUIDE.md](INSTALL-GUIDE.md).

## First run

1. **Settings → Music folders** — add the folders that hold your audio.
2. **Settings → Accounts** — sign in to YouTube Music (or import a browser
   session) to search the catalogue.
3. **Settings → Appearance** — pick a theme; dynamic colour follows the artwork.
4. Play something. The queue, the resume point and the library are saved as you
   go.

Everything lives in `~/.axolotlmusic` (`%USERPROFILE%\.axolotlmusic` on
Windows): `device-sync.json` for the library and data, `settings.json` for the
options (hand-editable, watched while the app runs), `backups/` for the weekly
copies.

## How it is built

| Path | What lives there |
|---|---|
| `desktop/` | the application: shell, screens, player, store, theme |
| `innertube/` | the YouTube Music inner-API client |
| `lyricsProvider/` | online lyrics providers and the lyric model |
| `spotify/` | Spotify sign-in and playlist import |
| `sync/` | the device-sync model and the WebSocket client |
| `sync-server/` | relay for pairing and the mailbox (Node.js) |
| `listen-together-server/` | rooms for Listen Together (Node.js) |
| `installer/windows/` | the Inno Setup script |
| `scripts/` | release, packaging and verification helpers |
| `.github/workflows/` | the per-OS desktop builds and the release pipeline |

The audio engine is **libmpv**, driven through JNA, with the stream resolved by
`:innertube` and handed over with the headers it needs. Storage is one JSON
document; there is no database engine.

### The two servers

```bash
cd sync-server && npm install && npm start            # pairing + mailbox
cd listen-together-server && npm install && npm start # Listen Together
```

`render.yaml` deploys both, and their addresses are the defaults the app ships
with; Settings can point it somewhere else. Their protocols are documented in
[`sync-server/README.md`](sync-server/README.md) and
[`listen-together-server/README.md`](listen-together-server/README.md).

## Checks you can run

```bash
./gradlew :desktop:compileKotlin                       # typecheck
./gradlew :desktop:test :sync:test :lyricsProvider:test
./gradlew :desktop:run --args="--benchmark-first-frame"    # startup, prints TIME_TO_FIRST_FRAME
./gradlew :desktop:run --args="--verify-store-write"       # a real write through the app's graph
node scripts/check-listen-together.js ws://127.0.0.1:8080 # two clients through the room relay
```

`scripts/verify-release.ps1` verifies a built Windows installer end to end:
version resource, checksum, image payload, packaged WebView, install, startup,
uninstall and restore.

## Documentation

- [INSTALL-GUIDE.md](INSTALL-GUIDE.md) — install, first run, uninstall
- [CHANGELOG.md](CHANGELOG.md) — what changed
- [TODO.md](TODO.md) — open work
- [ERRORS.md](ERRORS.md) — error codes and what they mean
- [AGENTS.md](AGENTS.md) — how to work on this code (and the rules that apply)
- [development_guide.md](development_guide.md) — local setup in detail

## License

**GNU GPL v3.0 only** (`GPL-3.0-only`) — see [LICENSE](LICENSE) and
[rules.md](rules.md). A fork must stay free software under the same license and
make its source available; the name and the logo stay with the project, so a
fork may not present itself as Axolotl Music DE.

Parts of the code were first published under the MIT License. Their notice is
kept whole in
[`desktop/src/main/resources/licenses/AXOLOTL_CONTRIBUTORS.txt`](desktop/src/main/resources/licenses/AXOLOTL_CONTRIBUTORS.txt),
as both licenses require. Third-party components keep their own licenses; the
notices ship with the app and are listed in
[`desktop/src/main/resources/licenses/THIRD_PARTY_NOTICES.md`](desktop/src/main/resources/licenses/THIRD_PARTY_NOTICES.md).

This project is original work. Do not add code, assets, strings or design taken
from another music player — see the hard rule at the top of [AGENTS.md](AGENTS.md).
