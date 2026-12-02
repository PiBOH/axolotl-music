#!/usr/bin/env python3
"""Audit every custom icon the Android app asks for.

The APK draws icons from four places: Android resources (`R.drawable.*`,
`@drawable/…` in XML and the manifest), Compose resources (`Res.drawable.*`),
the generated Material Symbols in `MetrolistIcons`, and the string identifiers a
`BuiltinPlaylist` advertises for its cover. A name that resolves to nothing is a
blank surface at runtime and, in the string case, a silent fallback glyph, so
this script fails on:

  * MISSING        - a reference with no asset in the module that owns it;
  * EMPTY          - an asset that exists but draws nothing (0 bytes, a broken
                     PNG, a vector with no path, an adaptive icon without a
                     layer, a `<bitmap>` without a source);
  * DANGLING       - a `@drawable/`/`@mipmap/` layer inside a resource XML that
                     points at an asset that is not there;
  * APP ICON       - a variant in `AppIcon` without its preview, its
                     `mipmap-anydpi-v26` adaptive icon or its manifest alias;
  * PLAYLIST ICON  - a `BuiltinPlaylist` identifier that neither `libraryCover`
                     nor `autoPlaylistIconStyle` handles (it would render the
                     generic queue glyph);
  * DESKTOP MIRROR - the mark the APK copies from the desktop edition is absent,
                     or a density of the generated family is missing.

Run from the repository root: python android/scripts/icon_audit.py
Exit code is 1 when something is missing.
"""

import os
import re
import struct
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
REPO = os.path.dirname(ROOT)
RES_ROOTS = (
    "androidApp/src/main/res",
    "androidApp/src/foss/res",
    "androidApp/src/gms/res",
)
COMPOSE_ROOTS = (
    "shared/src/commonMain/composeResources/drawable",
    "shared/src/androidMain/composeResources/drawable",
)
DENSITIES = ("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi")
RESOURCE_DIRS = ("drawable", "mipmap", "raw")
CHECKED = {"references": 0, "opaque": 0, "variants": 0, "playlists": 0}


def read(path):
    with open(path, encoding="utf-8", errors="ignore") as handle:
        return handle.read()


def android_files():
    for base, dirs, files in os.walk(os.path.join(ROOT, "androidApp/src")):
        dirs[:] = [name for name in dirs if name != "build"]
        for name in files:
            if name.endswith((".kt", ".xml")):
                yield os.path.join(base, name)


def shared_files():
    for base, dirs, files in os.walk(os.path.join(ROOT, "shared/src")):
        dirs[:] = [name for name in dirs if name != "build"]
        for name in files:
            if name.endswith(".kt"):
                yield os.path.join(base, name)


def android_assets():
    """Resource name -> paths, over every density, flavor and type folder."""
    assets = {}
    for root in RES_ROOTS:
        base = os.path.join(ROOT, root)
        if not os.path.isdir(base):
            continue
        for folder in os.listdir(base):
            if not folder.startswith(RESOURCE_DIRS):
                continue
            for name in os.listdir(os.path.join(base, folder)):
                stem = name.split(".")[0]
                assets.setdefault(stem, []).append(os.path.join(base, folder, name))
    return assets


def compose_assets():
    assets = {}
    for root in COMPOSE_ROOTS:
        base = os.path.join(ROOT, root)
        if not os.path.isdir(base):
            continue
        for name in os.listdir(base):
            assets.setdefault(name.split(".")[0], []).append(os.path.join(base, name))
    return assets


def png_problem(path):
    with open(path, "rb") as handle:
        head = handle.read(33)
    if head[:8] != b"\x89PNG\r\n\x1a\n" or len(head) < 24:
        return "not a PNG"
    width, height = struct.unpack(">II", head[16:24])
    return None if width > 1 and height > 1 else f"{width}x{height} canvas"


def xml_problem(path):
    text = read(path)
    if "<vector" in text:
        if "<path" not in text or 'pathData=""' in text.replace(" ", ""):
            return "vector without a path"
        return None
    if "<bitmap" in text:
        return None if "android:src=" in text else "bitmap without a source"
    if "<layer-list" in text or "<adaptive-icon" in text:
        return None if "<item" in text or "<foreground" in text else "no layer"
    # A background, ripple, selector or clip is a drawable with its own job.
    if any(root in text for root in ("<shape", "<ripple", "<selector", "<inset", "<clip")):
        return None
    return "not an icon resource"


def asset_problem(path):
    if os.path.getsize(path) < 64:
        return "empty file"
    if path.endswith(".png"):
        return png_problem(path)
    if path.endswith(".xml"):
        return xml_problem(path)
    return None


def check_references(assets, compose, problems):
    android_ref = re.compile(r"\bR\.(drawable|mipmap|raw)\.([A-Za-z0-9_]+)")
    xml_ref = re.compile(r"@(drawable|mipmap|raw)/([A-Za-z0-9_.]+)")
    compose_ref = re.compile(r"\bRes\.drawable\.([A-Za-z0-9_]+)")
    for path in android_files():
        relative = os.path.relpath(path, ROOT).replace("\\", "/")
        for number, line in enumerate(read(path).splitlines(), 1):
            for match in compose_ref.finditer(line):
                CHECKED["references"] += 1
                if match.group(1) not in compose:
                    problems.append(("MISSING", match.group(1), f"{relative}:{number}"))
            for pattern in (android_ref, xml_ref):
                for match in pattern.finditer(line):
                    name = match.group(2)
                    CHECKED["references"] += 1
                    if name not in assets:
                        problems.append(("MISSING", name, f"{relative}:{number}"))
    for path in shared_files():
        relative = os.path.relpath(path, ROOT).replace("\\", "/")
        for number, line in enumerate(read(path).splitlines(), 1):
            for match in compose_ref.finditer(line):
                CHECKED["references"] += 1
                if match.group(1) not in compose:
                    problems.append(("MISSING", match.group(1), f"{relative}:{number}"))


