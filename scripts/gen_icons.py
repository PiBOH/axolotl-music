#!/usr/bin/env python3
"""
Generate the desktop icon files from the multi-logo sources in logos/.

Usage:
  python3 scripts/gen_icons.py [--logo N]

Input:
  logos/<N>/logo.png  — the transparent raster mark for logo N
  logos/<N>/logo.svg  — the vector mark for logo N, used in-app when present
                        (the packaging icons are built from logo.png)

Outputs (written to desktopApp/src/desktopMain/resources/):
  logo.png      — 512x512 transparent mark of --logo, used by the window, tray, Linux packages
  logo.ico      — multi-size Windows icon (16..256)
  logo.icns     — multi-size macOS icon (16..1024), written on every platform
  logo_dark.png — 1024x1024 transparent mark
  logos/<N>/logo.png — 512x512 runtime mark for every logo, used by Settings > Appearance
  logos/<N>/logo.svg — copy of the logo.svg source, when the folder has one
  logos/logos.txt — the available logo numbers, one per line

Issue #4: the mark used to fill about 51% x 63% of the canvas and looked small
in the macOS icon box and in the taskbar. The mark is cropped to its own pixels
and scaled so it fills 90% of the canvas height (with a 94% width cap), centred,
keeping its proportions. The runtime SVG copies get the same viewport so the
window, taskbar and tray icons match the package icons. The source files in
logos/ are never modified.
"""

import argparse
import re
import shutil
import struct
from io import BytesIO
from pathlib import Path

from PIL import Image

REPO_ROOT = Path(__file__).resolve().parent.parent
LOGOS_DIR = REPO_ROOT / "logos"
RESOURCES = REPO_ROOT / "desktopApp" / "src" / "desktopMain" / "resources"

# Fraction of the canvas the mark's longest constrained edge fills.
TARGET_HEIGHT_RATIO = 0.90
TARGET_WIDTH_RATIO = 0.94

ICO_SIZES = [16, 24, 32, 48, 64, 128, 256]

# ICNS entry types: 1x sizes and their @2x companions.
ICNS_TYPES = [
    (b"icp4", 16),
    (b"icp5", 32),
    (b"icp6", 64),
    (b"ic07", 128),
    (b"ic08", 256),
    (b"ic09", 512),
    (b"ic10", 1024),
    (b"ic11", 32),
    (b"ic12", 64),
    (b"ic13", 256),
    (b"ic14", 512),
]


def load_mark(logo_number: int) -> Image.Image:
    source = LOGOS_DIR / str(logo_number) / "logo.png"
    if not source.is_file():
        raise SystemExit(f"Missing logo source: {source}")
    image = Image.open(source).convert("RGBA")
    bbox = image.getchannel("A").getbbox()
    if bbox is None:
        raise SystemExit(f"Logo source has no visible pixels: {source}")
    return image.crop(bbox)


def available_logos() -> list[int]:
    """Every numeric folder under logos/ with a raster master."""
    numbers = []
    for folder in LOGOS_DIR.iterdir():
        if folder.is_dir() and folder.name.isdigit() and (folder / "logo.png").is_file():
            numbers.append(int(folder.name))
    return sorted(numbers)

def write_runtime_logos() -> None:
    """Publishes every logo under resources/logos/<N>/ for the in-app picker."""
    out_dir = RESOURCES / "logos"
    if out_dir.exists():
        shutil.rmtree(out_dir)
    numbers = available_logos()
    for number in numbers:
        folder = out_dir / str(number)
        folder.mkdir(parents=True, exist_ok=True)
        source = LOGOS_DIR / str(number) / "logo.png"
        image = Image.open(source).convert("RGBA")
        bbox = image.getchannel("A").getbbox()
        if bbox is None:
            raise SystemExit(f"Logo source has no visible pixels: {source}")
        mark = image.crop(bbox)
        render_mark(mark, 512).save(folder / "logo.png", "PNG")
        print(f"  logos/{number}/logo.png -> {folder / 'logo.png'}")
        svg = LOGOS_DIR / str(number) / "logo.svg"
        if svg.is_file():
            normalize_svg(svg, folder / "logo.svg", bbox, image.size)
            print(f"  logos/{number}/logo.svg -> {folder / 'logo.svg'}")
        else:
            print(f"  note: logos/{number}/logo.svg is missing, the app will use logo.png")
    (out_dir / "logos.txt").write_text("".join(f"{number}\n" for number in numbers), encoding="utf-8")
    print(f"  logos/logos.txt -> {out_dir / 'logos.txt'}")

