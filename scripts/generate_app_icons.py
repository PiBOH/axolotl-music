#!/usr/bin/env python3
"""Draw the Axolotl Music icon family from the project's dark logo.

The single source is `icon_dark.png` in the repository root: our own artwork,
supplied as an opaque dark square. It is never edited here - the file on disk
stays byte for byte what the owner provided.

There is no transparency pass. The artwork is not knocked out of its background
and no light-theme twin is derived from it: the icon family is the dark logo.
Two technical copies are still needed because the platforms ask for them, and
both are derived by reading the master's own pixels:

* the launcher foreground is the master itself, full bleed, so a launcher mask
  only ever crops the dark margin around the artwork;
* a monochrome layer (the adaptive icon's, the tray and the silhouettes used on
  the lighter alternate backgrounds) is the master's luminance as an alpha mask,
  which is what a single-colour layer is by definition.

Nothing here reads a file from another music player.
Run from anywhere:  python android/scripts/generate_app_icons.py
"""

from __future__ import annotations

from pathlib import Path

from PIL import Image

REPO_ROOT = Path(__file__).resolve().parents[2]
MASTER = REPO_ROOT / "icon_dark.png"
RES = REPO_ROOT / "android" / "androidApp" / "src" / "main" / "res"

# Adaptive icons draw a 108dp canvas; the artwork sits inside the safe zone, so
# every launcher mask keeps it whole.
CANVAS_DP = 108
DENSITIES = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}

NIGHT = "#FF0B0B10"
DAY = "#FFFFFFFF"
MONO = "#FFE7E9EE"
INK = "#FF10121A"

# Luminance thresholds for the silhouette: below the lower bound is the master's
# own dark background, above the upper bound is the artwork, in between is the
# antialiased edge between the two.
SILHOUETTE_FLOOR = 30
SILHOUETTE_CEILING = 96

ADAPTIVE = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/{background}" />
    <foreground android:drawable="{foreground}" />
    <monochrome android:drawable="@drawable/ic_launcher_mark_mono" />
</adaptive-icon>
"""

LEGACY = """<?xml version="1.0" encoding="utf-8"?>
<!-- Launchers before API 26 cannot mask adaptive icons, so stack the same layers. -->
<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:drawable="@drawable/{background}" />
    <item android:drawable="{foreground}" />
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

# variant file name -> (background drawable, foreground drawable)
# The default variant is the supplied dark logo, full bleed. The alternates put
# its silhouette on the backgrounds the picker offers: with one dark artwork
# there is no second colourway to draw, so the alternates are tone-on-tone.
VARIANTS = {
    "ic_launcher": ("app_icon_original_background", "@drawable/ic_launcher_mark"),
    "ic_launcher_night": ("app_icon_night_background", "@drawable/ic_launcher_mark_mono"),
    "ic_launcher_day": ("app_icon_day_background", "@drawable/ic_launcher_mark_ink"),
    "ic_launcher_aurora": ("app_icon_aurora_background", "@drawable/ic_launcher_mark_mono"),
    "ic_launcher_mono": ("app_icon_mono_background", "@drawable/ic_launcher_mark_ink"),
}


def master() -> Image.Image:
    """The supplied dark artwork, opaquely, exactly as it is on disk."""
    image = Image.open(MASTER).convert("RGBA")
    if image.getchannel("A").getextrema()[0] < 255:
        raise SystemExit(f"{MASTER} is not opaque; the icon family is the dark logo only")
    return image


def silhouette() -> Image.Image:
    """The artwork as an alpha mask, read from the master's own luminance.

    A monochrome launcher layer is a shape, not a picture: this is the smallest
    copy that lets the platform tint it, and it is computed, not drawn.
    """
    image = master().convert("L")
    span = max(1, SILHOUETTE_CEILING - SILHOUETTE_FLOOR)
    mask = image.point(
        lambda value: 0
        if value <= SILHOUETTE_FLOOR
        else (255 if value >= SILHOUETTE_CEILING else round((value - SILHOUETTE_FLOOR) * 255 / span))
    )
    box = mask.getbbox()
    if box is None:
        raise SystemExit(f"no artwork found in {MASTER}")
    return mask.crop(box)


def background_colour() -> tuple[int, int, int]:
    """The master's own corner, so a launcher background matches the artwork."""
    image = master().convert("RGB")
    pixels = [image.getpixel(p) for p in ((0, 0), (image.width - 1, 0), (0, image.height - 1))]
    return tuple(round(sum(channel) / len(pixels)) for channel in zip(*pixels))


