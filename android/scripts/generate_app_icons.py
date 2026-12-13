#!/usr/bin/env python3
"""Draw the Axolotl Music icon family from the project's dark logo.

Two files in the repository root, both supplied by the owner and never edited:
`logo.png` is the square logo on its own background (the icon's background
colour and the About screen's picture), and `logo_nobg.png` is the same picture
with the background already removed, used as given for the launcher foreground.

The app ships **one** launcher icon. There are no alternate icons and no picker:
the owner asked for a single mark, so `VARIANTS` holds one entry and every
background, silhouette and preview the alternates needed is no longer written.

The artwork is not knocked out of its background and no light-theme twin is
derived from it. Two technical layers are still needed because Android asks for
them, and both are derived by reading the master's own pixels:

* the launcher foreground is the master itself, full bleed, so a launcher mask
  only ever crops the dark margin around the artwork;
* a monochrome layer (the adaptive icon's, and the themed icon the system
  draws) is the master's luminance as an alpha mask, which is what a
  single-colour layer is by definition.

The same master is written as the About screen's logo, so the mark in the app
and the icon on the launcher are one picture.

Nothing here reads a file from another music player.
Run from anywhere:  python android/scripts/generate_app_icons.py
"""

from __future__ import annotations

from pathlib import Path

from PIL import Image

REPO_ROOT = Path(__file__).resolve().parents[2]
MASTER = REPO_ROOT / "logo.png"
# The same picture with its background already removed by the owner. It is used
# as given for the launcher foreground and its alpha is the monochrome layer.
ARTWORK = REPO_ROOT / "logo_nobg.png"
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
ABOUT_LOGO = REPO_ROOT / "android" / "shared" / "src" / "commonMain" / "composeResources" / "drawable" / "logo.png"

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
# One icon, one entry. A second variant would need its own alias, its own
# background and its own preview, and the app no longer supports alternate icons.
VARIANTS = {
    "ic_launcher": ("app_icon_original_background", "@drawable/ic_launcher_mark"),
}


def master() -> Image.Image:
    """The supplied square logo, opaquely, exactly as it is on disk."""
    image = Image.open(MASTER).convert("RGBA")
    if image.getchannel("A").getextrema()[0] < 255:
        raise SystemExit(f"{MASTER} is not opaque; it is the icon's background and the About logo")
    return image


def artwork() -> Image.Image:
    """The owner's cut-out logo, used as given.

    The transparent file is the same picture, in the same 548 px frame, with the
    background already removed by the owner. Nothing here removes a background
    again: the file is scaled as a whole, so its proportions and its own margin
    are exactly the ones in `logo.png`.
    """
    image = Image.open(ARTWORK).convert("RGBA")
    if image.size != Image.open(MASTER).size:
        raise SystemExit(f"{ARTWORK.name} and {MASTER.name} must share the same frame")
    if image.getchannel("A").getbbox() is None:
        raise SystemExit(f"{ARTWORK} draws nothing")
    return image


def silhouette() -> Image.Image:
    """The cut-out's own alpha channel, cropped to the artwork.

    A monochrome launcher layer is a shape, not a picture. The owner's file
    already carries that shape, so this reads it instead of guessing one from
    luminance.
    """
    mask = artwork().getchannel("A")
    box = mask.getbbox()
    if box is None:
        raise SystemExit(f"no artwork found in {ARTWORK}")
    return mask.crop(box)


def background_colour() -> tuple[int, int, int]:
    """The master's own corner, so a launcher background matches the artwork."""
    image = master().convert("RGB")
    pixels = [image.getpixel(p) for p in ((0, 0), (image.width - 1, 0), (0, image.height - 1))]
    return tuple(round(sum(channel) / len(pixels)) for channel in zip(*pixels))


def write_mark() -> None:
    logo = artwork()
    mask = silhouette()
    for name, scale in DENSITIES.items():
        canvas = round(CANVAS_DP * scale)
        # The foreground is the owner's cut-out, whole: a square frame scaled to
        # a square canvas keeps the artwork's proportions and its own margin.
        target = RES / f"drawable-{name}" / "ic_launcher_mark.png"
        target.parent.mkdir(parents=True, exist_ok=True)
        logo.resize((canvas, canvas), Image.LANCZOS).save(target, optimize=True)
        print(f"wrote {target.relative_to(REPO_ROOT)}")
        for file_name, colour in (("ic_launcher_mark_mono.png", (255, 255, 255, 255)),):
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
    colours = RES / "values" / "colors.xml"
    entries = {
        "app_icon_original": f"#{red:02X}{green:02X}{blue:02X}",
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


def write_about_logo() -> None:
    """The About screen's mark: the master itself, at 512 px like the icon."""
    ABOUT_LOGO.parent.mkdir(parents=True, exist_ok=True)
    master().resize((512, 512), Image.LANCZOS).save(ABOUT_LOGO, optimize=True)
    print(f"wrote {ABOUT_LOGO.relative_to(REPO_ROOT).as_posix()}")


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


def main() -> None:
    write_mark()
    write_backgrounds()
    write_variants()
    write_ios_icons()
    write_tv_banner()
    write_flatpak_icons()
    write_library_covers()
    write_about_logo()
    print("icon family written")


if __name__ == "__main__":
    main()
