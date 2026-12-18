# TODO

Open work for Axolotl Music DE. `[x]` done, `[~]` in progress, `[ ]` open.

## Repository

- [x] Keep only the desktop edition and the pure-JVM modules it compiles against.
- [x] Point the workflows, the links and the docs at `main`.
- [x] Drop the Android build from `Auto Release` and the APK download paths.
- [x] License the project GPL-3.0-only and update `rules.md`, the notices, the
      packaging metadata and the Node servers.
- [x] Rewrite README, CHANGELOG, the install guide and the agent guide.
- [x] Strip the last upstream-derived names from the desktop sources, the metadata
      and the ignores.
- [ ] Publish the first release of the recreated repository and check the
      installers on all three systems.
- [ ] Fill the THIRD PARTY group in `contributorsde.json` with the people
      credited from other repositories.
- [ ] Rebuild the website on `gh-pages` for the desktop edition.

## Licensing

- [x] Distribute the project under `GPL-3.0-only`; the owner chose this over a
      permission or a rewrite, so the desktop blocks that derive from the
      upstream GPL-3.0 project are covered by the license of the whole program.
      The MIT notice of the portions first published under MIT stays intact in
      `licenses/AXOLOTL_CONTRIBUTORS.txt`.
- [x] Split `version.txt` into `version.apk.txt` and `version.de.txt`, sync the
      APK version and desktop version across both branches, and update every
      reader and workflow.
- [x] Make `Licences_attributions.md` the single licence reference on both
      branches and document the rule in `AGENTS.md`.
- [x] Resolve secret-scanning alert #1 as a false positive and record the date
      in `AGENTS.md` (`2026-12-18`).
- [x] Merge the third-party notices into `Licences_attributions.md` in the
      `THIRD_PARTY_NOTICES.md` format and replicate the canonical file verbatim
      from `axolotl-music-de`.
- [ ] Keep `licenses/THIRD_PARTY_NOTICES.md` and `Licences_attributions.md`
      current whenever a dependency, a font or a bundled binary changes.

## Desktop

- [x] Restore `CHANGELOG.dev.md` and `CHANGELOG.md` as the two-file record and
      generate the short one with `scripts/split_changelog.py`.
- [x] Move Updates to the settings root, hide System behind seven logo taps in
      About, and keep the performance monitor and the developer options in it.
- [x] List the `contributorsde.json` people in `About > Licenses & attribution`.
- [x] Version the desktop edition as `2.0.0-betaN`.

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
      upstream developer's authorization recorded in `android/AXOLOTL.md` and the
      credit in `licenses/THIRD_PARTY_NOTICES.md`.
- [x] Version the APK as the upstream `x.y.z` plus our fourth digit, read from
      value lines 1-3 of `version.txt` (version, code, channel).
- [x] `cd android && ./gradlew :androidApp:assembleDebug` builds a debug APK.
- [x] Package the APK as `com.piboh.axolotl` with the `Axolotl Music` label.
- [x] Build the two signed variants, `gms` (Play Services car descriptor) and
      `foss` (without it), from the `gms`/`foss` flavors.
- [x] Sign with the project's own release keystore, exported to the four
      signing secrets.
- [x] Publish `AxolotlMusic-14.0.1.1-gms.apk` and `-foss.apk` in a GitHub
      release, and teach `axolotlmusic_bot` to post them.
- [x] Build both flavors on demand from CI: `build-apk.yml` on
      `axolotl-music-de` checks this branch out, builds and signs `gms` and
      `foss` together and is called as a job of the release, so an APK-less
      release cannot be published.
- [x] Offer two launcher icons in Settings > Appearance > Theme & colors
      (`Original` from `logo.png` and `New` from `logo2.png`), each with its own
      adaptive icon, monochrome layer, preview and `activity-alias`.
- [x] Show the motion artwork as a fixed canvas with an 800 ms dissolve, and
      replace the canvas settings with the motion-artwork page (use switch,
      source choice, Wi-Fi only).
- [x] Mint the YouTube stream PoTokens through the bundled GPL-3.0
      `zemer-cipher` library and remove the old `:potoken` service.
- [x] Open the platform `PlayerMenu` from the v17 player's three dots, the same
      menu the other players use, instead of the single-song `SongMenu`.
- [ ] Verify on the phone that the icon picker switches the launcher icon and
      that a stream resolves with the zemer-cipher PoTokens.
- [x] Draw the launcher icon family (`Axolotl`, `Night`, `Day`, `Aurora`,
      `Mono`) with `android/scripts/generate_app_icons.py` from the project logo,
      and drop the imported artwork from `res/`.
- [x] Prove every icon the app asks for resolves: `android/scripts/icon_audit.py`
      covers the `R.*`, `@drawable/`, `Res.drawable` and `BuiltinPlaylist`
      references, the five launcher variants and the desktop mark (262 references,
      77 assets, 0 problems), and names the asset and the line when one is hidden.