def normalize_svg(svg_path: Path, out_path: Path, bbox, image_size) -> None:
    """Gives the SVG copy the same enlarged viewport as render_mark."""
    text = svg_path.read_text(encoding="utf-8")
    match = re.search(r"<svg\b[^>]*>", text)
    opening = match.group(0) if match else ""
    width = re.search(r'\bwidth="([0-9.]+)"', opening)
    height = re.search(r'\bheight="([0-9.]+)"', opening)
    if not match or not width or not height:
        shutil.copyfile(svg_path, out_path)
        return
    svg_w, svg_h = float(width.group(1)), float(height.group(1))
    img_w, img_h = image_size
    x0, y0, x1, y1 = bbox
    bx0, bx1 = x0 * svg_w / img_w, x1 * svg_w / img_w
    by0, by1 = y0 * svg_h / img_h, y1 * svg_h / img_h
    bw, bh = bx1 - bx0, by1 - by0
    side = max(bh / TARGET_HEIGHT_RATIO, bw / TARGET_WIDTH_RATIO)
    cx, cy = (bx0 + bx1) / 2, (by0 + by1) / 2
    top_left_x, top_left_y = cx - side / 2, cy - side / 2

    def fmt(value: float) -> str:
        return f"{value:.3f}".rstrip("0").rstrip(".")

    cleaned = re.sub(r'\s+(?:width|height|viewBox)="[^"]*"', "", opening)
    tag = (
        f'{cleaned[:-1]} width="{fmt(side)}" height="{fmt(side)}" '
        f'viewBox="{fmt(top_left_x)} {fmt(top_left_y)} {fmt(side)} {fmt(side)}">'
    )
    out_path.write_text(text[: match.start()] + tag + text[match.end() :], encoding="utf-8")


def render_mark(mark: Image.Image, canvas: int) -> Image.Image:
    """Centres the cropped mark on a transparent square canvas, enlarged to target."""
    width, height = mark.size
    scale = min(
        (canvas * TARGET_HEIGHT_RATIO) / height,
        (canvas * TARGET_WIDTH_RATIO) / width,
    )
    new_width = max(1, round(width * scale))
    new_height = max(1, round(height * scale))
    resized = mark.resize((new_width, new_height), Image.LANCZOS)
    result = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
    result.alpha_composite(resized, ((canvas - new_width) // 2, (canvas - new_height) // 2))
    return result


def write_png(mark: Image.Image, size: int, name: str) -> None:
    out = RESOURCES / name
    render_mark(mark, size).save(out, "PNG")
    print(f"  {name} -> {out}")


def write_ico(mark: Image.Image) -> None:
    out = RESOURCES / "logo.ico"
    base = render_mark(mark, max(ICO_SIZES))
    base.save(out, format="ICO", sizes=[(size, size) for size in ICO_SIZES])
    print(f"  logo.ico -> {out}")


def write_icns(mark: Image.Image) -> None:
    """Writes a PNG-based ICNS container; it does not need macOS iconutil."""
    blocks = []
    for ostype, size in ICNS_TYPES:
        png = BytesIO()
        render_mark(mark, size).save(png, "PNG", optimize=True)
        data = png.getvalue()
        blocks.append(ostype + struct.pack(">I", len(data) + 8) + data)
    payload = b"".join(blocks)
    out = RESOURCES / "logo.icns"
    out.write_bytes(b"icns" + struct.pack(">I", len(payload) + 8) + payload)
    print(f"  logo.icns -> {out}")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--logo", type=int, default=1, help="logo number under logos/ for the packaging icons (default: 1)")
    args = parser.parse_args()

    numbers = available_logos()
    if args.logo not in numbers:
        raise SystemExit(f"Missing logo source: {LOGOS_DIR / str(args.logo) / 'logo.png'} (available: {numbers})")
    mark = load_mark(args.logo)
    print(f"Generating desktop icons from logos/{args.logo}/logo.png (mark {mark.size[0]}x{mark.size[1]})...")
    write_png(mark, 512, "logo.png")
    write_png(mark, 1024, "logo_dark.png")
    write_ico(mark)
    write_icns(mark)
    print("Publishing the in-app logos...")
    write_runtime_logos()
    print("Done.")


if __name__ == "__main__":
    main()
