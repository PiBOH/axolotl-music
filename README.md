# Axolotl Music DE

The desktop edition of Axolotl Music: a music player for **Windows, Linux and
macOS**, written in Kotlin with Compose Multiplatform.

It plays a local library and streams YouTube Music in the same window, keeps
synced lyrics, and can pair with another device to keep queue, playlists and
history together.

## Features

- **Local library**: folder scan, albums, artists, genres, playlists, duplicates,
  library health with relink, weekly full backups and a full-device backup file.
- **YouTube Music**: search, albums, artists, playlists, an in-app sign-in window,
  several accounts switched without a restart, stream resolution through
  `:innertube` and playback in libmpv.
- **Other servers**: Jellyfin, Navidrome and Subsonic.
- **Lyrics**: synced and plain, from several providers, with local `.lrc` files
  first.
- **Player**: queue, shuffle, repeat, crossfade, equalizer, sleep timer, mini
  player, media keys and a "listen together" room.
- **Sync**: device pairing and mailbox over the `sync-server` relay.
- **Look**: Material 3 expressive with a palette generated from the current
  artwork, 120 FPS rendering and dynamic colour.
- **Privacy**: the YouTube session is sealed at rest; diagnostics redact it.

## Requirements

- JDK 21 or newer.
- Windows, Linux or macOS on a desktop.
- On Windows, `libmpv-2.dll` is fetched by `:desktop:setupMpvWindows` on the
  first build, so nothing has to be installed by hand.

## Build and run

```bash
./gradlew :desktop:run                 # start the app
./gradlew :desktop:compileKotlin       # typecheck the change
./gradlew :desktop:test                # store and view-model tests
./gradlew :desktop:createDistributable # app image under build/compose/binaries
```

The installer for the current platform is produced with the packaging tasks in
`desktop/build.gradle.kts` (`:desktop:windowsInstaller` for the Inno Setup
package on Windows).

## Modules

| Module | Role |
|---|---|
| `desktop/` | the application (Compose Multiplatform) |
| `innertube/` | YouTube Music inner-API client |
| `lyricsProvider/` | lyrics providers and the shared lyric model |
| `spotify/` | Spotify auth and playlist import |
| `sync/` | device-sync model and WebSocket client |
| `sync-server/` | the WebSocket relay (Node.js, deployed on Render) |

## Repository

- Source, releases and issues: <https://github.com/PiBOH/axolotl-music>
- Installer walkthrough: [INSTALL-GUIDE.md](INSTALL-GUIDE.md)
- What changed: [CHANGELOG.md](CHANGELOG.md)
- Open work: [TODO.md](TODO.md)

## License

BSD 3-Clause. See [LICENSE](LICENSE) and [rules.md](rules.md).
