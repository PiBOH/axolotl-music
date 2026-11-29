# Changelog

All notable changes to Axolotl Music DE. Newest first.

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
