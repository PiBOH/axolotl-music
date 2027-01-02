# Axolotl Music - nightly APK builds

This branch is a **build artifact**, not source code. The `Nightly APK`
workflow generates it from `axolotl-music-apk` on every non-documentation
change and every three hours, and replaces the branch whole on each run.

- `nightly.json` - version, version code, channel, source commit, build time,
  and the size and SHA-256 of both signed APKs below.
- `AxolotlMusic-<version>-nightly-gms.apk` - the GMS flavor.
- `AxolotlMusic-<version>-nightly-foss.apk` - the FOSS flavor.

Install the APK that matches the device, or let the app's nightly update
check read `nightly.json` from this branch and verify the SHA-256.

Do not edit this branch by hand. Change the workflow on `axolotl-music-apk`.
