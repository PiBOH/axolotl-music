# Install Axolotl Music DE

Axolotl Music DE ships as a desktop package for Windows, Linux and macOS. Grab
the file for your system from
<https://github.com/PiBOH/axolotl-music/releases>.

| System | File | Install |
|---|---|---|
| Windows 10/11 (x64) | `AxolotlMusic-<version>-setup.exe` | run it, choose a folder, finish |
| macOS (Apple silicon / Intel) | `.dmg` | open it and drag the app to Applications |
| Linux | `.deb`, `.rpm` or AppImage | your package manager, or run the AppImage |

The Windows installer registers the app, its uninstall entry and its Start Menu
shortcut, and installs per user or per machine depending on the elevation you
give it.

## First start

1. Open **Settings → Music folders** and add the folders that hold your audio.
2. Wait for the first scan; the library fills as files are read.
3. Optionally sign in to YouTube Music from **Settings → Accounts**. The session
   is stored sealed, and a signed-in browser can be imported instead.
4. Pick a theme in **Settings → Appearance**; dynamic colour follows the current
   artwork.

## Where your data lives

Everything stays in one folder: `~/.axolotlmusic` (`%USERPROFILE%\.axolotlmusic`
on Windows).

- `device-sync.json` — library, playlists, histories, pairing data.
- `settings.json` — options, hand-editable and watched while the app runs.
- `backups/` — the weekly full backups.

Backup and restore are in **Settings → Backup & Restore**: a full-device
`.axolotl.lbkp` file, or a section export as `.axolotl.sbkp`.

## Uninstall

- **Windows**: Settings → Apps → Axolotl Music → Uninstall. The data folder is
  left in place; delete it by hand to remove everything.
- **macOS**: move the app to the Bin, then delete `~/.axolotlmusic`.
- **Linux**: remove the package; `~/.axolotlmusic` stays until you delete it.

## Build from source

```bash
./gradlew :desktop:run                 # run it
./gradlew :desktop:createDistributable # app image
```

A JDK 21 or newer is required. On Windows the libmpv payload is downloaded by
`:desktop:setupMpvWindows` during the build.

## Troubleshooting

- **No sound on Windows**: check that the packaged folder holds `libmpv-2.dll`
  and `vulkan-1.dll`; a build that skipped `:desktop:setupMpvWindows` has the
  first one missing.
- **The window is slow after a resize**: the renderer is chosen per host
  (Direct3D, Metal, OpenGL). Start with `--fps-log=fps.log` and read the recorded
  frame rate before changing anything.
- **YouTube Music says the session expired**: sign in again from Settings →
  Accounts, or import the session from a signed-in browser.
