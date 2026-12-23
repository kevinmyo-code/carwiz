import sys
from pathlib import Path

from PIL import Image

from store_screenshots import with_status_bar

USAGE = "usage: python tools/release/site_screens.py SHOTS_DIR OUT_DIR"
WIDTH = 720
ZOOMED_WIDTH = 1440

SCREENS = {
    "call-code": "store-call-code",
    "call-freeze-frame": "store-call-freeze-frame",
    "call-leak-map": "store-call-leak-map",
    "call-verdict": "store-call-verdict",
    "car-take": "store-car-take",
    "freeze-frame": "store-freeze-frame",
    "home-clear": "store-home-clear-tall",
    "live-data": "store-live-data",
    "logbook": "store-logbook",
    "buy-check": "site-buy-check",
    "emissions": "site-emissions",
    "recalls": "site-recalls",
    "story-code": "site-code",
    "story-cylinder": "site-cylinder",
    "story-frame": "site-frame",
    "story-light-off": "site-light-off",
    "story-light-on": "site-light-on",
    "story-moved": "site-moved",
}
ZOOMED = {"story-cylinder", "story-moved"}


def main(argv: list[str]) -> int:
    if len(argv) != 3:
        print(USAGE, file=sys.stderr)
        return 2
    shots, out = Path(argv[1]), Path(argv[2])
    missing = [shot for shot in SCREENS.values() if not (shots / f"{shot}.png").is_file()]
    if missing:
        print(f"{shots} lacks: {', '.join(missing)}", file=sys.stderr)
        return 1
    out.mkdir(parents=True, exist_ok=True)
    for name, shot in SCREENS.items():
        screen = with_status_bar(Image.open(shots / f"{shot}.png").convert("RGB"))
        width = ZOOMED_WIDTH if name in ZOOMED else WIDTH
        screen.resize((width, round(screen.height * width / screen.width)), Image.LANCZOS).save(out / f"{name}.webp", quality=88, method=6)
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv))
