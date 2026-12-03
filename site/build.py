#!/usr/bin/env python3
"""Builds the Axolotl Music website from the repository itself.

Every fact on the site comes from a file in this repository or from the latest
published GitHub release: `version.txt` for the two editions, `CHANGELOG.md`
and `CHANGELOG.dev.md` for the release notes, `INSTALL-GUIDE.md` for the
install steps, `README.md` for the feature list, `contributorsde.json` for the
attribution list and the Releases API for the assets, their sizes and their
SHA-256 digests. Nothing on the site is typed in by hand, so a release that
bumps `version.txt` updates the site on its own.

    python3 site/build.py --out _site

The release data is read through `gh api` when the GitHub CLI is available, or
with `GITHUB_TOKEN`/`GH_TOKEN` over HTTPS on a runner. `--release-json` takes a
saved API response instead, which is what a build without a network uses.
"""
from __future__ import annotations

import argparse
import html
import json
import os
import re
import shutil
import subprocess
import sys
import urllib.request
from datetime import datetime
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SITE = ROOT / "site"

EDITION = "Axolotl Music DE"
REPO_URL = "https://github.com/{repo}"
DEFAULT_REPO = "PiBOH/axolotl-music"


# --------------------------------------------------------------------------- #
# Repository data
# --------------------------------------------------------------------------- #
def read_text(path: Path) -> str:
    return path.read_text(encoding="utf-8", errors="replace").replace("\r\n", "\n")


def read_versions() -> dict:
    """Lines 1-6 of version.txt: the APK first, then the desktop edition."""
    values = [
        line.strip()
        for line in read_text(ROOT / "version.txt").splitlines()
        if line.strip() and not line.lstrip().startswith("#")
    ]
    if len(values) < 6:
        raise SystemExit("version.txt must hold six values (see AGENTS.md)")
    return {
        "apk_version": values[0],
        "apk_code": values[1],
        "apk_channel": values[2],
        "de_version": values[3],
        "de_code": values[4],
        "de_channel": values[5],
        "release": f"{values[0]}_DE-{values[3]}-{values[5]}",
    }


def fetch_release(repo: str, release_json: str | None, limit: int = 6) -> dict:
    """The published releases, newest first, with assets and digests."""
    if release_json:
        data = json.loads(Path(release_json).read_text(encoding="utf-8"))
        return {"releases": data if isinstance(data, list) else [data], "source": release_json}

    api = f"repos/{repo}/releases?per_page={limit}"
    token = os.environ.get("GITHUB_TOKEN") or os.environ.get("GH_TOKEN")
    text = None
    if token:
        request = urllib.request.Request(
            f"https://api.github.com/{api}",
            headers={
                "Authorization": f"Bearer {token}",
                "Accept": "application/vnd.github+json",
                "User-Agent": "axolotl-site",
            },
        )
        with urllib.request.urlopen(request, timeout=30) as response:
            text = response.read().decode("utf-8")
        source = "api.github.com"
    else:
        try:
            text = subprocess.run(
                ["gh", "api", api], capture_output=True, text=True, check=True
            ).stdout
            source = "gh api"
        except (OSError, subprocess.CalledProcessError):
            text = None
            source = "none"
    if text is None:
        return {"releases": [], "source": source}
    return {"releases": json.loads(text), "source": source}


def normalise_asset(asset: dict) -> dict:
    digest = (asset.get("digest") or "").replace("sha256:", "")
    return {
        "name": asset.get("name", ""),
        "size": asset.get("size", 0),
        "sha256": digest,
        "url": asset.get("browser_download_url", ""),
        "downloads": asset.get("download_count", 0),
    }


PLATFORM_LABELS = [
    (r"^AxolotlMusic-.*-setup\.exe$", "Windows", "Installer (Inno Setup)"),
    (r"^AxolotlMusic-.*\.msi$", "Windows", "MSI package"),
    (r"^AxolotlMusic-.*-arm64\.dmg$", "macOS", "Apple silicon"),
    (r"^AxolotlMusic-.*-x64\.dmg$", "macOS", "Intel"),
    (r"^AxolotlMusic-.*-arm64\.pkg$", "macOS", "Apple silicon (pkg)"),
    (r"^AxolotlMusic-.*-x64\.pkg$", "macOS", "Intel (pkg)"),
    (r"^AxolotlMusic-.*\.AppImage$", "Linux", "AppImage"),
    (r"^AxolotlMusic-.*\.deb$", "Linux", "Debian/Ubuntu"),
    (r"^AxolotlMusic-.*\.rpm$", "Linux", "Fedora/RHEL"),
    (r"^AxolotlMusic-.*-AUR\.tar\.gz$", "Linux", "Arch (AUR)"),
    (r"^AxolotlMusic-.*-gms\.apk$", "Android", "GMS build"),
    (r"^AxolotlMusic-.*-foss\.apk$", "Android", "FOSS build"),
]


def describe_asset(name: str) -> tuple[str, str]:
    for pattern, platform, label in PLATFORM_LABELS:
        if re.match(pattern, name):
            return platform, label
    return "Other", "Release file"


def human_size(size: int) -> str:
    value = float(size)
    for unit in ("B", "KB", "MB", "GB"):
        if value < 1024 or unit == "GB":
            return f"{value:.0f} {unit}" if unit == "B" else f"{value:.1f} {unit}"
        value /= 1024
    return f"{size} B"


