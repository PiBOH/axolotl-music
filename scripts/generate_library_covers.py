#!/usr/bin/env python3
"""Draw the builtin library covers from the master logo.png.

The repository root logo.png is the single source; its alpha bounds are cropped
and the mark is centred on each cover's brand gradient. Nothing else is read.

Run from anywhere:  python scripts/generate_library_covers.py
"""

from pathlib import Path

from PIL import Image, ImageFilter

REPO_ROOT = Path(__file__).resolve().parents[1]
MASTER = REPO_ROOT / "logo.png"
COVERS = REPO_ROOT / "shared" / "src" / "commonMain" / "composeResources" / "drawable"
COVER_STYLES = {
    "library_cover_cached": ((255, 120, 170), (120, 90, 240)),
    "library_cover_downloaded": ((80, 200, 170), (40, 120, 220)),
    "library_cover_episodes_for_later": ((255, 180, 90), (220, 80, 140)),
    "library_cover_liked": ((255, 94, 159), (150, 60, 200)),
    "library_cover_podcasts": ((120, 170, 255), (60, 90, 200)),
    "library_cover_top100": ((255, 210, 90), (230, 90, 90)),
    "library_cover_uploaded": ((170, 220, 120), (60, 150, 120)),
}
SIZE = 512
MARK_HEIGHT = 300


def vertical_gradient(top, bottom):
    image = Image.new("RGB", (SIZE, SIZE))
    for y in range(SIZE):
        t = y / (SIZE - 1)
        image.paste(tuple(round(a + (b - a) * t) for a, b in zip(top, bottom)), (0, y, SIZE, y + 1))
    return image.convert("RGBA")


def master_mark():
    artwork = Image.open(MASTER).convert("RGBA")
    box = artwork.getchannel("A").getbbox()
    if box is None:
        raise SystemExit(f"no artwork found in {MASTER}")
    mark = artwork.crop(box)
    width = round(mark.width * MARK_HEIGHT / mark.height)
    return mark.resize((width, MARK_HEIGHT), Image.LANCZOS)


def main():
    mark = master_mark()
    x = (SIZE - mark.width) // 2
    y = (SIZE - mark.height) // 2
    shadow_mark = Image.new("RGBA", mark.size, (0, 0, 0, 255))
    shadow_mark.putalpha(mark.getchannel("A").point(lambda value: int(value * 0.35)))
    for name, (top, bottom) in COVER_STYLES.items():
        cover = vertical_gradient(top, bottom)
        shadow = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
        shadow.paste(shadow_mark, (x, y + 10), shadow_mark)
        cover.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(14)))
        cover.alpha_composite(mark, (x, y))
        target = COVERS / f"{name}.webp"
        cover.convert("RGB").save(target, "WEBP", quality=92, method=6)
        print(f"wrote {target.relative_to(REPO_ROOT)}")


if __name__ == "__main__":
    main()
