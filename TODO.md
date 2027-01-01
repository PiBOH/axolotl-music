# TODO

Open work for Axolotl Music DE. `[x]` done, `[~]` in progress, `[ ]` open.

## Repository

- [x] Keep only the desktop edition and the pure-JVM modules it compiles against.
- [x] Point the workflows, the links and the docs at `main`.
- [x] Drop the Android build from `Auto Release` and the APK download paths.
- [x] Build both APKs in `Auto Release` from `axolotl-music-apk` and ship them in
      the desktop release; a release without them stays red.
- [x] License the project GPL-3.0-only and update `rules.md`, the notices, the
      packaging metadata and the Node servers.
- [x] Rewrite README, CHANGELOG, the install guide and the agent guide.
- [x] Strip the last upstream-derived names from the desktop sources, the metadata
      and the ignores.
- [ ] Publish the first release of the recreated repository and check the
      installers on all three systems.
- [ ] Fill the THIRD PARTY group in `contributorsde.json` with the people
      credited from other repositories.
- [x] Rebuild the website as a generated site (`site/build.py`) published by `pages-deploy.yml`.

## Licensing

- [x] Distribute the project under `GPL-3.0-only`; the owner chose this over a
      permission or a rewrite, so the desktop blocks that derive from the
      upstream GPL-3.0 project are covered by the license of the whole program.
      The MIT notice of the portions first published under MIT stays intact in
      `licenses/AXOLOTL_CONTRIBUTORS.txt`.
- [x] Make `Licences_attributions.md` the single repository-wide licence
      reference on both branches, document the rule in `AGENTS.md`, and keep the
      in-app `THIRD_PARTY_NOTICES.md` as its consistent slice.
- [x] Merge every third-party notice into `Licences_attributions.md` in the
      `THIRD_PARTY_NOTICES.md` format, keep the in-app slice consistent, and
      replicate the merged file on `axolotl-music-apk`.
- [x] Split Nightly Desktop assets over the GitHub 100 MB limit into 90 MiB
      chunks recorded in `nightly.json`, and let the nightly tolerate a
      cancelled macOS arm64 runner while Auto Release still requires both.
- [x] Verify the portable build end to end (Full Player in Stile lettore,
      mobile library icons, real BitChord playback) and exercise the Metrolist
      fallback with `AXOLOTL_FORCE_METROLIST_FALLBACK=1`.
- [ ] Keep `licenses/THIRD_PARTY_NOTICES.md` and `Licences_attributions.md`
      current whenever a dependency, a font or a bundled binary changes.

## Desktop

- [x] Restore `CHANGELOG.dev.md` and `CHANGELOG.md` as the two-file record and
      generate the short one with `scripts/split_changelog.py`.
- [x] Move Updates to the settings root, hide System behind seven logo taps in
      About, and keep the performance monitor and the developer options in it.
- [x] List the `contributorsde.json` people in `About > Licenses & attribution`.
- [x] Version the desktop edition as `2.0.0-betaN`.
- [x] Port the three players (full, mini, windowed) onto the new base and make
      each one the default, with a setting per surface.
- [x] Import the old `~/.vivimusic` settings and local library into
      `~/.axolotlmusic/legacy-vivi`, and leave the old folder untouched.
- [x] Rest the mini player at the bottom of the content and regenerate every
      logo from the master `logo.png`.
- [x] Match the frozen full player header (equalizer, output device, speed,
      sleep timer, miniplayer, queue) and give the output device a real
      `audioOutputDevice` setting consumed by the FFmpeg renderer.
- [x] Pin the windowed player (always-on-top) and restore the main window from
      it.
- [x] Open the performance monitor's Floating window mode and Live log in separate
      native desktop windows instead of an in-window overlay or dialog.
- [x] Bring an open Live log window to the front when *Live log* is clicked again
      in Developer options, including when it is behind the main window.
