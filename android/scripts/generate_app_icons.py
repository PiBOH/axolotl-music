#!/usr/bin/env python3
"""Draw the Axolotl Music icon family from the project's dark logo.

The single source is `logo.png` in the repository root, supplied by the owner and
never edited: the mark on its own transparent background. Nothing here removes a
background, because the file has none.

The app ships **one** launcher icon. There are no alternate icons and no picker:
the owner asked for a single mark, so `VARIANTS` holds one entry and every
background, silhouette and preview the alternates needed is no longer written.

The artwork is not knocked out of its background and no light-theme twin is
derived from it. Two technical layers are still needed because Android asks for
them, and both are derived by reading the master's own pixels:

* the launcher foreground scales the master mark into the adaptive safe zone,
  centred, so a launcher mask never crops it;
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
# Two transparent masters, supplied by the owner as `logos/<N>/logo.png`. Their
# alpha is the mark and the monochrome layer; their background is never painted
# by this script.
MASTER = REPO_ROOT / "logos" / "1" / "logo.png"
# The second selectable logo (launcher alias MainActivityNew, in-app logo2).
ALT_MASTER = REPO_ROOT / "logos" / "2" / "logo.png"
# The launcher still needs a solid tile behind the mark, and the master has no
# background of its own, so the tile is this project's dark: the colour the icon
# carried before the artwork arrived without one.
ICON_BACKGROUND = (11, 11, 16)
RES = REPO_ROOT / "android" / "androidApp" / "src" / "main" / "res"

# Adaptive icons draw a 108dp canvas and mask the middle 72dp; the platform's
# safe zone is a 66dp circle. Scaling the mark to 48 % of the canvas keeps its
# furthest pixel inside that circle for both logos (measured radius <= 33 dp),
# so every mask keeps it whole without cropping.
CANVAS_DP = 108
SAFE_FRACTION = 0.48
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
    <monochrome android:drawable="{monochrome}" />
</adaptive-icon>
"""
ABOUT_LOGO = REPO_ROOT / "android" / "shared" / "src" / "commonMain" / "composeResources" / "drawable" / "logo.png"
ABOUT_LOGO_2 = REPO_ROOT / "android" / "shared" / "src" / "commonMain" / "composeResources" / "drawable" / "logo2.png"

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

# variant file name -> (background, foreground, monochrome, master, mark, mono, colour)
# The default variant is the supplied logo, full bleed. The second is the
# owner's alternate logo2 mark on its white tile.
VARIANTS = {
    "ic_launcher": (
        "app_icon_original_background",
        "@drawable/ic_launcher_mark",
        "@drawable/ic_launcher_mark_mono",
        MASTER,
        "ic_launcher_mark",
        "ic_launcher_mark_mono",
        "app_icon_original",
    ),
    "ic_launcher_new": (
        "app_icon_new_background",
        "@drawable/ic_launcher_mark_new",
        "@drawable/ic_launcher_mark_new_mono",
        ALT_MASTER,
        "ic_launcher_mark_new",
        "ic_launcher_mark_new_mono",
        "app_icon_new",
    ),
}


def artwork(master: Path = MASTER) -> Image.Image:
    """The owner's logo, on its own transparent background, used as given.

    Nothing here removes a background: the file already has none, so it is
    cropped to the pixels it actually draws and scaled as one piece.
    """
    image = Image.open(master).convert("RGBA")
    if image.getchannel("A").getbbox() is None:
        raise SystemExit(f"{master} draws nothing")
    return image


def silhouette(master: Path = MASTER) -> Image.Image:
    """The cut-out's own alpha channel, cropped to the artwork.

    A monochrome launcher layer is a shape, not a picture. The owner's file
    already carries that shape, so this reads it instead of guessing one from
    luminance.
    """
    mask = artwork(master).getchannel("A")
    box = mask.getbbox()
    if box is None:
        raise SystemExit(f"no artwork found in {master}")
    return mask.crop(box)


def background_colour() -> tuple[int, int, int]:
    """The tile behind the mark, which the master does not carry."""
    return ICON_BACKGROUND


