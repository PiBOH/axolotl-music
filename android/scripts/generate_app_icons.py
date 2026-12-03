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


IOS_DIR = REPO_ROOT / "android" / "iosApp" / "Assets.xcassets"
FLATPAK = REPO_ROOT / "android" / "flatpak"
GRADIENT_SOURCES = REPO_ROOT / "android" / "assets" / "app-icons" / "gradient"
DESKTOP_RES = REPO_ROOT / "android" / "desktopApp" / "src" / "desktopMain" / "resources"
TV_BANNER = RES / "mipmap-xhdpi" / "tv_banner.png"

# The nine iOS alternate icons, over backgrounds drawn from the same palette as
# the Android variants. iOS masks the square itself and forbids transparency.
IOS_STYLES = {
    "AppIcon": ("gradient", (255, 83, 104), (107, 61, 232)),
    "ARCTIC_HAZE": ("solid", (207, 230, 245)),
    "GRADIENT": ("gradient", (255, 168, 96), (150, 120, 255)),
    "LAVENDER_LEAP": ("solid", (205, 184, 240)),
    "METROMALLOW": ("solid", (246, 198, 208)),
    "PRIDE_SPECIAL": ("rainbow",),
    "STATIC": ("solid", (74, 74, 74)),
    "ZENITH_BLACK": ("solid", (0, 0, 0)),
    "ZENITH_WHITE": ("solid", (255, 255, 255)),
}


def trimmed_logo() -> Image.Image:
    """The logo's own pixels, cropped to the mark (no empty margin)."""
    logo = Image.open(LOGO).convert("RGBA")
    box = logo.getchannel("A").getbbox()
    if box is None:
        raise SystemExit(f"no mark found in {LOGO}")
    return logo.crop(box)


