<p align="center">
  <img src="logo.png" alt="Axolotl Music logo" width="160">
</p>

<h1 align="center">Axolotl Music</h1>

<p align="center">
  <b>A desktop music player that keeps your library and your devices in step.</b><br>
  <sub>Local files, YouTube Music, Jellyfin, Navidrome and Subsonic in one Material 3 window, for Windows, Linux and macOS.</sub>
</p>

<p align="center">
  <a href="https://github.com/PiBOH/axolotl-music/releases/latest">
    <img src="https://img.shields.io/github/v/release/PiBOH/axolotl-music?include_prereleases&label=download&style=for-the-badge&color=4CAF50" alt="Download the latest release">
  </a>
  <a href="https://github.com/PiBOH/axolotl-music/releases">
    <img src="https://img.shields.io/github/downloads/PiBOH/axolotl-music/total?style=for-the-badge&color=blue" alt="Total downloads">
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/github/license/PiBOH/axolotl-music?style=for-the-badge&color=brightgreen" alt="GPL-3.0-only license">
  </a>
  <a href="https://github.com/PiBOH/axolotl-music/commits/axolotl-music-de">
    <img src="https://img.shields.io/github/last-commit/PiBOH/axolotl-music/axolotl-music-de?style=for-the-badge" alt="Last commit">
  </a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Windows-10%2B-0078D6?style=flat-square&logo=windows&logoColor=white" alt="Windows 10+">
  <img src="https://img.shields.io/badge/Linux-.deb%20%7C%20.rpm%20%7C%20AppImage-FCC624?style=flat-square&logo=linux&logoColor=black" alt="Linux">
  <img src="https://img.shields.io/badge/macOS-Intel%20%26%20Apple%20Silicon-000000?style=flat-square&logo=apple&logoColor=white" alt="macOS">
  <img src="https://img.shields.io/badge/Kotlin-2.x-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Compose Multiplatform">
</p>

---

## 🎧 About Axolotl Music

**Axolotl Music** is a desktop player for people who keep their music in more than one place. It reads a local folder, a YouTube Music account, a Jellyfin, Navidrome or Subsonic server, and shows all of it as one queue: one search, one library, one now-playing bar.

It is a **Compose Multiplatform** application in **Kotlin**, playing through **libmpv**, with a Material 3 interface whose palette is generated from the artwork of the track that is playing. Everything it stores lives in a single JSON file on your computer — no database server, no account on our side, no telemetry.

> **Unofficial project.** Axolotl Music is not affiliated with, endorsed by or supported by YouTube, Google or any music service it can connect to.

---

## Features

<table align="center" width="100%">
<tr valign="top">
<td width="50%">

### 🎵 Every source, one library
- Local files with tags, cover art and folder watching.
- YouTube Music through its own inner-API client, with playlists, albums, artists and search.
- Jellyfin, Navidrome and Subsonic, added from Settings with their own address and credentials.
- One queue and one player for all of them.

</td>
<td width="50%">

### 🎨 A window that follows the music
- Material 3 expressive UI with a palette generated from the current artwork.
- Synced lyrics, with a romanizer for scripts you cannot read.
- Now playing, queue, playlists, library and right panel, each one a page of its own.
- 120 FPS renderer with vsync, and a resize that does not repaint the window.

</td>
</tr>
<tr valign="top">
<td width="50%">

### 🔗 Devices in sync
- Pair the phone edition with a six-digit code.
- Presence, playback snapshots and a shared queue, over a WebSocket relay.
- Listen Together rooms: create one, approve the guests, listen at the same time.
- Every pairing and mailbox keeps its own state in `~/.axolotlmusic/device-sync.json`.

</td>
<td width="50%">

### 🔒 Private by default
- No analytics, no trackers, no advertising SDK.
- The YouTube session is sealed at rest (DPAPI on Windows, AES-256-GCM with the keychain elsewhere).
- Logs pass through a redactor, so a token never reaches a file.
- One JSON store, written atomically, with a `.bak` beside it.

</td>
</tr>
<tr valign="top">
<td width="50%">

### 🔄 Updates from GitHub
- The Updates page lives in the Settings root: installed and latest version, release notes, download, install.
- An opt-in *Nightly builds* switch follows the nightly channel from the `de-nightly` branch, including split downloads.
- The installer is verified by SHA-256 before it runs.
- A new build appears when a release or nightly is published, and the check never blocks the player.

</td>
<td width="50%">

### 🧩 Built for contributors
- Centralised versioning in `version.txt`.
- Desktop installers built and published by CI on every `v` commit.
- A generated `CHANGELOG.md` from the full record in `CHANGELOG.dev.md`.
- GPL-3.0-only, with the rules the code follows written down in `AGENTS.md`.

</td>
</tr>
</table>

---

## 📲 Install

