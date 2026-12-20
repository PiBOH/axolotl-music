#!/usr/bin/env python3
"""Rebuild data/releases.json from the GitHub Releases API.

The site reads this file instead of calling the API from a visitor's browser, so
the anonymous quota is spent once here, with the job token, and never by a
reader. Every field the pages use comes from this file: the tag, the date, the
notes and every asset with its size, its label and its SHA-256.

Run by `.github/workflows/deploy.yml` before the tree is published, and usable by
hand from the repository root of the site branch:

    GH_TOKEN=<token> python3 scripts/build-manifest.py
"""

import base64
import datetime
import json
import os
import re
import sys
import urllib.error
import urllib.request

REPO = "PiBOH/axolotl-music"
BRANCH = "axolotl-music-de"
TOKEN = os.environ.get("GH_TOKEN", "")
LIMIT = int(os.environ.get("KEEP_RELEASES", "100"))


def api(path, raw=False):
    request = urllib.request.Request(
        "https://api.github.com" + path,
        headers={
            "Accept": "application/vnd.github+json",
            "User-Agent": "axolotl-music-site-manifest",
        },
    )
    if TOKEN:
        request.add_header("Authorization", "Bearer " + TOKEN)
    with urllib.request.urlopen(request, timeout=60) as response:
        body = response.read()
    return body if raw else json.loads(body.decode("utf-8"))


def version_lines(name):
    """Read the three value lines of one version file, comments removed."""
    try:
        document = api("/repos/%s/contents/%s?ref=%s" % (REPO, name, BRANCH))
        text = base64.b64decode(document["content"]).decode("utf-8", "replace")
        return [
            line.strip()
            for line in text.splitlines()
            if line.strip() and not line.strip().startswith("#")
        ][:3]
    except (urllib.error.URLError, KeyError, ValueError) as error:
        print("%s unavailable:" % name, error, file=sys.stderr)
        return []


def version_values():
    """version.apk.txt and version.de.txt are the sources for the two editions."""
    apk = version_lines("version.apk.txt")
    de = version_lines("version.de.txt")
    values = {}
    if len(apk) >= 3:
        values.update({"apk_version": apk[0], "apk_code": apk[1], "apk_channel": apk[2]})
    if len(de) >= 3:
        values.update({"de_version": de[0], "de_code": de[1], "de_channel": de[2]})
    return values


def platform_of(name):
    lowered = name.lower()
    if lowered.endswith(".apk"):
        return "android"
    if lowered.endswith(".exe") or lowered.endswith(".msi"):
        return "windows"
    if lowered.endswith(".dmg") or lowered.endswith(".pkg"):
        return "macos"
    if (
        lowered.endswith(".appimage")
        or lowered.endswith(".deb")
        or lowered.endswith(".rpm")
        or lowered.endswith("-aur.tar.gz")
    ):
        return "linux"
    return "other"


def label_of(name):
    lowered = name.lower()
    table = [
        ("-aur.tar.gz", "Arch (AUR)"),
        (".appimage", "AppImage"),
        (".deb", "Debian/Ubuntu"),
        (".rpm", "Fedora/RHEL"),
        ("setup.exe", "Installer (Inno Setup)"),
        (".msi", "MSI package"),
        ("arm64.dmg", "Apple silicon"),
        ("arm64.pkg", "Apple silicon (pkg)"),
        ("x64.dmg", "Intel"),
        ("x64.pkg", "Intel (pkg)"),
        ("-gms.apk", "GMS build"),
        ("-foss.apk", "FOSS build"),
    ]
    for suffix, label in table:
        if lowered.endswith(suffix):
            return label
    if lowered == "sha256sums":
        return "Checksums"
    if lowered.endswith(".md"):
        return "Guide"
    return "Release file"


def checksums(release):
    """SHA-256 of every asset, from the release's own SHA256SUMS."""
    for asset in release.get("assets") or []:
        if asset.get("name") != "SHA256SUMS":
            continue
        try:
            raw = api(asset["url"], raw=True).decode("utf-8", "replace")
        except (urllib.error.URLError, KeyError):
            return {}
        found = {}
        for line in raw.splitlines():
            parts = line.split()
            if len(parts) >= 2 and re.fullmatch(r"[0-9a-fA-F]{64}", parts[0]):
                found[parts[-1].lstrip("*")] = parts[0].lower()
        return found
    return {}


def main():
    releases, page = [], 1
    while len(releases) < LIMIT:
        batch = api("/repos/%s/releases?per_page=100&page=%d" % (REPO, page))
        if not batch:
            break
        releases.extend(batch)
        page += 1
    releases = [release for release in releases if not release.get("draft")][:LIMIT]

    order = ["windows", "macos", "linux", "android", "other"]
    out = []
    for index, release in enumerate(releases):
        sums = checksums(release) if index == 0 else {}
        assets = []
        for asset in release.get("assets") or []:
            name = asset["name"]
            digest = str(asset.get("digest") or "").removeprefix("sha256:")
            assets.append(
                {
                    "name": name,
                    "size": asset.get("size", 0),
                    "sha256": sums.get(name) or digest,
                    "url": asset.get("browser_download_url"),
                    "downloads": asset.get("download_count", 0),
                    "platform": platform_of(name),
                    "label": label_of(name),
                }
            )
        assets.sort(key=lambda item: (order.index(item["platform"]), item["name"]))
        out.append(
            {
                "tag": release.get("tag_name"),
                "name": release.get("name") or release.get("tag_name"),
                "published": release.get("published_at"),
                "prerelease": bool(release.get("prerelease")),
                "url": release.get("html_url"),
                "body": release.get("body") or "",
                "assets": assets,
            }
        )

    version = version_values()
    if out and out[0]["tag"]:
        tag = out[0]["tag"]
        if "_DE-" in tag:
            apk, rest = tag.split("_DE-", 1)
            parts = rest.rsplit("-", 1)
            version.setdefault("apk_version", apk)
            version.setdefault("de_version", parts[0])
            version.setdefault("de_channel", parts[1] if len(parts) > 1 else "")
        version["release"] = tag
    version["repo"] = REPO

    payload = {
        "generated_at": datetime.datetime.now(datetime.timezone.utc)
        .replace(microsecond=0)
        .isoformat(),
        "source": "GitHub Releases API",
        "repo": REPO,
        "version": version,
        "latest": out[0] if out else {},
        "releases": out,
    }

    os.makedirs("data", exist_ok=True)
    with open("data/releases.json", "w", encoding="utf-8", newline="\n") as handle:
        json.dump(payload, handle, ensure_ascii=False, indent=1)
        handle.write("\n")
    print("%d releases -> data/releases.json" % len(out))


if __name__ == "__main__":
    main()