def release_view(release: dict) -> dict:
    assets = [normalise_asset(a) for a in release.get("assets", [])]
    groups: dict[str, list] = {}
    for asset in assets:
        platform, label = describe_asset(asset["name"])
        asset["platform"] = platform
        asset["label"] = label
        groups.setdefault(platform, []).append(asset)
    order = ["Windows", "macOS", "Linux", "Android", "Other"]
    published = release.get("published_at") or release.get("created_at") or ""
    return {
        "tag": release.get("tag_name", ""),
        "name": release.get("name", ""),
        "prerelease": bool(release.get("prerelease")),
        "published": published,
        "published_date": published[:10],
        "url": release.get("html_url", ""),
        "body": release.get("body", "") or "",
        "assets": assets,
        "groups": [(p, groups[p]) for p in order if groups.get(p)],
        "apk": [a for a in assets if a["name"].endswith(".apk")],
    }


def read_features() -> list[dict]:
    """The README's feature table: `### heading` plus the bullets under it."""
    text = read_text(ROOT / "README.md")
    start = text.find("## Features")
    if start < 0:
        return []
    end = text.find("\n## ", start + 5)
    block = text[start : end if end > 0 else len(text)]
    features = []
    for chunk in re.split(r"\n### ", block)[1:]:
        lines = chunk.splitlines()
        title = lines[0].strip()
        bullets = [
            re.sub(r"^[-*]\s+", "", line).strip()
            for line in lines[1:]
            if re.match(r"^\s*[-*]\s+", line)
        ]
        title = re.sub(r"^[^\w]+\s*", "", title)
        if title and bullets:
            features.append({"title": title, "bullets": bullets})
    return features


# --------------------------------------------------------------------------- #
# Markdown (the subset these documents use)
# --------------------------------------------------------------------------- #
INLINE_CODE = re.compile(r"`([^`]+)`")
BOLD = re.compile(r"\*\*([^*]+)\*\*")
ITALIC = re.compile(r"(?<![\*\w])\*([^*\n]+)\*(?!\*)")
LINK = re.compile(r"\[([^\]]+)\]\(([^)\s]+)\)")


def inline(text: str) -> str:
    stash: list[str] = []

    def keep(fragment: str) -> str:
        stash.append(fragment)
        return f"\x00{len(stash) - 1}\x00"

    text = INLINE_CODE.sub(lambda m: keep(f"<code>{html.escape(m.group(1))}</code>"), text)
    text = html.escape(text, quote=False)
    text = LINK.sub(
        lambda m: keep(
            f'<a href="{html.escape(m.group(2), quote=True)}">{m.group(1)}</a>'
        ),
        text,
    )
    text = BOLD.sub(r"<strong>\1</strong>", text)
    text = ITALIC.sub(r"<em>\1</em>", text)
    for index, fragment in enumerate(stash):
        text = text.replace(f"\x00{index}\x00", fragment)
    return text


def render_markdown(text: str, *, heading_anchor: bool = False) -> str:
    """Headings, paragraphs, lists, tables, quotes, fenced code and rules."""
    lines = text.split("\n")
    out: list[str] = []
    paragraph: list[str] = []
    list_stack: list[str] = []
    in_code = False
    code: list[str] = []
    table: list[list[str]] = []
    anchor_ids: set[str] = set()

    def slug(value: str) -> str:
        base = re.sub(r"[^a-z0-9]+", "-", value.lower()).strip("-") or "section"
        candidate, n = base, 2
        while candidate in anchor_ids:
            candidate = f"{base}-{n}"
            n += 1
        anchor_ids.add(candidate)
        return candidate

    def flush_paragraph() -> None:
        if paragraph:
            out.append(f"<p>{inline(' '.join(paragraph))}</p>")
            paragraph.clear()

    def flush_list() -> None:
        while list_stack:
            out.append(f"</{list_stack.pop()}>")

    def flush_table() -> None:
        if not table:
            return
        head, *rows = table
        cells = "".join(f"<th>{inline(c)}</th>" for c in head)
        body = "".join(
            "<tr>" + "".join(f"<td>{inline(c)}</td>" for c in row) + "</tr>" for row in rows
        )
        out.append(f"<div class=\"table-wrap\"><table><thead><tr>{cells}</tr></thead><tbody>{body}</tbody></table></div>")
        table.clear()

    for raw in lines:
        line = raw.rstrip()
        stripped = line.strip()

        if stripped.startswith("```"):
            flush_paragraph()
            flush_list()
            flush_table()
            if in_code:
                out.append("<pre><code>" + html.escape("\n".join(code)) + "</code></pre>")
                code.clear()
                in_code = False
            else:
                in_code = True
            continue
        if in_code:
            code.append(raw)
            continue

        if re.match(r"^\|.*\|$", stripped):
            flush_paragraph()
            flush_list()
            if re.match(r"^\|[\s:|-]+\|$", stripped):
                continue
            table.append([c.strip() for c in stripped.strip("|").split("|")])
            continue
        flush_table()

        if not stripped:
            flush_paragraph()
            flush_list()
            continue

        heading = re.match(r"^(#{1,6})\s+(.*)$", stripped)
        if heading:
            flush_paragraph()
            flush_list()
            level = len(heading.group(1))
            title = heading.group(2).strip()
            ident = slug(re.sub(r"[^\w\s-]", "", title))
            label = inline(title)
            attribute = f' id="{ident}"' if heading_anchor else ""
            out.append(f"<h{min(level + 1, 6)}{attribute}>{label}</h{min(level + 1, 6)}>")
            continue

        if re.match(r"^(---|\*\*\*|___)$", stripped):
            flush_paragraph()
            flush_list()
            out.append("<hr>")
            continue

        if stripped.startswith(">"):
            flush_paragraph()
            flush_list()
            out.append(f"<blockquote>{inline(stripped.lstrip('> ').strip())}</blockquote>")
            continue

        item = re.match(r"^(\s*)([-*+]|\d+\.)\s+(.*)$", line)
        if item:
            flush_paragraph()
            indent = len(item.group(1))
            kind = "ul" if item.group(2) in "-*+" else "ol"
            if not list_stack:
                list_stack.append(kind)
                out.append(f"<{kind}>")
            elif indent >= 2 and list_stack[-1] == kind:
                out.append("</li><li class=\"nested\">")
                out.append(inline(item.group(3)))
                continue
            out.append(f"<li>{inline(item.group(3))}</li>")
            continue

        if stripped.startswith("<"):
            flush_paragraph()
            flush_list()
            out.append(line)
            continue

        paragraph.append(stripped)

    if in_code:
        out.append("<pre><code>" + html.escape("\n".join(code)) + "</code></pre>")
    flush_paragraph()
    flush_list()
    flush_table()
    return "\n".join(out)