- [x] Prove the icons paint, not only resolve: `IconRenderCheckTest` renders every
      glyph the settings root, About, Device Sync, the launcher-icon picker and the
      builtin playlist covers use and fails on a blank cell. It caught the
      `ic_launcher_mark_ink.xml` wrapper `painterResource` cannot load, which now
      ships as a per-density raster.
- [x] Draw the same family for the iOS alternate-icon catalog and the Android
      TV banner, and regenerate the Flatpak icons, the gradient sources and the
      JVM desktop module's `.ico`/`.icns` from the same master.
- [x] Android About: Axolotl's own links first (developer, site, source, community),
      the upstream credits and donations behind *Where Axolotl is built on*.
- [x] Port the device-sync client to `android/shared` (`devicesync/`) and add the
      `Device Sync` page in *Integrations*: pairing code, join, push/pull of the
      playback and unpair, against `wss://axolotl-device-sync.onrender.com`.
- [x] Apply an incoming peer snapshot to the phone: `DeviceSyncApplyPolicy`
      (last-write-wins, effective position, seek threshold) and
      `AndroidDeviceSyncRuntime`, which installs it at the app shell. The seek
      lands only on the track the snapshot names, so a peer without a queue
      cannot move the phone's current song.
- [x] Audit the Android settings registry against the code that consumes it:
      `android/scripts/settings_audit.py` and the generated
      `android/SETTINGS-AUDIT.md` (207 preferences, 0 without a consumer, every
      page reachable, no duplicate row exposed).
- [x] Prove the Settings and About surfaces at the render level:
      `SettingsRenderCheckTest` composes the root, the categories and the About
      screen, checks every row's icon gutter for ink and opens *Where Axolotl is
      built on* (Axolotl links first, the upstream creators and donations
      behind it).
- [x] Open a category on its sections: `SettingsPageList` draws the page's own
      sections as a sub-menu and the section's rows behind it, with Back
      returning to the menu first; the test opens each section of every registry
      category and reaches every host page.
- [x] Scan for credentials before a push: `scripts/secret_scan.py` reads the
      tracked files and exits 1 on a key, token or webhook.
- [x] Push the phone's playback automatically while it plays (paused, no
      echo), so the desktop follows without pressing *Send my playback*:
      `AndroidDeviceSyncRuntime` watches the track, the play state and the
      loading flag and publishes the whole session one second after a change,
      only while paired, with the real queue and index.
- [x] Prove Device Sync's receive half: `DeviceSyncApplier` over a
      `DeviceSyncSink` port and `DeviceSyncApplierTest` (queue, index, exact
      `userSeek`, an older `updatedAt` ignored, nothing plays while resolving,
      the echo of our own push dropped).
- [x] Rebuild the Apple Music v17 player to its measured geometry: full-bleed
      artwork, one single-line title with the star, a 7 dp scrubber with a drag
      preview, the 53/74/53 dp transport, the 48 dp utility row, the lyrics and
      the queue as modes of the same sheet, the platform player menu and the
      device panel over the real cast state. Verified on a phone.
- [x] Bind the v17 volume bar to Android's media stream: `deviceVolume` /
      `setDeviceVolume` on `PlayerSession` and `PlaybackController`, implemented
      by `PlayerConnection` over `AudioManager.STREAM_MUSIC` with a
      `ContentObserver`, so the 6 dp bar and the hardware volume keys are one
      value; the player-gain path stays for desktop and iOS.
- [x] Make the v17 player fetch its own lyrics, so the inline line is not empty
      until the lyrics page has been opened.
- [x] Match the v17 rhythm to the reference's measured ruler (seek 484, times
      499.5, transport 570, volume 644, utility 687, output 734 dp).
- [x] Make the bottom row the phone's real output (`audioOutputName` from
      `AudioManager`'s devices, tapped into the output sheet) instead of a fixed
      label.
- [x] Re-measure the v17 player on vivi music's Apple player and apply it:
      32 dp margin, 7 dp seek and volume bars with a 13 dp round knob on the
      volume, 50 dp star/overflow discs at a 10 % fill ending 10 dp from the
      edge, the transport 92 dp between centres (41 x 27 arrows, a 31 x 38 play
      mark out of a 74 dp box).
- [x] Draw the utility row the reference's way: the output device in the middle
      and the only white one with its name under it, the lyrics and the queue
      grey, and no output pill below it.
- [x] Give the v17 player its own seek style, stored apart from the other
      players' (`applePlayerSliderStyle`), offering only *Slim* and *Slim with
      buffer*, with the buffered run drawn from the session's `bufferedPosition`.
- [x] Fold the rows the v17 player cannot use — video playback, its quality, the
      audio/video picker, *Thumbnail*, *Rounded rectangle play button* and the
      slider thickness — behind a `visible` flag the page list animates shut.
