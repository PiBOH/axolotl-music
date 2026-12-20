# Axolotl Music, the website

This branch **is** the site published at <https://piboh.github.io/axolotl-music/>. There is no
generator anywhere else: the pages, the stylesheet, the script and the release data all live here,
and a push to this branch is a change to the live site.

It is served as a plain static tree. No bundler, no `npm install`, no build step before the deploy,
and every path is relative, so the same files work from a folder, from a fork or from Pages.

## How a change reaches the live site

There is one workflow, `Publish the site` (`.github/workflows/deploy.yml`). It runs on every push to
`gh-pages` and by hand, and in one job it:

1. rebuilds `data/releases.json` with `scripts/build-manifest.py`, from the Releases API;
2. copies the tree into the Pages artifact and deploys it;
3. commits the refreshed `data/releases.json` back here, so the served file and the branch agree.

It writes here and nowhere else. Nothing in the other branches builds, copies or force-pushes this
tree, so a change committed here stays until someone changes it here.

A `schedule` trigger and release events only fire on a repository's default branch, so the companion
workflow `site-refresh.yml` lives there (`axolotl-music-de`). It asks `deploy.yml` to run on every
release change and once an hour, so the manifest and the live download links follow each release
without a manual step. The pages also read the Releases API directly when `data/releases.json` is
missing or older than 75 minutes, and keep the static HTML if both sources fail.

## What is where

```
index.html             home: hero, the four surfaces, the platform list, release notes, questions
features.html          what the editions do
download.html          every asset of the latest release, with sizes and SHA-256
changelog.html         one page, every release, filterable by month
install.html           step by step per system
errors.html            the error index, read from ERRORS.md in the repository
licenses.html          licences, third-party notices and every credit
terms.html             licence, downloads, third-party services, what the site stores
404.html               not found
assets/style.css       the design system: Material 3 roles, both themes, motion, shapes
assets/app.js          theme, navigation, tabs, the accordion, the release data, the error index
assets/logo.png        the mark
data/releases.json     the manifest: every release, every asset, its size and its SHA-256
scripts/build-manifest.py  rebuilds that manifest; not part of the published tree
```

The version metadata in the manifest comes from `version.apk.txt` and `version.de.txt` on
`axolotl-music-de`, with the latest release tag as a fallback.

Pages include every version, note and download link in the HTML, and the script refreshes them from
`data/releases.json`. A visitor normally reads only that committed file; the GitHub API is called
from the browser only when the file is missing or stale.

## The rules the design follows

- **Colour is a role.** Every value is a `--token` declared once at the top of `style.css`; a literal
  colour further down is a defect, because it works in one theme and breaks in the other.
- **Both themes from the same variables.** Dark is the default, `prefers-color-scheme: light` serves
  a light system with no script, and the switch in the top bar overrides and remembers the choice.
- **No long dashes.** Sentences use commas, colons and parentheses.
- **Relative paths only**, so the tree can be opened from disk.

## Preview it locally

```sh
python3 -m http.server 8000
# then open http://localhost:8000/
```

Serving it rather than opening the files matters: `fetch` of `data/releases.json` needs an origin,
and a `file://` page is refused. Without a server the pages still render, they just keep the
manifest they were published with.

## Adding a page

1. Copy the head, the top bar and the footer of a neighbouring page; keep the stylesheet link and
   the `assets/app.js` script.
2. Add it to the navigation of every page, and to the footer column it belongs to.
3. Commit. `Publish the site` deploys it; there is no registry or build map to update.