def period_label(date: str) -> str:
    try:
        return datetime.strptime(date[:10], "%Y-%m-%d").strftime("%B %Y")
    except ValueError:
        return "Earlier releases"


def changelog_sections(path: Path) -> list[dict]:
    """`## [version] - date` blocks of a changelog file."""
    text = read_text(path)
    parts = re.split(r"\n(?=## \[)", text)
    sections = []
    for part in parts:
        match = re.match(r"## \[([^\]]+)\]\s*(?:-\s*(\S+))?", part)
        if not match:
            continue
        sections.append(
            {
                "version": match.group(1),
                "date": match.group(2) or "",
                "body": part[match.end() :].strip("\n"),
            }
        )
    return sections


# --------------------------------------------------------------------------- #
# Pages
# --------------------------------------------------------------------------- #
NAV = [
    ("index.html", "Home"),
    ("features.html", "Features"),
    ("download.html", "Download"),
    ("changelog.html", "Changelog"),
    ("install.html", "Install"),
    ("licenses.html", "Licenses"),
    ("terms.html", "Terms"),
]


# A local src/href the build must resolve inside the written tree.
LOCAL_REF = re.compile(r'(?:src|href)="([^"]+)"')


def layout(*, title: str, description: str, page: str, body: str, meta: dict, repo: str) -> str:
    repo_url = REPO_URL.format(repo=repo)
    nav = "".join(
        f'<a href="{href}"{" aria-current=\"page\"" if href == page else ""}>{label}</a>'
        for href, label in NAV
    )
    return f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{html.escape(title)}</title>
<meta name="description" content="{html.escape(description)}">
<meta property="og:title" content="{html.escape(title)}">
<meta property="og:description" content="{html.escape(description)}">
<meta property="og:type" content="website">
<meta property="og:image" content="https://piboh.github.io/axolotl-music/assets/logo.png">
<meta property="og:image:alt" content="Axolotl Music">
<meta name="twitter:card" content="summary">
<meta name="twitter:image" content="https://piboh.github.io/axolotl-music/assets/logo.png">
<link rel="icon" href="favicon.ico" sizes="any">
<link rel="icon" type="image/png" href="assets/logo.png">
<link rel="stylesheet" href="assets/style.css">
</head>
<body>
<a class="skip" href="#main">Skip to content</a>
<header class="topbar">
  <div class="topbar-inner">
    <a class="brand" href="index.html">
      <img src="assets/logo.png" alt="" width="32" height="32">
      <span>Axolotl Music</span>
    </a>
    <input type="checkbox" id="nav-toggle" class="nav-toggle" aria-label="Open the menu">
    <label for="nav-toggle" class="nav-button" aria-hidden="true"><span></span><span></span><span></span></label>
    <nav class="nav">{nav}</nav>
    <button class="button ghost small theme-toggle" type="button" data-theme-toggle
            aria-label="Switch between the light and the dark theme">Theme</button>
    <a class="button ghost small" href="{repo_url}" rel="noopener">Source</a>
  </div>
</header>
<main id="main">
{body}
</main>
<footer class="footer">
  <div class="footer-inner">
    <div>
      <p class="footer-title">Axolotl Music</p>
      <p class="muted">Desktop {html.escape(meta["de_version"])}-{html.escape(meta["de_channel"])} ·
      Android {html.escape(meta["apk_version"])} ({html.escape(meta["apk_channel"])}) ·
      GPL-3.0-only</p>
    </div>
    <div class="footer-links">
      <a href="https://github.com/PiBOH" rel="noopener">Developer PiBOH</a>
      <a href="{repo_url}" rel="noopener">GitHub</a>
      <a href="{repo_url}/releases" rel="noopener">Releases</a>
      <a href="{repo_url}/discussions" rel="noopener">Community</a>
      <a href="https://piboh.github.io/axolotl-music/" rel="noopener">Website</a>
      <a href="https://buymeacoffee.com/mostafaalagamy" rel="noopener">Support the upstream authors</a>
      <a href="licenses.html">Licenses</a>
      <a href="terms.html">Terms</a>
    </div>
  </div>
  <p class="footer-note">Unofficial project. Not affiliated with YouTube, Google or any service it can connect to.
  Built from this repository's own <code>version.txt</code>, changelogs and the latest release.</p>
