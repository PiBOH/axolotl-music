# Axolotl Music DE - nightly builds

This branch is a **build artifact**, not source code. The `Nightly Desktop`
workflow generates it from `axolotl-music-de` on every non-documentation
change and every three hours, and replaces the branch whole on each run.

- `nightly.json` - version, DE version and code, channel, source commit, build
  time, and the size and SHA-256 of every artifact below.
- `AxolotlMusic-<version>-...` - Windows, Linux and macOS packages built from
  that commit. Assets larger than 90 MiB are split into `.part-NNN` chunks;
  `splitFrom` in `nightly.json` names the original package.

The desktop in-app updater (`Settings > Updates > Nightly builds`) reads
`nightly.json` from this branch and verifies every downloaded asset against
its SHA-256 before installing it.

Do not edit this branch by hand. Change the workflow on `axolotl-music-de`.
