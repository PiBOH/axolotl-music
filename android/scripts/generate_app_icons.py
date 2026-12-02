#!/usr/bin/env python3
"""Draw the Axolotl Music launcher icon family for Android.

The artwork is the project's own logo (`desktop/icons/logo_axolotl.png`): the
white ring and note mark is lifted out of it once, and every launcher variant
reuses that mark over a background this script also writes. Nothing here reads a
file from another music player, and the script never writes inside
`desktop/icons/` - it only reads the logo.

Run from anywhere:  python android/scripts/generate_app_icons.py
"""

from __future__ import annotations

from pathlib import Path

from PIL import Image

REPO_ROOT = Path(__file__).resolve().parents[2]
LOGO = REPO_ROOT / "desktop" / "icons" / "logo_axolotl.png"
RES = REPO_ROOT / "android" / "androidApp" / "src" / "main" / "res"

# Adaptive icons draw a 108dp canvas; the safe zone is the inner 66dp, so the
# visible mark is 64dp across and keeps a margin under every launcher mask.
CANVAS_DP = 108
MARK_DP = 64
DENSITIES = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}

# Palette sampled from the logo (top-left to bottom-right of its gradient).
GRADIENT_A = ("#FF5368FE", "#FF6B3DE8")
GRADIENT_AURORA = ("#FF7A3BF2", "#FF22D3EE")
NIGHT = "#FF0B0B10"
DAY = "#FFFFFFFF"
MONO = "#FFE7E9EE"
INK = "#FF10121A"

ADAPTIVE = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/{background}" />
    <foreground android:drawable="@drawable/{foreground}" />
    <monochrome android:drawable="@drawable/ic_launcher_mark" />
</adaptive-icon>
"""

LEGACY = """<?xml version="1.0" encoding="utf-8"?>
<!-- Launchers before API 26 cannot mask adaptive icons, so stack the same layers. -->
<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:drawable="@drawable/{background}" />
    <item android:drawable="@drawable/{foreground}" />
</layer-list>
"""

GRADIENT_BACKGROUND = """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="{canvas}dp"
    android:height="{canvas}dp"
    android:viewportWidth="{canvas}"
    android:viewportHeight="{canvas}">
    <path android:pathData="M0,0h{canvas}v{canvas}h-{canvas}z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:type="linear"
                android:startX="0"
                android:startY="0"
                android:endX="{canvas}"
                android:endY="{canvas}">
                <item android:offset="0" android:color="{start}" />
                <item android:offset="1" android:color="{end}" />
            </gradient>
        </aapt:attr>
    </path>
</vector>
"""

SOLID_BACKGROUND = """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="{canvas}dp"
    android:height="{canvas}dp"
    android:viewportWidth="{canvas}"
    android:viewportHeight="{canvas}">
    <path
        android:fillColor="@color/{color}"
        android:pathData="M0,0h{canvas}v{canvas}h-{canvas}z" />
</vector>
"""

INK_MARK = """<?xml version="1.0" encoding="utf-8"?>
<!-- The same mark as `ic_launcher_mark`, painted in the ink colour for the
    light backgrounds; the raster keeps its alpha, so only the mark is tinted. -->
<bitmap xmlns:android="http://schemas.android.com/apk/res/android"
    android:src="@drawable/ic_launcher_mark"
    android:tint="@color/app_icon_ink" />
"""

# variant file name -> (background drawable, foreground drawable)
VARIANTS = {
    "ic_launcher": ("app_icon_original_background", "ic_launcher_mark"),
    "ic_launcher_night": ("app_icon_night_background", "ic_launcher_mark"),
    "ic_launcher_day": ("app_icon_day_background", "ic_launcher_mark_ink"),
    "ic_launcher_aurora": ("app_icon_aurora_background", "ic_launcher_mark"),
    "ic_launcher_mono": ("app_icon_mono_background", "ic_launcher_mark_ink"),
}


def mark_mask() -> Image.Image:
    """The note of the logo, as an alpha mask cropped to its box.

    The logo is a transparent master, so its own alpha is the mark: reading the
    white pixels is what the old ring artwork needed and would now find none.
    """
    logo = Image.open(LOGO).convert("RGBA")
    mask = logo.getchannel("A").point(lambda value: 255 if value > 128 else 0)
    box = mask.getbbox()
    if box is None:
        raise SystemExit(f"no mark found in {LOGO}")
    return mask.crop(box)


def write_mark() -> None:
    mask = mark_mask()
    # `painterResource` only loads vector XML or a raster, so the ink mark is a
    # recoloured raster too: a `<bitmap android:tint>` wrapper crashes the
    # launcher-icon picker and the onboarding logo it paints.
    ink = (int(INK[3:5], 16), int(INK[5:7], 16), int(INK[7:9], 16), 255)
    for name, scale in DENSITIES.items():
        canvas = round(CANVAS_DP * scale)
        size = round(MARK_DP * scale)
        for file_name, colour in (("ic_launcher_mark.png", (255, 255, 255, 255)), ("ic_launcher_mark_ink.png", ink)):
            layer = Image.new("RGBA", (canvas, canvas), (255, 255, 255, 0))
            paint = Image.new("RGBA", (size, size), colour)
            # Pasting through the scaled mask keeps the artwork's antialiased edge.
            layer.paste(paint, ((canvas - size) // 2, (canvas - size) // 2), mask.resize((size, size), Image.LANCZOS))
            target = RES / f"drawable-{name}" / file_name
            target.parent.mkdir(parents=True, exist_ok=True)
            layer.save(target, optimize=True)
            print(f"wrote {target.relative_to(REPO_ROOT)}")


def write_backgrounds() -> None:
    (RES / "drawable").mkdir(parents=True, exist_ok=True)
    for name, (start, end) in {
        "app_icon_original_background": GRADIENT_A,
        "app_icon_aurora_background": GRADIENT_AURORA,
    }.items():
        (RES / "drawable" / f"{name}.xml").write_text(
            GRADIENT_BACKGROUND.format(canvas=CANVAS_DP, start=start, end=end), encoding="utf-8"
        )
    for name, color in {
        "app_icon_night_background": "app_icon_night",
        "app_icon_day_background": "app_icon_day",
        "app_icon_mono_background": "app_icon_mono",
    }.items():
        (RES / "drawable" / f"{name}.xml").write_text(
            SOLID_BACKGROUND.format(canvas=CANVAS_DP, color=color), encoding="utf-8"
        )
    (RES / "drawable" / "ic_launcher_mark_ink.xml").unlink(missing_ok=True)


def write_variants() -> None:
    for folder, template in (("mipmap-anydpi-v26", ADAPTIVE), ("mipmap-anydpi", LEGACY)):
        directory = RES / folder
        directory.mkdir(parents=True, exist_ok=True)
        for variant, (background, foreground) in VARIANTS.items():
            (directory / f"{variant}.xml").write_text(
                template.format(background=background, foreground=foreground), encoding="utf-8"
            )


def main() -> None:
    write_mark()
    write_backgrounds()
    write_variants()
    print("icon family written")


if __name__ == "__main__":
    main()