</footer>
<script src="assets/app.js" defer></script>
</body>
</html>
"""


def page_home(meta, latest, sections, features, repo) -> str:
    repo_url = REPO_URL.format(repo=repo)
    cards = ""
    for feature in features[:4]:
        items = "".join(f"<li>{inline(b)}</li>" for b in feature["bullets"][:3])
        cards += f'<article class="card"><h3>{inline(feature["title"])}</h3><ul>{items}</ul></article>'
    downloads = ""
    # The release also carries notices, logs and the sums file: the front page
    # shows the platforms only, the download page lists everything.
    for platform, assets in (g for g in latest["groups"] if g[0] != "Other"):
        primary = assets[0]
        downloads += f"""<a class="download-card" href="{html.escape(primary["url"])}" rel="noopener">
      <span class="download-platform">{html.escape(platform)}</span>
      <span class="download-label">{html.escape(primary["label"])}</span>
      <span class="download-size">{human_size(primary["size"])}</span>
    </a>"""
    # The showcase is interactive without a framework: one tab per README block,
    # switched by the stylesheet and a dozen lines of script.
    tabs = ""
    panels = ""
    for index, feature in enumerate(features[:5]):
        tabs += (
            f'<button role="tab" type="button" class="showcase-tab" data-showcase-tab="{index}"'
            f' aria-selected="{"true" if index == 0 else "false"}">{inline(feature["title"])}</button>'
        )
        bullets = "".join(f"<li>{inline(b)}</li>" for b in feature["bullets"][:4])
        panels += (
            f'<div role="tabpanel" class="showcase-panel" data-showcase-panel="{index}"'
            f'{"" if index == 0 else " hidden"}>'
            f'<h3>{inline(feature["title"])}</h3><ul>{bullets}</ul></div>'
        )
    showcase = f"""
<section class="section">
  <header class="section-head">
    <h2>Showcase</h2>
    <p>One tab per block of the README, rendered from the repository itself.</p>
  </header>
  <div class="showcase">
    <div class="showcase-tabs" role="tablist" aria-label="Showcase">{tabs}</div>
    <div class="showcase-panels">{panels}</div>
  </div>
</section>
"""

    notes = sections[0] if sections else None
    notes_html = render_markdown(notes["body"])[:4000] if notes else "<p>No changelog yet.</p>"
    return f"""
<section class="hero">
  <div class="hero-glow" aria-hidden="true"></div>
  <div class="hero-inner">
    <img class="hero-logo" src="assets/logo.png" alt="Axolotl Music" width="128" height="128">
    <p class="eyebrow">Desktop edition · Android edition</p>
    <h1>One library.<br>Every device in step.</h1>
    <p class="lede">A desktop music player that keeps your library and your devices in step: local files,
    YouTube Music, Jellyfin, Navidrome and Subsonic in one Material 3 window, for Windows, Linux and macOS,
    with an Android build that carries the same name.</p>
    <div class="cta">
      <a class="button" href="download.html">Download {html.escape(latest["tag"] or meta["release"])}</a>
      <a class="button ghost" href="features.html">See what it does</a>
    </div>
    <div class="chips">
      <span class="chip">Desktop <b>{html.escape(meta["de_version"])}-{html.escape(meta["de_channel"])}</b></span>
      <span class="chip">Android <b>{html.escape(meta["apk_version"])}</b> · code {html.escape(meta["apk_code"])}</span>
      <span class="chip">GPL-3.0-only</span>
    </div>
  </div>
</section>

<section class="section">
  <div class="stats">
    <div class="stat"><span class="stat-value">{html.escape(latest["tag"] or "—")}</span><span class="stat-label">Latest release</span></div>
    <div class="stat"><span class="stat-value">{len(latest["assets"])}</span><span class="stat-label">Files in the release</span></div>
    <div class="stat"><span class="stat-value">{len(latest["apk"])}</span><span class="stat-label">Android builds (GMS + FOSS)</span></div>
    <div class="stat"><span class="stat-value">{html.escape(latest["published_date"] or "—")}</span><span class="stat-label">Published</span></div>
  </div>
</section>

<section class="section">
  <header class="section-head">
    <h2>Everything, in one place</h2>
    <p>Four of the things the app is built around. The <a href="features.html">features page</a> has the rest.</p>
  </header>
  <div class="grid four">{cards}</div>
</section>
{showcase}

<section class="section">
  <header class="section-head">
    <h2>Download</h2>
    <p>Every file is attached to the release itself, with its SHA-256 in <code>SHA256SUMS</code>.</p>
  </header>
  <div class="grid three">{downloads}</div>
  <p class="section-foot"><a class="button ghost" href="download.html">All files and checksums</a></p>
</section>

<section class="section">
  <header class="section-head">
    <h2>What changed</h2>
    <p>Release notes come from <code>CHANGELOG.md</code>; the full record is on the <a href="changelog.html">changelog page</a>.</p>
  </header>
  <div class="card prose">{notes_html}</div>
