# TODO

Open work for Axolotl Music DE. `[x]` done, `[~]` in progress, `[ ]` open.

## Repository

- [x] Keep only the desktop edition and the pure-JVM modules it compiles against.
- [x] Point the workflows, the links and the docs at `main`.
- [x] Drop the Android build from `Auto Release` and the APK download paths.
- [x] License the project BSD 3-Clause and update `rules.md`.
- [x] Rewrite README, CHANGELOG, the install guide and the agent guide.
- [x] Strip the last upstream-derived names from the desktop sources, the metadata
      and the ignores.
- [ ] Publish the first release of the recreated repository and check the
      installers on all three systems.
- [ ] Rebuild the website on `gh-pages` for the desktop edition.

## Licensing

- [ ] Settle the GPL-3.0 provenance of the desktop blocks that derive from
      PixelPlayerOSS. The owner chooses one: written permission from the authors,
      an independent rewrite of those blocks, or distributing under GPL-3.0.

## Desktop

- [ ] Devices screen: show a paired Android device with its own name instead of
      the generic fallback.
- [ ] Deploy `listen-together-server` as `axolotl-listen-together` on Render and
      point the app at the address it gets (default already expects that name).
- [ ] Run a two-client Listen Together check (create, approve, play, reconnect).
- [ ] Verify the device-sync relay on its Render service after the redeploy.
- [ ] Check the settings cards renderer (`--cards-render-check`) against the new
      options file.

## Verification

- [x] `:desktop:test`, `:sync:test` and `:lyricsProvider:test` pass.
- [ ] `scripts/verify-release.ps1` on the next Windows installer.