- [x] Draw the v17 player's own marks instead of Material Symbols: the lyrics
      bubble with its two quotation marks, the three-row queue list and an
      output glyph that follows the route (phone, headset, speaker, cast), plus
      the 24/15 sp title pair with the discs centred on it, the play/pause
      spring and the skip arrows whose tips overlap.
- [x] Redraw the v17 queue from scratch on the BitChord model: `V17Queue`
      replaces the shared `QueueScreen` in the v17 player, with shuffle, repeat,
      the sleep timer and the queue lock as four pills, a row's artwork as its
      drag handle, the overflow as a named menu, and Convx's measurements (58.5
      dp rows, 44 dp thumbs, 68 x 31 dp pills) taken off the phone.
- [x] Give the v17 player the three references' own surfaces: vivi music's
      full-bleed blurred backdrop, Convx's bar-less `◀◀`/`▶▶` skip marks and its
      measurements, and BitChord's filled triangle and pause bars, note and
      chevron on the inline lyric line, and the filled action that marks the open
      page. The queue's rows carry Convx's star beside the overflow dots.
- [x] Put vivi music's Apple Music background under the v17 player: the sleeve
      twice, hard-blurred at full bleed and clear over the top 65 %, dissolved by
      its own four-stop gradient; and its quality badge, the hairline pill under
      the scrubber with the quality the player is set to. The queue and the lyrics
      read on a dark scrim, and the output mark follows the route the phone
      reports — phone, headphones or Bluetooth, as BitChord's output sheet does.
- [x] Read BitChord for the lyrics page, the queue and the action row, and
      rebuild all three: the lyrics at 30 sp extra bold with the six-row alpha and
      blur falloff around the line at the playhead and half a viewport of padding
      above and below it, the queue leading with the word *Queue* and the modes as
      discs under it, and the row at 44 dp targets and a 26 dp mark with the
      output in a 64 dp capsule. The Bluetooth rune and the phone are BitChord's
      own Material geometry; vivi music's quality badge is gone.
- [x] Draw the settings switches with Material 3's own `Switch`; delete the
      imported iOS capsule (`IosSwitch.kt`).
- [x] Publish nightlies: `.github/workflows/apk-nightly.yml` replaces the
      `apk-nightly` branch every 24 hours with both signed APKs and
      `nightly.json`, and `PiBOH/axolotlmusicnightly_bot` posts them every 24
      hours and on demand.
- [x] Point the nightly update check at the `apk-nightly` branch: read its
      `nightly.json` (version, code, commit, both APKs with size and SHA-256) and
      download from the branch instead of looking for a `nightly` release tag.
- [x] Rebase the imported tree on Metrolist v14.1.0 and keep only the v17 player,
      its Apple Music settings and the About screen; device sync stays. Version
      14.1.0.1, code 155021 (the code never goes down, so it follows 155020
      instead of upstream's own counter).
- [x] Remove `android/desktopApp` from this branch: the desktop edition moved
      to the desktop branch, so the module, its installers and its packaging
      scripts are not carried here any more.
- [x] Reset Home, Search and Library to Metrolist 14.1.0 with nothing of ours
      drawn over them: upstream's five collection covers and upstream's
      navigation bar replaced the gradient tiles and the liquid-glass pill.
- [ ] Bring the taskbar-progress row back where its consumer lives, the desktop
      edition's own tree.
- [ ] Translate the 14.1.0 strings upstream added into the six languages the
      app carries; the new keys currently fall back to English.
- [ ] Align the mini player's skip glyphs with the player's filled double arrows.
- [ ] Carry the peer's volume, repeat mode and shuffle with the snapshot
      instead of leaving the phone's own.

## Verification

- [x] `:desktop:test`, `:sync:test` and `:lyricsProvider:test` pass.
- [ ] `scripts/verify-release.ps1` on the next Windows installer.

## Branding and settings

- [x] Generate every logo from the root `icon_dark.png`: transparent
      `icon_dark.png`/`icon.png`, trimmed for the README and the site, with the
      in-app copies keeping a safe-zone margin.
- [x] Regenerate the launcher family (five densities, adaptive light/dark/
      monochrome), the desktop `.ico`/`.icns`/tray bitmaps and the site logo and
      favicon from that master.
- [x] Remove the retired brand assets (`logo_vmde.png`, the `_old` icon set).
- [x] Unlock the Android Gradle build on this machine: both gates now parse
      `java.runtime.version` into feature/update/build and require Java 25,
      update 5, build 1, so `25.0.5+8` passes instead of being read as
      `25.0.5.1`. `./gradlew help`, `:androidApp:compileFossDebugKotlin` and
      `:androidApp:testFossDebugUnitTest` run here.
- [ ] Verify the launcher family on a device: the family is generated and the
      render check draws its previews, but no phone has installed this build.
- [x] Rebuild the Android settings root from the owner's own earlier edition:
      General / Appearance / Privacy / About, Device Sync one tap from the root
      in Appearance, every category keeping its sections, About untouched apart
      from its Telegram community link.