</section>

<section class="section">
  <div class="card callout">
    <h2>Built on your computer</h2>
    <p>One JSON store, no database server, no account on our side and no telemetry. The source is on
    <a href="{repo_url}" rel="noopener">GitHub</a>, the license is GPL-3.0-only, and every credit lives in
    <a href="licenses.html">Licenses &amp; attribution</a>.</p>
  </div>
</section>
"""


def page_download(meta, latest, repo) -> str:
    rows = ""
    for platform, assets in latest["groups"]:
        for asset in assets:
            sha = asset["sha256"] or "—"
            rows += f"""<tr>
        <td><span class="platform-tag">{html.escape(platform)}</span></td>
        <td><a href="{html.escape(asset["url"])}" rel="noopener">{html.escape(asset["name"])}</a>
          <span class="muted small">{html.escape(asset["label"])}</span></td>
        <td class="num">{human_size(asset["size"])}</td>
        <td class="sha"><code>{html.escape(sha)}</code></td>
      </tr>"""
    groups = ""
    for platform, assets in latest["groups"]:
        items = "".join(
            f'<li><a href="{html.escape(a["url"])}" rel="noopener">{html.escape(a["name"])}</a> '
            f'<span class="muted small">{human_size(a["size"])}</span></li>'
            for a in assets
        )
        groups += f'<article class="card"><h3>{html.escape(platform)}</h3><ul class="clean">{items}</ul></article>'
    sums = "\n".join(f'{a["sha256"]}  {a["name"]}' for a in latest["assets"] if a["sha256"])
    return f"""
<section class="section first">
  <header class="section-head">
    <p class="eyebrow">Latest release</p>
    <h1>{html.escape(latest["name"] or latest["tag"] or meta["release"])}</h1>
    <p>Published {html.escape(latest["published_date"] or "—")} ·
      <a href="{html.escape(latest["url"])}" rel="noopener">on GitHub</a> ·
      Desktop <b>{html.escape(meta["de_version"])}-{html.escape(meta["de_channel"])}</b> ·
      Android <b>{html.escape(meta["apk_version"])}</b> ({html.escape(meta["apk_channel"])})</p>
  </header>
  <div class="grid three">{groups}</div>
  <p class="muted small">Sizes and SHA-256 values are read from the release at build time.
  The desktop edition is versioned from <code>version.txt</code> line 4-6, the Android build from lines 1-3.</p>
</section>

<section class="section">
  <header class="section-head"><h2>All files</h2></header>
  <div class="table-wrap">
    <table>
      <thead><tr><th>Platform</th><th>File</th><th class="num">Size</th><th>SHA-256</th></tr></thead>
      <tbody>{rows}</tbody>
    </table>
  </div>
</section>

<section class="section">
  <header class="section-head"><h2>Verify a download</h2></header>
  <div class="card">
    <p>Every release carries a <code>SHA256SUMS</code> file with one line per asset:</p>
    <pre><code>{html.escape(sums)}</code></pre>
    <p class="muted">Windows: <code>certutil -hashfile &lt;file&gt; SHA256</code> ·
    macOS/Linux: <code>shasum -a 256 &lt;file&gt;</code> ·
    or put the files next to <code>SHA256SUMS</code> and run <code>sha256sum -c SHA256SUMS</code>.</p>
  </div>
  <p class="section-foot"><a class="button ghost" href="install.html">How to install</a></p>
</section>
"""


def page_features(features, repo) -> str:
    cards = ""
    for feature in features:
        items = "".join(f"<li>{inline(b)}</li>" for b in feature["bullets"])
        cards += f'<article class="card"><h3>{inline(feature["title"])}</h3><ul>{items}</ul></article>'
    return f"""
<section class="section first">
  <header class="section-head">
    <p class="eyebrow">Features</p>
    <h1>What the app does</h1>
    <p>This list is rendered from the same table the <code>README.md</code> carries, so the site and the
    repository cannot drift apart.</p>
  </header>
  <div class="grid two">{cards}</div>
</section>
<section class="section">
  <div class="card callout">
    <h2>Two editions, one name</h2>
    <p>The desktop edition is a Compose Multiplatform application with libmpv playback; the Android
    edition keeps its own x.y.z and adds a fourth digit for our updates. Both are published in the
    same release, and both are free software under GPL-3.0-only.</p>
    <a class="button ghost" href="download.html">Downloads</a>
  </div>
</section>
"""


RECENT_RELEASES = 25


def release_entry(section: dict) -> str:
    anchor = re.sub(r"[^a-z0-9]+", "-", section["version"].lower())
    return f"""<article class="release" id="{html.escape(anchor)}">
      <header class="release-head">
        <h2>{html.escape(section["version"])}</h2>
        <span class="muted">{html.escape(section["date"])}</span>
      </header>
      <div class="prose">{render_markdown(section["body"])}</div>
    </article>"""


def page_changelog(recent, period_index, meta) -> str:
    entries = "".join(release_entry(section) for section in recent)
    years = "".join(
        f'<a class="download-card" href="changelog-{html.escape(key)}.html">'
        f'<span class="download-platform">{html.escape(label)}</span>'
        f'<span class="download-label">{count} release{"" if count == 1 else "s"}</span></a>'
        for key, label, count in period_index
    )
    return f"""