def write_mark() -> None:
    artwork = master()
    mask = silhouette()
    ink = (int(INK[3:5], 16), int(INK[5:7], 16), int(INK[7:9], 16), 255)
    for name, scale in DENSITIES.items():
        canvas = round(CANVAS_DP * scale)
        # The foreground is the master itself: no knockout, no padding, the
        # launcher mask only reaches the dark margin.
        target = RES / f"drawable-{name}" / "ic_launcher_mark.png"
        target.parent.mkdir(parents=True, exist_ok=True)
        artwork.resize((canvas, canvas), Image.LANCZOS).save(target, optimize=True)
        print(f"wrote {target.relative_to(REPO_ROOT)}")
        for file_name, colour in (("ic_launcher_mark_mono.png", (255, 255, 255, 255)), ("ic_launcher_mark_ink.png", ink)):
            layer = Image.new("RGBA", (canvas, canvas), (255, 255, 255, 0))
            paint = Image.new("RGBA", (canvas, canvas), colour)
            layer.paste(paint, (0, 0), mask.resize((canvas, canvas), Image.LANCZOS))
            target = RES / f"drawable-{name}" / file_name
            layer.save(target, optimize=True)
            print(f"wrote {target.relative_to(REPO_ROOT)}")


def write_backgrounds() -> None:
    red, green, blue = background_colour()
    (RES / "drawable").mkdir(parents=True, exist_ok=True)
    # `app_icon_original_background` is only read by launchers that cannot mask
    # an adaptive icon: the foreground covers it, and it matches the artwork's
    # own dark margin so the two never show a seam.
    (RES / "drawable" / "app_icon_original_background.xml").write_text(
        SOLID_BACKGROUND.format(canvas=CANVAS_DP, color="app_icon_original"),
        encoding="utf-8",
    )
    (RES / "drawable" / "app_icon_aurora_background.xml").write_text(
        GRADIENT_BACKGROUND.format(canvas=CANVAS_DP, start="#FF7A3BF2", end="#FF22D3EE"),
        encoding="utf-8",
    )
    for name, color in {
        "app_icon_night_background": "app_icon_night",
        "app_icon_day_background": "app_icon_day",
        "app_icon_mono_background": "app_icon_mono",
    }.items():
        (RES / "drawable" / f"{name}.xml").write_text(
            SOLID_BACKGROUND.format(canvas=CANVAS_DP, color=color), encoding="utf-8"
        )
    colours = RES / "values" / "colors.xml"
    entries = {
        "app_icon_original": f"#{red:02X}{green:02X}{blue:02X}",
        "app_icon_night": "#0B0B10",
        "app_icon_day": "#FFFFFF",
        "app_icon_mono": "#E7E9EE",
        "app_icon_ink": "#10121A",
    }
    if colours.is_file():
        text = colours.read_text(encoding="utf-8")
        for name, value in entries.items():
            if f'name="{name}"' not in text:
                text = text.replace(
                    "</resources>",
                    f'    <color name="{name}">{value}</color>\n</resources>',
                )
        if 'name="app_icon_original"' in text and f">{entries['app_icon_original']}<" not in text:
            import re

            text = re.sub(
                r'(<color name="app_icon_original">)#[0-9A-Fa-f]{6,8}(</color>)',
                rf"\g<1>{entries['app_icon_original']}\g<2>",
                text,
            )
        colours.write_text(text, encoding="utf-8")
    else:
        body = "\n".join(f'    <color name="{name}">{value}</color>' for name, value in entries.items())
        colours.write_text(
            '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n' + body + "\n</resources>\n",
            encoding="utf-8",
        )
    print("wrote drawable backgrounds and values/colors.xml")


def write_variants() -> None:
    for folder, template in (("mipmap-anydpi-v26", ADAPTIVE), ("mipmap-anydpi", LEGACY)):
        directory = RES / folder
        directory.mkdir(parents=True, exist_ok=True)
        for variant, (background, foreground) in VARIANTS.items():
            (directory / f"{variant}.xml").write_text(
                template.format(background=background, foreground=foreground), encoding="utf-8"
            )
    print("wrote mipmap-anydpi(-v26) adaptive and legacy icons")


IOS_DIR = REPO_ROOT / "android" / "iosApp" / "Assets.xcassets"
FLATPAK = REPO_ROOT / "android" / "flatpak"
GRADIENT_SOURCES = REPO_ROOT / "android" / "assets" / "app-icons" / "gradient"
DESKTOP_RES = REPO_ROOT / "android" / "desktopApp" / "src" / "desktopMain" / "resources"
TV_BANNER = RES / "mipmap-xhdpi" / "tv_banner.png"

# The nine iOS alternate icons. iOS forbids transparency, so each one is an
# opaque square: the default icon is the master, the alternates are its
# silhouette over a background drawn here.
IOS_STYLES = {
    "AppIcon": ("master",),
    "ARCTIC_HAZE": ("solid", (207, 230, 245), "ink"),
    "GRADIENT": ("gradient", (255, 168, 96), (150, 120, 255), "mono"),
    "LAVENDER_LEAP": ("solid", (205, 184, 240), "ink"),
    "METROMALLOW": ("solid", (246, 198, 208), "ink"),
    "PRIDE_SPECIAL": ("rainbow",),
    "STATIC": ("solid", (74, 74, 74), "mono"),
    "ZENITH_BLACK": ("solid", (0, 0, 0), "mono"),
    "ZENITH_WHITE": ("solid", (255, 255, 255), "ink"),
}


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


