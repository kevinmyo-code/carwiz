import sys
from dataclasses import dataclass
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

USAGE = "usage: python tools/release/store_screenshots.py play|app-store SHOTS_DIR OUT_DIR"
FONTS = Path(__file__).resolve().parents[2] / "androidApp/src/main/res/font"
SMOOTH = 4

PAGE = "#EAEFEC"
INK = "#0F1513"
JADE = "#1E8469"
AMBER = "#FCE2A9"
ON_AMBER = "#2E1E00"
WHITE = "#FFFFFF"


@dataclass(frozen=True)
class Page:
    shot: str
    caption: str
    field: str
    words: str
    phone: float = 0.85


@dataclass(frozen=True)
class Store:
    pages: tuple[Page, ...]
    sizes: dict[str, tuple[int, int]]
    draws_status_bar: bool


STORES = {
    "play": Store(
        pages=(
            Page("store-home-trouble", "Engine light on?\nCall Otto.", JADE, WHITE, phone=0.8),
            Page("store-call-words", "Ask what\nthe light means", AMBER, ON_AMBER),
            Page("store-call-verdict", "He tests it\nwith you", PAGE, INK),
            Page("store-call-leak-map", "Then shows you\nwhere to look", AMBER, ON_AMBER),
            Page("store-freeze-frame", "See what\nthe car saw", JADE, WHITE),
            Page("store-live-data", "Watch the\nengine live", INK, WHITE),
            Page("store-logbook", "Every repair,\nwritten down", JADE, WHITE),
            Page("store-home-clear", "Clear the light\nonce it's fixed", AMBER, ON_AMBER, phone=0.8),
        ),
        sizes={"": (1080, 1920)},
        draws_status_bar=True,
    ),
    "app-store": Store(
        pages=(
            Page("homecar-light", "Engine light on?\nCall Otto.", JADE, WHITE),
            Page("voice-chat-light", "Ask what\nthe light means", AMBER, ON_AMBER),
            Page("gauge-light", "He watches the\nengine with you", PAGE, INK),
            Page("freezeframe-light", "See what\nthe car saw", JADE, WHITE),
            Page("livedata-light", "Watch the\nengine live", INK, WHITE),
            Page("car-light", "Know what\nto do next", AMBER, ON_AMBER),
            Page("logbook-light", "Every repair,\nwritten down", JADE, WHITE),
            Page("drive-history-light", "Look back\nat any drive", AMBER, ON_AMBER),
        ),
        sizes={"6.9": (1320, 2868), "6.3": (1206, 2622)},
        draws_status_bar=False,
    ),
}


def font(name: str, size: float) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(str(FONTS / f"{name}.ttf"), round(size))


def with_status_bar(shot: Image.Image) -> Image.Image:
    face = shot.getpixel((shot.width // 2, 2))
    ink = WHITE if sum(face[:3]) < 384 else INK
    height = round(shot.width * 0.092)
    tall = Image.new("RGB", (shot.width, shot.height + height), face[:3])
    tall.paste(shot, (0, height))
    bar = Image.new("RGB", (shot.width * SMOOTH, height * SMOOTH), face[:3])
    draw = ImageDraw.Draw(bar)
    unit = height * SMOOTH / 40
    middle = 23 * unit
    draw.text((26 * unit, middle), "9:41", font=font("red_hat_text_bold", 16 * unit), fill=ink, anchor="lm")
    right = bar.width - 26 * unit
    draw.rounded_rectangle((right - 9 * unit, middle - 7 * unit, right, middle + 7 * unit), 2 * unit, fill=ink)
    draw.rectangle((right - 6.5 * unit, middle - 9 * unit, right - 2.5 * unit, middle - 6 * unit), fill=ink)
    wifi = right - 24 * unit
    draw.pieslice((wifi - 12 * unit, middle - 6 * unit, wifi + 12 * unit, middle + 18 * unit), 225, 315, fill=ink)
    signal = right - 40 * unit
    draw.polygon([(signal - 14 * unit, middle + 6 * unit), (signal, middle - 7 * unit), (signal, middle + 6 * unit)], fill=ink)
    tall.paste(bar.resize((shot.width, height), Image.LANCZOS), (0, 0))
    return tall


def rounded(image: Image.Image, radius: int, runs_off: bool) -> Image.Image:
    mask = Image.new("L", (image.width * SMOOTH, image.height * SMOOTH), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, mask.width - 1, mask.height - 1 + runs_off * radius * SMOOTH), radius * SMOOTH, fill=255)
    framed = image.convert("RGBA")
    framed.putalpha(mask.resize(image.size, Image.LANCZOS))
    return framed


def framed(shot: Image.Image, page: Page, size: tuple[int, int]) -> Image.Image:
    width, height = size
    canvas = Image.new("RGB", size, page.field)
    draw = ImageDraw.Draw(canvas)
    lead = width * 0.108
    top = height * 0.052
    for line in page.caption.split("\n"):
        draw.text((width * 0.075, top), line, font=font("red_hat_display_black", width * 0.104), fill=page.words, anchor="lt")
        top += lead
    phone_width = round(width * page.phone)
    phone = shot.resize((phone_width, round(shot.height * phone_width / shot.width)), Image.LANCZOS)
    phone_top = round(top + height * 0.032)
    room = height - phone_top
    phone = rounded(phone.crop((0, 0, phone_width, min(phone.height, room))), round(phone_width * 0.085), runs_off=phone.height > room)
    canvas.paste(phone, ((width - phone_width) // 2, phone_top), phone)
    return canvas


def main(argv: list[str]) -> int:
    if len(argv) != 4 or argv[1] not in STORES:
        print(USAGE, file=sys.stderr)
        return 2
    store, shots, out = STORES[argv[1]], Path(argv[2]), Path(argv[3])
    missing = [page.shot for page in store.pages if not (shots / f"{page.shot}.png").is_file()]
    if missing:
        print(f"{shots} lacks: {', '.join(missing)}", file=sys.stderr)
        return 1
    for label, size in store.sizes.items():
        folder = out / label
        folder.mkdir(parents=True, exist_ok=True)
        for number, page in enumerate(store.pages, start=1):
            shot = Image.open(shots / f"{page.shot}.png").convert("RGB")
            if store.draws_status_bar:
                shot = with_status_bar(shot)
            framed(shot, page, size).save(folder / f"{number}-{page.shot.removeprefix('store-')}.png")
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv))