def write_mark() -> None:
    """The foreground, laid inside the adaptive icon's safe zone.

    A launcher only shows the middle 72 dp of the 108 dp canvas and masks it to
    its own shape, so the artwork is scaled as one piece, by one factor, to 48 %
    of the canvas and centred: the mark keeps its proportions from `logo.png`
    and fits inside the 66 dp safe circle without reaching past any mask.
    """
    seen = set()
    for _, _, _, master, mark_name, mono_name, _ in VARIANTS.values():
        if master in seen:
            continue
        seen.add(master)
        mark = artwork(master).crop(artwork(master).getchannel("A").getbbox())
        for name, scale in DENSITIES.items():
            canvas = round(CANVAS_DP * scale)
            inner = round(canvas * SAFE_FRACTION)
            factor = min(inner / mark.width, inner / mark.height)
            resized = mark.resize((round(mark.width * factor), round(mark.height * factor)), Image.LANCZOS)
            offset = ((canvas - resized.width) // 2, (canvas - resized.height) // 2)
            directory = RES / f"drawable-{name}"
            directory.mkdir(parents=True, exist_ok=True)
            layer = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
            layer.paste(resized, offset, resized)
            layer.save(directory / f"{mark_name}.png", optimize=True)
            print(f"wrote drawable-{name}/{mark_name}.png")
            mono = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
            mono.paste(Image.new("RGBA", resized.size, (255, 255, 255, 255)), offset, resized)
            mono.save(directory / f"{mono_name}.png", optimize=True)
            print(f"wrote drawable-{name}/{mono_name}.png")


def write_backgrounds() -> None:
    red, green, blue = background_colour()
    (RES / "drawable").mkdir(parents=True, exist_ok=True)
    entries = {
        "app_icon_original": f"#{red:02X}{green:02X}{blue:02X}",
        "app_icon_new": "#FFFFFF",
    }
    for variant, (background, _, _, _, _, _, colour) in VARIANTS.items():
        if variant == "ic_launcher_new":
            background = "app_icon_new_background"
        (RES / "drawable" / f"{background}.xml").write_text(
            SOLID_BACKGROUND.format(canvas=CANVAS_DP, color=colour),
            encoding="utf-8",
        )
    colours = RES / "values" / "colors.xml"
    if colours.is_file():
        text = colours.read_text(encoding="utf-8")
        for name, value in entries.items():
            if f'name="{name}"' not in text:
                text = text.replace(
                    "</resources>",
                    f'    <color name="{name}">{value}</color>\n</resources>',
                )
        import re

        for name, value in entries.items():
            if f'name="{name}"' in text:
                text = re.sub(
                    rf'(<color name="{name}">)#[0-9A-Fa-f]{{6,8}}(</color>)',
                    rf"\g<1>{value}\g<2>",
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
        for variant, (background, foreground, monochrome, _, _, _, _) in VARIANTS.items():
            (directory / f"{variant}.xml").write_text(
                template.format(background=background, foreground=foreground, monochrome=monochrome),
                encoding="utf-8",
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
    logo = artwork()
    ink = (16, 18, 26, 255)
    for name, style in IOS_STYLES.items():
        directory = IOS_DIR / f"{name}.appiconset"
        if not directory.is_dir():
            print(f"skipped {name}: no appiconset")
            continue
        kind = style[0]
        if kind == "master":
            # iOS forbids transparency, so the default icon is the mark over the
            # tile colour; the alternates composite their own background.
            icon = Image.new("RGBA", (1024, 1024), (*ICON_BACKGROUND, 255))
            icon.alpha_composite(logo.resize((1024, 1024), Image.LANCZOS))
            icon = icon.convert("RGB")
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
    logo = artwork()
    resized = logo.resize((height, height), Image.LANCZOS)
    banner.paste(resized, ((banner.width - height) // 2, (banner.height - height) // 2), resized)
    TV_BANNER.parent.mkdir(parents=True, exist_ok=True)
    banner.save(TV_BANNER, optimize=True)
    print("wrote androidApp/src/main/res/mipmap-xhdpi/tv_banner.png")


def write_flatpak_icons() -> None:
    """The Flatpak icon set, PNG and SVG from the same master."""
    icon = artwork().resize((512, 512), Image.LANCZOS)
    icon.save(FLATPAK / "com.piboh.axolotl.desktop.png", optimize=True)
    (FLATPAK / "com.piboh.axolotl.desktop.svg").write_text(svg_wrapper(icon), encoding="utf-8")
    print("wrote android/flatpak/com.piboh.axolotl.desktop.{png,svg}")


def write_about_logo() -> None:
    """The in-app logos: the owner's transparency, one file per selectable logo.

    The About card, onboarding, share cards and playlist placeholders draw the
    selected logo through the palette, so each one needs the cut-out and not
    the square: the same picture the launcher foreground uses.
    """
    ABOUT_LOGO.parent.mkdir(parents=True, exist_ok=True)
    artwork(MASTER).resize((512, 512), Image.LANCZOS).save(ABOUT_LOGO, optimize=True)
    print(f"wrote {ABOUT_LOGO.relative_to(REPO_ROOT).as_posix()}")
    artwork(ALT_MASTER).resize((512, 512), Image.LANCZOS).save(ABOUT_LOGO_2, optimize=True)
    print(f"wrote {ABOUT_LOGO_2.relative_to(REPO_ROOT).as_posix()}")


def main() -> None:
    write_mark()
    write_backgrounds()
    write_variants()
    write_ios_icons()
    write_tv_banner()
    write_flatpak_icons()
    write_about_logo()
    print("icon family written")


if __name__ == "__main__":
    main()