<section class="section first">
  <header class="section-head">
    <p class="eyebrow">Changelog</p>
    <h1>Every release, in order</h1>
    <p>Rendered from <code>CHANGELOG.dev.md</code>, the record the project keeps; the release body on
    GitHub comes from <code>CHANGELOG.md</code>, generated from the same entries. The newest
    {min(len(recent), RECENT_RELEASES)} are here, the older ones are one click away.
    Current desktop edition: <b>{html.escape(meta["de_version"])}-{html.escape(meta["de_channel"])}</b>.</p>
  </header>
  <div class="grid four">{years}</div>
  {entries}
  <p class="section-foot"><a class="button ghost" href="https://github.com/{meta["repo"]}/blob/axolotl-music-de/CHANGELOG.dev.md" rel="noopener">
    Read the file on GitHub</a></p>
</section>
"""


def page_changelog_period(label: str, sections, meta) -> str:
    entries = "".join(release_entry(section) for section in sections)
    return f"""
<section class="section first">
  <header class="section-head">
    <p class="eyebrow">Changelog · {html.escape(label)}</p>
    <h1>{html.escape(label)}</h1>
    <p>{len(sections)} release{"" if len(sections) == 1 else "s"} from <code>CHANGELOG.dev.md</code>.
    <a href="changelog.html">Back to the newest entries</a>.</p>
  </header>
  {entries}
</section>
"""


def page_install(meta) -> str:
    body = render_markdown(read_text(ROOT / "INSTALL-GUIDE.md"))
    return f"""
<section class="section first">
  <header class="section-head">
    <p class="eyebrow">Install</p>
    <h1>Install Axolotl Music</h1>
    <p>Windows, macOS, Linux and the Android build, in the same release.</p>
  </header>
  <div class="card prose">{body}</div>
  <div class="card callout">
    <h2>Android</h2>
    <p>Two APKs ship in every release: <code>gms</code> keeps the Android Auto descriptor, <code>foss</code>
    drops it for devices without Play Services. Both are signed, both carry
    <code>com.piboh.axolotl</code>, and both read their version from <code>version.txt</code>
    (currently <b>{html.escape(meta["apk_version"])}</b>, code <b>{html.escape(meta["apk_code"])}</b>).</p>
    <a class="button ghost" href="download.html">Get the APKs</a>
  </div>
</section>
"""


def page_licenses(repo) -> str:
    repo_url = REPO_URL.format(repo=repo)
    contributors: dict[str, list[dict]] = {}
    people_path = ROOT / "contributorsde.json"
    if people_path.exists():
        try:
            data = json.loads(read_text(people_path))
            for person in data.get("contributors", data if isinstance(data, list) else []):
                if isinstance(person, dict):
                    contributors.setdefault(person.get("group", "contributor"), []).append(person)
        except json.JSONDecodeError:
            contributors = {}
    blocks = ""
    for group in ("developer", "supporter", "contributor", "thirdparty"):
        people = contributors.get(group, [])
        if not people:
            continue
        items = ""
        for person in people:
            name = html.escape(person.get("name") or person.get("username") or "Unknown")
            handle = person.get("username") or ""
            url = f"https://github.com/{handle}" if handle else ""
            note = html.escape(person.get("description") or "")
            link = f'<a href="{html.escape(url, quote=True)}" rel="noopener">{name}</a>' if url else name
            items += f'<li>{link}{f" — {note}" if note else ""}</li>'
        blocks += f'<article class="card"><h3>{html.escape(group.title())}</h3><ul class="clean">{items}</ul></article>'
    if not blocks:
        blocks = ('<article class="card"><p>The attribution list is kept in '
                  f'<a href="{repo_url}/blob/axolotl-music-de/contributorsde.json" rel="noopener">'
                  'contributorsde.json</a> and listed in the app under Settings → About → Licenses &amp; '
                  'attribution.</p></article>')
    license_text = ""
    if (ROOT / "LICENSE").exists():
        license_text = "\n".join(read_text(ROOT / "LICENSE").splitlines()[:18])
    notices_path = ROOT / "desktop/src/main/resources/licenses/THIRD_PARTY_NOTICES.md"
    notices = render_markdown(read_text(notices_path)) if notices_path.exists() else ""
    return f"""
<section class="section first">
  <header class="section-head">
    <p class="eyebrow">Licenses &amp; attribution</p>
    <h1>Who made this, and under what terms</h1>
    <p>The whole project is <b>GPL-3.0-only</b>. The same credit list is inside the app, in
    Settings → About → Licenses &amp; attribution.</p>
  </header>
  <div class="grid two">{blocks}</div>
  <div class="card prose">
    <h2>License</h2>
    <pre><code>{html.escape(license_text)}</code></pre>
    <p><a href="{repo_url}/blob/axolotl-music-de/LICENSE" rel="noopener">Read the full GPL-3.0 text</a> ·
    <a href="{repo_url}/blob/axolotl-music-de/contributorsde.json" rel="noopener">Contributors (JSON)</a></p>
  </div>
  <details class="card prose">
    <summary><b>Third-party notices</b> — every library, font and bundled binary, with its license</summary>
    {notices or '<p>Notices live in <code>desktop/src/main/resources/licenses/</code>.</p>'}
  </details>
</section>
"""


def page_terms(meta, repo) -> str:
    repo_url = REPO_URL.format(repo=repo)
    return f"""