def check_assets(assets, compose, problems):
    for name, paths in list(assets.items()) + list(compose.items()):
        for path in paths:
            CHECKED["opaque"] += 1
            problem = asset_problem(path)
            if problem:
                relative = os.path.relpath(path, ROOT).replace("\\", "/")
                problems.append(("EMPTY", name, f"{relative}: {problem}"))
    for root in RES_ROOTS:
        base = os.path.join(ROOT, root)
        if not os.path.isdir(base):
            continue
        for folder in os.listdir(base):
            if not folder.startswith(RESOURCE_DIRS):
                continue
            for name in os.listdir(os.path.join(base, folder)):
                if not name.endswith(".xml"):
                    continue
                path = os.path.join(base, folder, name)
                for match in re.finditer(r"@(drawable|mipmap)/([A-Za-z0-9_.]+)", read(path)):
                    if match.group(2) not in assets:
                        relative = os.path.relpath(path, ROOT).replace("\\", "/")
                        problems.append(("DANGLING", match.group(2), relative))


def check_app_icons(assets, problems):
    source = read(os.path.join(ROOT, "androidApp/src/main/kotlin/com/metrolist/android/utils/IconUtils.kt"))
    manifest = read(os.path.join(ROOT, "androidApp/src/main/AndroidManifest.xml"))
    entries = re.findall(
        r"([A-Z]+)\(\s*aliasName\s*=\s*\"([A-Za-z0-9_]+)\".*?previewRes\s*=\s*R\.drawable\.([A-Za-z0-9_]+)"
        r"(?:.*?previewBackgroundRes\s*=\s*R\.drawable\.([A-Za-z0-9_]+))?",
        source,
        re.S,
    )
    if not entries:
        problems.append(("APP ICON", "AppIcon", "no variant could be parsed"))
    mipmaps = sorted(name for name in os.listdir(os.path.join(ROOT, "androidApp/src/main/res/mipmap-anydpi-v26")))
    CHECKED["variants"] = len(entries)
    for variant, alias, preview, background in entries:
        for name in (preview, background):
            if name and name not in assets:
                problems.append(("APP ICON", name, f"AppIcon.{variant} preview"))
        expected = "ic_launcher" if variant == "ORIGINAL" else f"ic_launcher_{variant.lower()}"
        if f"{expected}.xml" not in mipmaps:
            problems.append(("APP ICON", f"{expected}.xml", "mipmap-anydpi-v26"))
        if alias not in manifest:
            problems.append(("APP ICON", alias, "AndroidManifest activity-alias"))


def check_playlist_icons(problems):
    builtin = read(
        os.path.join(ROOT, "shared/src/commonMain/kotlin/com/metrolist/shared/model/BuiltinPlaylist.kt"),
    )
    covers = read(
        os.path.join(ROOT, "shared/src/commonMain/kotlin/com/metrolist/shared/ui/components/LibraryCovers.kt"),
    )
    thumbnail = read(
        os.path.join(ROOT, "shared/src/commonMain/kotlin/com/metrolist/shared/ui/components/AutoPlaylistThumbnail.kt"),
    )
    pattern = re.compile(r'"(auto_playlist_icon_[a-z0-9_]+)"')
    advertised = set(pattern.findall(builtin)) | set(re.findall(r'AUTO_PLAYLIST_ICON_[A-Z0-9]+', builtin))
    constants = dict(re.findall(r'const val (AUTO_PLAYLIST_ICON_[A-Z0-9]+)\s*=\s*"([^"]+)"', thumbnail))
    style_body = "\n".join(
        line for line in thumbnail.splitlines() if not line.strip().startswith("const val")
    )
    handled = set(pattern.findall(covers)) | set(pattern.findall(style_body))
    handled |= {value for name, value in constants.items() if name in style_body}
    for identifier in sorted(advertised):
        if not identifier.startswith("auto_playlist_icon_"):
            continue
        CHECKED["playlists"] += 1
        if identifier not in handled:
            problems.append(("PLAYLIST ICON", identifier, "BuiltinPlaylist advertises it"))


def check_desktop_mirror(assets, problems):
    logo = os.path.join(REPO, "desktop/icons/logo_axolotl.png")
    if not os.path.isfile(logo):
        problems.append(("DESKTOP MIRROR", "desktop/icons/logo_axolotl.png", "the mark the APK copies"))
    for density in DENSITIES:
        name = f"drawable-{density}/ic_launcher_mark.png"
        path = os.path.join(ROOT, "androidApp/src/main/res", name)
        if not os.path.isfile(path):
            problems.append(("DESKTOP MIRROR", name, "generated mark density"))
            continue
        problem = png_problem(path)
        if problem:
            problems.append(("DESKTOP MIRROR", name, problem))


def audit():
    assets = android_assets()
    compose = compose_assets()
    problems = []
    check_references(assets, compose, problems)
    check_assets(assets, compose, problems)
    check_app_icons(assets, problems)
    check_playlist_icons(problems)
    check_desktop_mirror(assets, problems)

    print(
        f"{len(assets)} Android resources, {len(compose)} Compose resources, "
        f"{CHECKED['references']} references, {CHECKED['opaque']} asset files, "
        f"{CHECKED['variants']} app icon variants, {CHECKED['playlists']} playlist icons, "        f"{len(problems)} problems",
    )
    for kind, name, where in problems:
        print(f"{kind}: {name} <- {where}")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(audit())
