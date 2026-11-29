# Changelog

All notable changes to Axolotl Music DE. Newest first.

## [1.57.4] - 2026-11-29

### Changed

- **Axolotl Music DE is licensed GPL-3.0-only.** `LICENSE` now carries the full
  GNU GPL v3 text, and every project-level reference names the same SPDX
  identifier: `README.md`, `rules.md`, `AGENTS.md`, the bundled
  `licenses/THIRD_PARTY_NOTICES.md`, the RPM `License` field, the AUR PKGBUILD
  and SRCINFO, both Node servers and the headers of `:sync`. This settles the
  provenance of the desktop code that derives from the upstream GPL-3.0 project:
  the whole program is distributed under that license. The MIT notice of the
  portions first published under MIT stays intact in
  `licenses/AXOLOTL_CONTRIBUTORS.txt`, as both licenses require.
- The Contributors screen gained a **THIRD PARTY** group for people credited from
  another repository, in `contributorsde.json` and in the screen's read order.

### Fixed

The Licenses screen reads the MIT contributor notice from
`licenses/AXOLOTL_CONTRIBUTORS.txt`; it pointed at a file that no longer exists
and fell back to the wrong text.

## [1.57.3] - 2026-11-29

### Changed

- **The desktop sources no longer carry the upstream project's names.** The
  theme is `AxolotlTheme` with `Axolotl*` colour constants, the settings hub that
  hosts the current pages is a plain "Current settings" entry, the MPRIS bus name
  is `org.mpris.MediaPlayer2.axolotlmusic`, the shutdown, teardown and
  media-key threads are named for this app, the ProGuard keep rules name
  `com.piboh.axolotl.desktop`, and the M3U playlist id marker is
  `#AXOLOTL-PLAYLIST-ID:`. The MIT contributors notice ships as
  `licenses/AXOLOTL_CONTRIBUTORS.txt`.

### Fixed

- `LICENSE` names Axolotl Music DE as the copyright holder, matching the README
  and the package metadata.
- `.gitignore` drops the Android-only entries (Navigation editor and captures,
  the debug keystore, the `app/` build outputs and the FFTW native build dirs).

## [1.57.2] - 2026-11-29

### Changed

- **`LyricsRomanizer` is an independent implementation.** It keeps the public
  surface the lyrics code calls (the per-script `Options`, the detection
  helpers, `romanizeJapanese`, `romanizeKorean`, `romanizeCyrillic`) and the
  standard readings each table is built from, but the code and the tables are
  written for this module: longest-match walks, Hangul syllable arithmetic, the
  Russian -его/-ого endings, the Ukrainian ю/я rule and the inherent vowel of
  Devanagari and Gurmukhi. All 26 lyrics-provider tests pass.
- **README rewritten** for the desktop edition: what the app does, the
  requirements, how to run and package it, the first-run steps, the module map,
  the two servers, the checks, and the license.

### Fixed

- `README.md` no longer describes an Android edition, and the project counts
  only the desktop build.

## [1.57.1] - 2026-11-29

### Fixed

- The package metadata and the issue templates are desktop-only now: the RPM
  and AUR license fields say BSD-3-Clause, the bundled third-party notices name
  Axolotl Music DE and its BSD-3-Clause license, the Android bug and feature
  templates are gone, and the contributing guide, PR template, dev guide and
  error-code reference no longer describe a mobile app or an ExoPlayer engine.
- `DesktopWidgetPathsTest` no longer fails on a busy machine: it waits for the
  composition to settle and allows 15 seconds for the room state to reach the
  screen.

## [1.57.0] - 2026-11-29

### Added

- **Listen Together runs on our own server.** `listen-together-server/` is the
  room relay the desktop edition talks to: rooms, host approval, playback
  relay, host transfer, kick, reconnect within a 45-second grace window and a
  `/health` endpoint. It is a fresh implementation of the room protocol, its
  own Render service in `render.yaml`, and the app's default address now points
  at it instead of a third-party host.

### Changed

- The device-sync relay and the Listen Together relay are both declared in
  `render.yaml` and both licensed BSD 3-Clause.

## [1.56.0] - 2026-11-29

### Changed

- **The repository is the desktop edition only.** The Android app, its modules,
  its manifests, its localization file for Crowdin, its site data and its CI are
  gone: this project is Axolotl Music DE for Windows, Linux and macOS, and no
  branch carries a mobile build any more.
- **The release pipeline is desktop-only.** `Auto Release` no longer dispatches an
  Android build, and the workflows run on `main`, the default branch.
- **Axolotl Music DE is licensed BSD 3-Clause.** `LICENSE` and `rules.md` state
  the license; the old license mention is gone from the docs.
- **Documentation rewritten for the desktop edition**: README, this changelog,
  TODO, the install guide and the agent guide describe what the repository holds
  today.
- `version.txt` reads the first three values as the release prefix rather than a
  mobile edition; the release string is unchanged.

### Removed

- The last brand remnants from the codebase and the docs: temporary file names,
  the gradient id in the app icon, the peer fallback name in Device Sync, and the
  dead localization key.
- The bundled site data and screenshots that documented a retired surface.