<section class="section first">
  <header class="section-head">
    <p class="eyebrow">Terms &amp; Conditions</p>
    <h1>Terms &amp; Conditions</h1>
    <p>Short, because the project is small: these are the terms this website and the
    downloads it links to are offered under.</p>
  </header>
  <div class="card prose">
    <h2>1. This site</h2>
    <p>The website at <code>piboh.github.io/axolotl-music</code> is generated from the
    project's own repository by <code>site/build.py</code> and published by a GitHub
    Actions workflow. It is documentation for Axolotl Music, offered free of charge,
    with no account, no advertising and no telemetry. Any figure on it (versions,
    files, sizes, checksums) comes from <code>version.txt</code>, the changelogs and the
    latest GitHub release at build time; the release page is the authority when the
    two disagree.</p>

    <h2>2. The software</h2>
    <p>Axolotl Music is free software distributed under <code>GPL-3.0-only</code>. Your
    rights and obligations come from that license, not from this page: you may use,
    study, change and redistribute the program under its terms, and it is provided
    <strong>without warranty</strong>, as the license states. The full text ships in the
    repository and on the <a href="licenses.html">licenses page</a>.</p>

    <h2>3. Downloads</h2>
    <p>Every download link goes to an asset attached to a GitHub release of
    <a href="{repo_url}/releases" rel="noopener">{repo_url}</a>. Verify what you download
    against the <code>SHA256SUMS</code> file in the same release; a mirror or a file
    from anywhere else is not ours. The installers and APKs are signed builds of the
    source in that repository.</p>

    <h2>4. Third-party services</h2>
    <p>Axolotl Music can connect to YouTube Music, Jellyfin, Navidrome and Subsonic,
    and the device-sync relay is a small service run for these builds. Those services
    are not ours, have their own terms, and you are responsible for how you use your
    account with them. This project is unofficial and not affiliated with YouTube,
    Google or any service it can connect to.</p>

    <h2>5. Your data</h2>
    <p>The desktop application keeps its library and settings on your computer. The
    site sets no cookie; the only thing it stores in your browser is the theme you
    chose, and only if you press the theme button. Device sync sends playback
    metadata (track, queue, position) through the relay while you have it enabled and
    paired, and nothing else.</p>

    <h2>6. Changes</h2>
    <p>These terms can change with the project; the version on this page is the one
    that applies. Questions, corrections and reports belong in
    <a href="{repo_url}/issues" rel="noopener">the issue tracker</a>.</p>

    <p class="muted small">This page is generated by <code>site/build.py</code>, like every
    other page of this site.</p>
  </div>
</section>
"""


def page_404(meta) -> str:
    return """
<section class="section first">
  <header class="section-head">
    <p class="eyebrow">404</p>
    <h1>That page is not here</h1>
    <p>The link may be old. Everything the site has is one click away.</p>
  </header>
  <p><a class="button" href="index.html">Back to the home page</a></p>