def fitted(mark: Image.Image, canvas: int, share: float) -> Image.Image:
    """The mark centred on a transparent square, `share` of the canvas at most."""
    target = max(1, round(canvas * share))
    scale = min(target / mark.width, target / mark.height)
    resized = mark.resize(
        (max(1, round(mark.width * scale)), max(1, round(mark.height * scale))), Image.LANCZOS
    )
    out = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
    out.alpha_composite(resized, ((canvas - resized.width) // 2, (canvas - resized.height) // 2))
    return out


def vertical_gradient(size: tuple[int, int], top: tuple[int, ...], bottom: tuple[int, ...]) -> Image.Image:
    width, height = size
    image = Image.new("RGB", size)
    for y in range(height):
        t = y / max(1, height - 1)
        image.paste(tuple(round(a + (b - a) * t) for a, b in zip(top, bottom)), (0, y, width, y + 1))
    return image


def rainbow(size: tuple[int, int]) -> Image.Image:
    width, height = size
    stops = [(255, 94, 159), (255, 168, 96), (255, 226, 102), (110, 220, 160), (96, 170, 255), (150, 120, 255)]
    image = Image.new("RGB", size)
    for x in range(width):
        t = x / max(1, width - 1) * (len(stops) - 1)
        index = min(int(t), len(stops) - 2)
        local = t - index
        image.paste(
            tuple(round(a + (b - a) * local) for a, b in zip(stops[index], stops[index + 1])),
            (x, 0, x + 1, height),
        )
    return image


def svg_wrapper(image: Image.Image) -> str:
    import base64
    import io

    buffer = io.BytesIO()
    image.save(buffer, format="PNG", optimize=True)
    payload = base64.b64encode(buffer.getvalue()).decode("ascii")
    return (
        '<?xml version="1.0" encoding="UTF-8"?>\n'
        '<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" '
        f'width="{image.width}" height="{image.height}" viewBox="0 0 {image.width} {image.height}">\n'
        f'  <image width="{image.width}" height="{image.height}" '
        f'xlink:href="data:image/png;base64,{payload}"/>\n'
        "</svg>\n"
    )


def write_ios_icons() -> None:
    """Every iOS alternate icon, opaque as the platform requires."""
    mark = trimmed_logo()
    for name, style in IOS_STYLES.items():
        directory = IOS_DIR / f"{name}.appiconset"
        if not directory.is_dir():
            print(f"skipped {name}: no appiconset")
            continue
        kind = style[0]
        if kind == "solid":
            background = Image.new("RGB", (1024, 1024), style[1])
        elif kind == "gradient":
            background = vertical_gradient((1024, 1024), style[1], style[2])
        else:
            background = rainbow((1024, 1024))
        icon = background.convert("RGBA")
        icon.alpha_composite(fitted(mark, 1024, 0.66))
        icon.convert("RGB").save(directory / "AppIcon.png", optimize=True)
        print(f"wrote iosApp/Assets.xcassets/{name}.appiconset/AppIcon.png")


def write_tv_banner() -> None:
    """The Android TV banner: the same mark on the dark brand gradient."""
    mark = trimmed_logo()
    banner = vertical_gradient((320, 180), (26, 16, 36), (11, 11, 16)).convert("RGBA")
    height = 128
    scale = height / mark.height
    resized = mark.resize((round(mark.width * scale), height), Image.LANCZOS)
    banner.alpha_composite(resized, ((banner.width - resized.width) // 2, (banner.height - height) // 2))
    TV_BANNER.parent.mkdir(parents=True, exist_ok=True)
    banner.convert("RGB").save(TV_BANNER, optimize=True)
    print("wrote androidApp/src/main/res/mipmap-xhdpi/tv_banner.png")


def write_flatpak_icons() -> None:
    """The Flatpak icon set, PNG and SVG from the same master."""
    mark = trimmed_logo()
    icon = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    icon.alpha_composite(fitted(mark, 512, 0.8))
    icon.save(FLATPAK / "com.piboh.axolotl.desktop.png", optimize=True)
    (FLATPAK / "com.piboh.axolotl.desktop.svg").write_text(svg_wrapper(icon), encoding="utf-8")
    print("wrote android/flatpak/com.piboh.axolotl.desktop.{png,svg}")


def write_gradient_sources() -> None:
    """The documented alternate-icon sources, rebuilt from the same mark."""
    mark = fitted(trimmed_logo(), 512, 52 / 108)
    background = vertical_gradient((512, 512), (255, 168, 96), (150, 120, 255)).convert("RGBA")
    full = background.copy()
    full.alpha_composite(mark)
    ink = Image.new("RGBA", (512, 512), (16, 18, 26, 0))
    ink.putalpha(mark.getchannel("A"))
    for name, image in (
        ("background", background),
        ("foreground", mark),
        ("monochrome", ink),
        ("full", full),
    ):
        (GRADIENT_SOURCES / f"{name}.svg").write_text(svg_wrapper(image), encoding="utf-8")
        print(f"wrote android/assets/app-icons/gradient/{name}.svg")


COVERS = REPO_ROOT / "android" / "shared" / "src" / "commonMain" / "composeResources" / "drawable"
COVER_STYLES = {
    "library_cover_cached": ((255, 120, 170), (120, 90, 240)),
    "library_cover_downloaded": ((80, 200, 170), (40, 120, 220)),
    "library_cover_episodes_for_later": ((255, 180, 90), (220, 80, 140)),
    "library_cover_liked": ((255, 94, 159), (150, 60, 200)),
    "library_cover_podcasts": ((120, 170, 255), (60, 90, 200)),
    "library_cover_top100": ((255, 210, 90), (230, 90, 90)),
    "library_cover_uploaded": ((170, 220, 120), (60, 150, 120)),
}


def write_library_covers() -> None:
    """The builtin playlist covers: the project's own mark on brand gradients.

    These shipped as the imported artwork; they are drawn here from the same
    mark as every other icon, so no cover in the app is someone else's image.
    """
    mark = trimmed_logo()
    for name, (top, bottom) in COVER_STYLES.items():
        cover = vertical_gradient((512, 512), top, bottom).convert("RGBA")
        cover.alpha_composite(fitted(mark, 512, 0.5))
        cover.save(COVERS / f"{name}.webp", "WEBP", quality=92, method=6)
        print(f"wrote shared/.../drawable/{name}.webp")


def copy_packaging_icons() -> None:
    """The JVM desktop module packages the same .ico/.icns the desktop uses."""
    for name in ("logo_axolotl.ico", "logo_axolotl.icns"):
        source = LOGO.parent / name
        target = DESKTOP_RES / (name.replace("logo_axolotl", "logo"))
        if not source.is_file():
            print(f"skipped {target.name}: {source} is missing")
            continue
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(source.read_bytes())
        print(f"wrote android/desktopApp/src/desktopMain/resources/{target.name}")


def main() -> None:
    write_mark()
    write_backgrounds()
    write_variants()
    write_ios_icons()
    write_tv_banner()
    write_flatpak_icons()
    write_gradient_sources()
    write_library_covers()
    copy_packaging_icons()
    print("icon family written")


if __name__ == "__main__":
    main()