1. Open the [**latest release**](https://github.com/PiBOH/axolotl-music/releases) and pick the file for your system.
2. **Windows** — run `AxolotlMusic-<version>.exe` (installer) or the `.msi`. There is an ARM64 build as well.
3. **Linux** — install the `.deb` or the `.rpm`, or run the `.AppImage` without installing anything. Arch users get `AxolotlMusic-<version>-AUR.tar.gz`.
4. **macOS** — open the `.dmg` (Intel or Apple Silicon) and drag the app into Applications. The `.pkg` installs it for you.

The release also carries `SHA256SUMS` and `INSTALL-GUIDE.md`.

---

## 🛠️ Build from source

**Requirements:** [JDK 21](https://adoptium.net/), and the Gradle wrapper that comes with the repository. The desktop packages need the JDK that ships `jpackage` (any JDK 21 distribution has it); macOS builds must run on macOS.

```bash
# 1. Clone
git clone https://github.com/PiBOH/axolotl-music.git
cd axolotl-music

# 2. Run it
./gradlew :desktop:run

# 3. Package it for this system
./gradlew :desktop:packageDistributionForCurrentOS
```

The packaged application is written to `desktop/build/compose/binaries/main/app/AxolotlMusic/`, the installers to `desktop/build/compose/binaries/main/`.

---

## 🚀 Versioning and automatic releases

The single source of truth is **`version.txt`**, six value lines (comments start with `#`):

```text
6.0.8.11   # 1. release prefix version
149        # 2. prefix version code
beta       # 3. prefix channel
2.0.0      # 4. desktop edition version
466        # 5. desktop edition version code
beta2      # 6. desktop edition channel
```

The desktop edition is `2.0.0-beta<N>`: line 4 stays `2.0.0`, line 6 carries `beta<N>`, and line 5 moves with it. The release string is `<prefix>_DE-<version>-<channel>` — `6.0.8.11_DE-2.0.0-beta2` — and it is the tag and the commit prefix.

- Push a commit to `axolotl-music-de` whose message **starts with that release string** and `Auto Release` builds Windows, Linux and macOS, then publishes the release.
- `Actions → Auto Release → Run workflow` does the same by hand.
- The changelog section of that version becomes the release body; `CHANGELOG.md` is generated from `CHANGELOG.dev.md` by `python scripts/split_changelog.py`, never edited by hand.

The Android edition has its own rule: its own `x.y.z` plus a fourth digit that only our updates move, carried by lines 1-3 of `version.txt`.

---

## 🗂️ Project structure

```text
desktop/src/main/kotlin/com/piboh/axolotl/desktop/
├── data/            # library store, settings, sources, player (libmpv)
├── domain/          # models and use cases
├── presentation/    # view models, one per screen
├── platform/        # Windows, Linux and macOS specifics
└── ui/              # theme and screens

innertube/           # YouTube Music inner-API client
lyricsProvider/      # lyrics providers and the shared lyric model
spotify/             # Spotify auth and playlist import
sync/                # device-sync model and WebSocket client
sync-server/         # WebSocket relay for pairing and mailbox
listen-together-server/  # rooms for listening together
installer/windows/   # Inno Setup script
.github/workflows/   # per-OS builds, auto release, website data
```

---

## 🔒 Privacy

Axolotl Music collects nothing. There is no analytics, no telemetry and no advertising. Your library, your playlists, your settings and your session stay on your computer: the library and the settings are JSON files under `~/.axolotlmusic/`, the session is sealed at rest, and the only traffic the app makes is to the sources you configure, to the sync relay you pair with, and to GitHub when it looks for an update.

---

## 📄 License

Released under the [GNU General Public License v3.0 only](LICENSE).

Third-party components, fonts, the people credited for this project and the projects it builds on are listed inside the app, in **Settings → About → Licenses & attribution**.

---

<div align="center">

### Community & support

Report bugs, propose features or contribute code on GitHub.

<a href="https://github.com/PiBOH/axolotl-music/issues/new/choose">
  <img src="https://img.shields.io/badge/Report%20a%20bug-EF4444?style=for-the-badge&logo=github&logoColor=white" alt="Report a bug">
</a>
<a href="https://github.com/PiBOH/axolotl-music/pulls">
  <img src="https://img.shields.io/badge/Pull%20requests-38BDF8?style=for-the-badge&logo=github&logoColor=white" alt="Pull requests">
</a>
<a href="https://github.com/PiBOH/axolotl-music/releases">
  <img src="https://img.shields.io/badge/Releases-4CAF50?style=for-the-badge&logo=github&logoColor=white" alt="Releases">
</a>

<br><br>

<sub>Made with ❤️ by <a href="https://piboh.github.io/">PiBOH</a></sub><br>
<sub>⭐ Star this repo if you find it useful!</sub>

</div>
