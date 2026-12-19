"""Place the iPhone simulator screenshots on captioned App Store pages.

Usage: python tools/release/app_store_screenshots.py SCREENSHOTS_DIR OUT_DIR

SCREENSHOTS_DIR holds the PNGs from the ios-simulator artifact of the ios workflow.
"""

import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parents[2]
HEADLINE_FONT = ROOT / "androidApp/src/main/res/font/red_hat_display_black.ttf"
PAGE = (234, 239, 236)
INK = (17, 20, 18)

SIZES = {
    "6.9": (1320, 2868),
    "6.3": (1206, 2622),
}

PAGES = [
    ("homecar-light", "See what your car is saying"),
    ("call-light", "Just call and ask"),
    ("freezeframe-light", "See what the car saw"),
    ("livedata-light", "Watch live data"),
    ("car-light", "Your car at a glance"),
    ("logbook-light", "Keep your car's logbook"),
    ("past-calls-light", "Every call, saved"),
    ("transcript-light", "Read any call again"),
]


def rounded(image: Image.Image, radius: int) -> Image.Image:
    mask = Image.new("L", image.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, *image.size), radius, fill=255)
    framed = Image.new("RGBA", image.size)
    framed.paste(image, (0, 0), mask)
    return framed


def page(shot: Image.Image, caption: str, size: tuple[int, int]) -> Image.Image:
    width, height = size
    canvas = Image.new("RGBA", size, PAGE + (255,))
    font = ImageFont.truetype(str(HEADLINE_FONT), round(width * 0.068))
    draw = ImageDraw.Draw(canvas)
    caption_box = draw.textbbox((0, 0), caption, font=font)
    caption_top = round(height * 0.05)
    draw.text(((width - caption_box[2]) / 2, caption_top), caption, font=font, fill=INK)

    phone_top = caption_top + caption_box[3] + round(height * 0.04)
    phone_height = height - phone_top - round(height * 0.04)
    phone_width = round(phone_height * shot.width / shot.height)
    phone = rounded(shot.convert("RGBA").resize((phone_width, phone_height), Image.LANCZOS), round(phone_width * 0.09))
    left = (width - phone_width) // 2

    shadow = Image.new("RGBA", size, (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle(
        (left, phone_top + 12, left + phone_width, phone_top + phone_height + 12),
        round(phone_width * 0.09),
        fill=(0, 0, 0, 60),
    )
    canvas = Image.alpha_composite(canvas, shadow.filter(ImageFilter.GaussianBlur(24)))
    canvas.alpha_composite(phone, (left, phone_top))
    return canvas.convert("RGB")


def main(argv: list[str]) -> int:
    if len(argv) != 3:
        print(__doc__.strip(), file=sys.stderr)
        return 2
    shots, out = Path(argv[1]), Path(argv[2])
    missing = [name for name, _ in PAGES if not (shots / f"{name}.png").is_file()]
    if missing:
        print(f"{shots} lacks: {', '.join(missing)}", file=sys.stderr)
        return 1
    for label, size in SIZES.items():
        folder = out / label
        folder.mkdir(parents=True, exist_ok=True)
        for number, (name, caption) in enumerate(PAGES, start=1):
            page(Image.open(shots / f"{name}.png"), caption, size).save(folder / f"{number}-{name}.png", optimize=True)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