def tinted_silhouette(size: int, colour: tuple[int, ...]) -> Image.Image:
    layer = Image.new("RGBA", (size, size), (255, 255, 255, 0))
    layer.paste(Image.new("RGBA", (size, size), colour), (0, 0), silhouette().resize((size, size), Image.LANCZOS))
    return layer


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
    """Every iOS icon, opaque as the platform requires."""
    artwork = master()
    ink = (16, 18, 26, 255)
    for name, style in IOS_STYLES.items():
        directory = IOS_DIR / f"{name}.appiconset"
        if not directory.is_dir():
            print(f"skipped {name}: no appiconset")
            continue
        kind = style[0]
        if kind == "master":
            icon = artwork.resize((1024, 1024), Image.LANCZOS).convert("RGB")
        else:
            colour = style[-1] if len(style) > 2 else "mono"
            if kind == "solid":
                background = Image.new("RGB", (1024, 1024), style[1])
            elif kind == "gradient":
                background = vertical_gradient((1024, 1024), style[1], style[2])
            else:
                background = rainbow((1024, 1024))
            icon = background.convert("RGBA")
            icon.alpha_composite(tinted_silhouette(1024, ink if colour == "ink" else (255, 255, 255, 255)))
            icon = icon.convert("RGB")
        icon.save(directory / "AppIcon.png", optimize=True)
        print(f"wrote iosApp/Assets.xcassets/{name}.appiconset/AppIcon.png")


def write_tv_banner() -> None:
    """The Android TV banner: the dark logo centred on its own background."""
    red, green, blue = background_colour()
    banner = Image.new("RGB", (320, 180), (red, green, blue))
    height = 128
    artwork = master()
    scale = height / artwork.height
    resized = artwork.resize((round(artwork.width * scale), height), Image.LANCZOS)
    banner.paste(resized.convert("RGB"), ((banner.width - resized.width) // 2, (banner.height - height) // 2))
    TV_BANNER.parent.mkdir(parents=True, exist_ok=True)
    banner.save(TV_BANNER, optimize=True)
    print("wrote androidApp/src/main/res/mipmap-xhdpi/tv_banner.png")


def write_flatpak_icons() -> None:
    """The Flatpak icon set, PNG and SVG from the same master."""
    icon = master().resize((512, 512), Image.LANCZOS)
    icon.save(FLATPAK / "com.piboh.axolotl.desktop.png", optimize=True)
    (FLATPAK / "com.piboh.axolotl.desktop.svg").write_text(svg_wrapper(icon), encoding="utf-8")
    print("wrote android/flatpak/com.piboh.axolotl.desktop.{png,svg}")


def write_gradient_sources() -> None:
    """The documented alternate-icon sources, rebuilt from the same master."""
    red, green, blue = background_colour()
    background = Image.new("RGBA", (512, 512), (red, green, blue, 255))
    foreground = master().resize((512, 512), Image.LANCZOS)
    monochrome = tinted_silhouette(512, (16, 18, 26, 255))
    for name, image in (
        ("background", background),
        ("foreground", foreground),
        ("monochrome", monochrome),
        ("full", foreground),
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

    The silhouette is used rather than the square artwork, so a cover keeps the
    gradient behind it instead of carrying a second dark background.
    """
    for name, (top, bottom) in COVER_STYLES.items():
        cover = vertical_gradient((512, 512), top, bottom).convert("RGBA")
        cover.alpha_composite(tinted_silhouette(512, (255, 255, 255, 255)).resize((256, 256), Image.LANCZOS), (128, 128))
        cover.save(COVERS / f"{name}.webp", "WEBP", quality=92, method=6)
        print(f"wrote shared/.../drawable/{name}.webp")


def copy_packaging_icons() -> None:
    """The JVM desktop module's packaging icons, written from the same master.

    `desktop/icons/` belongs to the desktop edition and is never edited from
    this branch, so the .ico/.icns this module packages are built here instead
    of being copied from a file this branch does not own.
    """
    artwork = master().resize((256, 256), Image.LANCZOS)
    sizes = [16, 24, 32, 48, 64, 128, 256]
    ico = DESKTOP_RES / "logo.ico"
    ico.parent.mkdir(parents=True, exist_ok=True)
    artwork.save(ico, format="ICO", sizes=[(s, s) for s in sizes])
    print("wrote android/desktopApp/src/desktopMain/resources/logo.ico")
    icns = DESKTOP_RES / "logo.icns"
    try:
        artwork.save(icns, format="ICNS")
        print("wrote android/desktopApp/src/desktopMain/resources/logo.icns")
    except (ValueError, OSError) as error:  # Pillow without ICNS write support
        print(f"skipped logo.icns: {error}")
    png = DESKTOP_RES / "logo.png"
    master().save(png, optimize=True)
    print("wrote android/desktopApp/src/desktopMain/resources/logo.png")
    # The module's window artwork reads `logo.svg`; it is the same master, wrapped
    # so no file in the packaged resources still draws the previous logo.
    svg = DESKTOP_RES / "logo.svg"
    svg.write_text(svg_wrapper(master().resize((512, 512), Image.LANCZOS)), encoding="utf-8")
    print("wrote android/desktopApp/src/desktopMain/resources/logo.svg")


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