</section>
"""


# --------------------------------------------------------------------------- #
# Build
# --------------------------------------------------------------------------- #
def write(path: Path, content: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content, encoding="utf-8", newline="\n")
    print(f"  {path.relative_to(path.parents[len(path.parents) - 1])} ({len(content)} bytes)")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", default="_site", help="output directory")
    parser.add_argument("--repo", default=os.environ.get("GITHUB_REPOSITORY", DEFAULT_REPO))
    parser.add_argument("--release-json", default=None, help="saved Releases API response")
    parser.add_argument("--base-url", default="", help="optional prefix for absolute asset paths")
    args = parser.parse_args()

    meta = read_versions()
    meta["repo"] = args.repo
    data = fetch_release(args.repo, args.release_json)
    releases = data["releases"]
    latest = release_view(releases[0]) if releases else release_view({})
    sections = changelog_sections(ROOT / "CHANGELOG.dev.md")
    public_sections = changelog_sections(ROOT / "CHANGELOG.md")
    features = read_features()

    # 470+ entries in one page is nearly a megabyte of HTML, which is a bad
    # first visit on a phone: the newest stay on the changelog page and the
    # rest is split by month.
    by_period: dict[str, list] = {}
    period_index: list[tuple[str, str, int]] = []
    for section in sections:
        key = section["date"][:7] or "earlier"
        if key not in by_period:
            by_period[key] = []
            period_index.append((key, period_label(section["date"]), 0))
        by_period[key].append(section)
    period_index = [(key, label, len(by_period[key])) for key, label, _ in period_index]

    out = Path(args.out)
    if out.exists():
        shutil.rmtree(out)
    out.mkdir(parents=True)

    print(f"Building the site from {args.repo} (release data: {data['source']})")
    print(f"  release {latest['tag'] or '(none)'}: {len(latest['assets'])} assets")
    print(f"  versions: DE {meta['de_version']}-{meta['de_channel']}, APK {meta['apk_version']} ({meta['apk_code']})")

    pages = {
        "index.html": layout(
            title=f"{EDITION} — a music player that keeps your devices in step",
            description="Axolotl Music: local files, YouTube Music, Jellyfin, Navidrome and Subsonic in one Material 3 window, for Windows, Linux, macOS and Android.",
            page="index.html",
            body=page_home(meta, latest, public_sections, features, args.repo),
            meta=meta,
            repo=args.repo,
        ),
        "download.html": layout(
            title=f"Download — {EDITION} {latest['tag'] or meta['release']}",
            description="Installer for Windows, packages for macOS and Linux, and the GMS and FOSS APKs, with SHA-256 checksums.",
            page="download.html",
            body=page_download(meta, latest, args.repo),
            meta=meta,
            repo=args.repo,
        ),
        "features.html": layout(
            title=f"Features — {EDITION}",
            description="Sources, interface, playback, sync and packaging: the feature list the README carries.",
            page="features.html",
            body=page_features(features, args.repo),
            meta=meta,
            repo=args.repo,
        ),
        "changelog.html": layout(
            title=f"Changelog — {EDITION}",
            description="Every release of the desktop and Android editions, rendered from the project's changelog.",
            page="changelog.html",
            body=page_changelog(sections[:RECENT_RELEASES], period_index, meta),
            meta=meta,
            repo=args.repo,
        ),
        "install.html": layout(
            title=f"Install — {EDITION}",
            description="How to install Axolotl Music on Windows, macOS, Linux and Android.",
            page="install.html",
            body=page_install(meta),
            meta=meta,
            repo=args.repo,
        ),
        "licenses.html": layout(
            title=f"Licenses & attribution — {EDITION}",
            description="GPL-3.0-only, the people who built it and the third-party notices.",
            page="licenses.html",
            body=page_licenses(args.repo),
            meta=meta,
            repo=args.repo,
        ),
        "terms.html": layout(
            title=f"Terms & Conditions — {EDITION}",
            description="The terms this website and the Axolotl Music downloads are offered under: GPL-3.0-only software, GitHub-hosted files, your own data.",
            page="terms.html",
            body=page_terms(meta, args.repo),
            meta=meta,
            repo=args.repo,
        ),
        "404.html": layout(
            title=f"Page not found — {EDITION}",
            description="That page is not here.",
            page="404.html",
            body=page_404(meta),
            meta=meta,
            repo=args.repo,
        ),
    }
    for key, label, _count in period_index:
        pages[f"changelog-{key}.html"] = layout(
            title=f"Changelog {label} — {EDITION}",
            description=f"Axolotl Music releases from {label}, rendered from the project's changelog.",
            page="changelog.html",
            body=page_changelog_period(label, by_period[key], meta),
            meta=meta,
            repo=args.repo,
        )

    for name, content in pages.items():
        write(out / name, content)

    for asset in ("style.css", "app.js"):
        source = SITE / "assets" / asset
        write(out / "assets" / asset, read_text(source))
    missing_assets: list[str] = []
    # The web copy is the trimmed master the README shows (icon.png), not the
    # padded 1024 icon the application draws; the favicon is the desktop .ico so
    # both editions share one mark.
    for icon, target in (
        ("icon.png", "assets/logo.png"),
        ("desktop/icons/logo_axolotl.ico", "favicon.ico"),
    ):
        source = ROOT / icon
        if source.exists():
            (out / target).parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(source, out / target)
            print(f"  {target} (copied from {icon})")
        else:
            missing_assets.append(f"{target}: {icon} is missing")

    write(
        out / "data" / "release.json",
        json.dumps(
            {
                "generated_at": datetime.now().astimezone().isoformat(timespec="seconds"),
                "source": data["source"],
                "version": meta,
                "release": {
                    key: latest[key] for key in ("tag", "name", "published", "prerelease", "url")
                },
                "assets": latest["assets"],
            },
            indent=2,
        )
        + "\n",
    )
    write(out / "robots.txt", "User-agent: *\nAllow: /\n")
    write(out / ".nojekyll", "")
    print("Site written to", out)

    # A published page is an assertion, so the build checks its own output: every
    # page carries the stylesheet, no link is a placeholder, the pages AGENTS.md
    # names exist, the footer reaches Terms and version.txt is on the home page.
    failures: list[str] = []
    failures.extend(missing_assets)
    for name in pages:
        document = read_text(out / name)
        if "assets/style.css" not in document:
            failures.append(f"{name}: stylesheet link missing")
        if 'href="#"' in document:
            failures.append(f"{name}: placeholder link")
        # Every local src/href is a file this build must have written: a page
        # that points at an asset the build did not copy is a broken download.
        for ref in LOCAL_REF.findall(document):
            if ref.startswith(("http://", "https://", "#", "mailto:")):
                continue
            target = ref.split("?")[0].split("#")[0]
            if target and not (out / target).exists():
                failures.append(f"{name}: {ref} does not exist in the build")
    for name in ("index.html", "download.html", "features.html", "changelog.html",
                 "install.html", "licenses.html", "terms.html", "404.html"):
        if not (out / name).exists():
            failures.append(f"{name}: missing")
    home = read_text(out / "index.html")
    if "terms.html" not in home:
        failures.append("index.html: the footer does not reach terms.html")
    for tag in ('property="og:image"', 'name="twitter:image"', 'href="favicon.ico"'):
        if tag not in home:
            failures.append(f"index.html: {tag} is missing")
    for value in (meta["apk_version"], meta["de_version"]):
        if value not in home:
            failures.append(f"index.html: version {value} from version.txt is missing")
    if failures:
        for failure in failures:
            print("  FAIL", failure)
        print("Site check failed")
        return 1
    print(
        f"Site check passed: {len(pages)} pages, every local asset resolves, the OpenGraph image and"
        " the favicon are present, no placeholder links, Terms linked from the home page"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