- [x] Show a downloaded update as ready only after its installer is verified, so an
      interrupted download never looks complete (#82).
- [x] Support mouse back/forward side buttons across AWT and Wayland, including
      browser navigation keys and the X11 buttons 8/9.
- [x] Inline lyrics search/change and alignment/size/romanization in the full
      player's lyrics panel, on the same settings Settings > Lyrics edits.
- [x] Move the audio output on a live device change, with fallback to the
      system default when the device is gone.
- [x] Replace the imported sign-in dialog with the pre-freeze JavaFX WebView
      sign-in window; keep `--youtube-webview-check` as its smoke check.
- [x] Audit every logo and icon that reaches the app and the installer against
      the master `logo.png`, drop the stale old-logo vectors, and make the
      installer delete the old jars and Start Menu shortcut on upgrade.
- [x] Keep every runtime write inside `~/.axolotlmusic`: temp files, Nucleus,
      JavaCPP and JavaFX caches, WebView data, and local-only SMTC cover URIs.
- [x] Draw the builtin library collections with the regenerated
      `library_cover_*.webp` covers and use the master `logo.png` as the
      window, taskbar and tray icon.

- [x] Put the Full Player in the existing `Stile lettore` dropdown, keep Mini
      and Windowed players in the desktop players group, and sync the choice
      with `desktopPlayerDesign`.
- [x] Draw Like, Downloaded, Top 100, Cache and Uploaded with the mobile
      library icons without touching the Android icons.
- [x] Rebuild the desktop backend on BitChord `v1.10.1` Hotfix
      (`bitchordBackend`) as the primary audio stream resolver with the
      Metrolist fallback, and port the latest Metrolist video engine and its
      desktop looping input.
- [x] Match Vivi canvases strictly by title, artist and album with diacritic
      folding.
- [x] Split `version.txt` into `version.apk.txt` and `version.de.txt`, sync the
      APK version `14.1.0.5` on both branches, and update readers and workflows.
- [x] Resolve secret-scanning alert #1 as a false positive and record the date
      in `AGENTS.md` (`2026-12-18`).
- [x] Add the `de-nightly` desktop nightly workflow and branch layout.
- [x] Clone the beta9 full player from the freeze release (header, hero card,
      lyrics panel with menu and docked/reorderable "Up next" queue panel, plus
      the compact slide-over) and use the beta9 bouncing notes for tracks without
      lyrics in every DE player that renders the shared lyrics view.
- [x] Fall back cleanly when `osascript` fails while styling the macOS DMG.
- [x] Reimplement the Device Sync screen and its engine inside `desktopApp`
      (beta9 `com.piboh.axolotl.sync` protocol, Relay and LAN pairing, QR code,
      Sync volume and Automatic resync), and verify the page and LAN QR in the
      running app on `.ignore/portable-axl`.
- [x] Merge the BitChord backend and `sync` sources into `desktopApp`, rename
      `desktop` to `desktopOld`, and point the workflows, installer and scripts
      at the new paths.
- [x] Track only `version.de.txt` on the DE branch; the workflows fetch
      `version.apk.txt` from `axolotl-music-apk`.
- [x] Drive all three desktop players from one Tipo lettore choice, open the
      artist from the mini and windowed players, and keep queue edits enabled.
- [x] Cut per-frame allocations in `LyricsView` (item `contentType`) and
      `FadingEdge` (`drawWithCache`); probe 1186.2 → 1161.5 ms lyrics and
      161.6 → 156.7 ms library.
- [x] Rebuild Developer options as a five-section tree (Diagnostics, Playback,
      Rendering, Monitor, Advanced), merge the 1.55 logging functions into the
      single `AppLogger` (session folders, live log dialog, ZIP support export),
      and restore the 1.55 performance monitor (overlay, floating window, title
      bar) on top of the existing startup/playback metrics.
- [x] Redesign Device Sync as two Material 3 cards with the 600/840 dp
      breakpoints and a three-state pairing card, keeping every beta9 function.
- [x] Replace the release-page updater with the in-app 1.55-style updater for
      every desktop package and the nightly channel (`nightly.json`, split
      `.part-NNN` reassembly, SHA-256 and size checks, `.part` downloads in
      `~/.axolotlmusic/updates`, progress with speed, open installer).
- [x] Enlarge the desktop/package icons by 30 % from `logos/1/logo.png`, point
      the Windows installer icon at `desktopApp`, and add DE/APK issue templates
      using the existing labels.
- [x] Multi-logo: choose in-app logo N from `logos/N` in Settings → Appearance;
      `DesktopLogo` renders `logos/<N>/logo.svg` with SVG when present and
      `logo.png` as fallback, `gen_icons.py` publishes every folder under
      `desktopApp/src/desktopMain/resources/logos/` with a `logos.txt` manifest,
      and the window, taskbar, tray and shared logo pick up the choice at runtime.
      `logos/1/logo.svg` and `logos/2/logo.svg` ship as vector sources, are copied
      under `desktopApp/src/desktopMain/resources/logos/`, and the switch
      Logo 1 → Logo 2 ran in the portable app without a restart.
- [x] Verify the beta18 changes in the running portable app (760×720 window,
      volume 0.0, paused): artist click in the bottom mini bar and the windowed
      player, windowed player open/pin/title expand, the single *Tipo lettore*
      dropdown, and the queue slide-over below 800 dp.
- [ ] Run the `jetpack-compose-performance` audit and propose a measured
      Compose optimization with `fast-anything` and `DesktopScreensPerfProbeTest`
      (the beta18 pass cut allocations; the full audit stays open).
- [ ] Devices screen: show a paired Android device with its own name instead of
      the generic fallback.
- [ ] Deploy `listen-together-server` as `axolotl-listen-together` on Render and
      point the app at the address it gets (default already expects that name).
- [ ] Run a two-client Listen Together check (create, approve, play, reconnect).
- [ ] Verify the device-sync relay on its Render service after the redeploy.
- [ ] Check the settings cards renderer (`--cards-render-check`) against the new
      options file.

## Android (branch `axolotl-music-apk`)

- [x] Keep the imported app on `axolotl-music-apk` under `android/`, with the
      upstream developer's authorization and the credit in
      `licenses/THIRD_PARTY_NOTICES.md` and the About screen.
- [x] Port the device-sync client and add the `Device Sync` settings page, so a
      phone pairs with the desktop edition.
- [x] Version the APK as the upstream `x.y.z` plus our fourth digit, recorded in
      `version.txt`, with both flavors built together and signed with the
      release keystore.
- [x] Rebuild the settings root on the owner's earlier edition: General,
      Appearance, Privacy and About, with Device Sync one tap from the root.
- [x] Generate the launcher family from the Axolotl Music artwork in all five
      variants, and prove it with `icon_audit.py` and `IconRenderCheckTest`.
- [x] Check the settings and About screens at the render level with
      `SettingsRenderCheckTest`.
- [ ] Verify the launcher family on a device: the family is generated and the
      render check draws its previews, but no phone has installed this build.
- [x] Use the DE method for playback on the APK: BitChord's InnerTubeX +
      NewPipe resolver first (same session cookie), Metrolist's resolver as
      fallback, ExoPlayer/Media3 kept so Device Sync reads the same state.
- [x] Rebuild the v17 player from Convx's `Player_v2`, queue and pages, keeping
      the current BitChord bottom action row, 3-dot menu and lyric animations,
      and integrate the v17 player settings under Appearance -> Player style
      (DIY stickers excluded).
- [x] Restore the BitChord v17 lyrics panel (`V17LyricsPanel`) in the Convx
      player after the clone was reverted, with the old empty-state note.
- [x] Keep the Hero Blend foot blur and fade over every v17 background, add
      Convx Canvas as a source (with the YouTube Music video canvas off by
      default, since Video shows it), add per-source switches and manual
      ordering to the canvas quick settings, brighten the output glyph with volume, switch
      output devices live, draw the music video of video mode in the artwork's
      slot (cropped and faded like the artwork), route music video requests to
      Metrolist's own engine with the zemer WebView token attached to the SABR
      video stream, and download exported files as MP4/AAC through
      `resolveForDownload`.
- [x] Offer both owner logos (`logos/1`, `logos/2`) for the launcher icon and
      the in-app/About logo, leaving the library screen's category artwork alone.
- [x] Give the Convx v17 lyrics page Metrolist's full lyrics view (`LyricsViewWithPosition`),
      with text size, alignment, romanization, AI translation, lyrics menu and offset editor.
- [x] Add the Convx-style wide layout to the v17 player (artwork/queue left pane, fitted
      controls right column, lyrics in the right column, action row under the volume bar).
- [x] Rebuild the Apple mini player from BitChord v1.10.1 Hotfix's `MiniPlayer`
      (40 dp artwork, 32 dp play and 25 dp skip glyphs, swipe to change track).
- [x] Fix nightlies with an unchanged version: compare the installed base APK digest
      and reject only an older nightly version.
- [x] Parse nightly APK names with more than one suffix segment (`-nightly-gms.apk`)
      so the nightly version is read as `x.y.z.w` and not as the tag name `nightly`.
- [x] Compare normalised digests in `checkNightly` so an installed nightly does not
      offer itself when the cached update is reloaded.
- [ ] Carry the peer's volume, repeat mode and shuffle with a device-sync
      snapshot instead of leaving the phone's own.
- [x] Keep active playback alive when the task is cleared for users whose saved
      `stopMusicOnTaskClear` is still `true`, with `PlaybackServiceLifetimeTest`.
- [x] Detect rebuilt releases by APK digest and mark nightly builds with `+<commit>`
      so an outdated APK is offered the update on both channels.
- [ ] Repair the device-sync relay on Render from `render.yaml` and pair a phone
      against it.

## Verification

- [x] `:desktop:test`, `:sync:test` and `:lyricsProvider:test` pass.
- [x] DE `DesktopPreviousTransitionTest` and APK `PlaybackServiceLifetimeTest` pass.
- [ ] Verify DE Previous Track and APK task-clear playback on real devices.
- [x] `fast-anything` baseline measured before any optimization: startup,
      library opening and lyrics rendering.
- [ ] `scripts/verify-release.ps1` on the next Windows installer.

## Branding and settings

- [x] Generate every logo from the root `icon_dark.png`: transparent
      `icon_dark.png`/`icon.png`, trimmed for the README and the site, with the
      in-app copies keeping a safe-zone margin.
- [x] Regenerate the launcher family (five densities, adaptive light/dark/
      monochrome), the desktop `.ico`/`.icns`/tray bitmaps and the site logo and
      favicon from that master.
- [x] Remove the retired brand assets (`logo_vmde.png`, the `_old` icon set).
- [ ] Verify the Android launcher family on a device: the Android Gradle build
      refuses this machine's JDK (`25.0.5+8` is older than the required
      `25.0.5.1`), so the APK was not rebuilt here.
- [ ] Rebuild the Android settings hierarchy from the owner's own earlier
      edition, keeping About untouched: only the Device Sync root row landed in
      this pass.
