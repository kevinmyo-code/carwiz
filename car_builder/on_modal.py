import subprocess
import tempfile
import time
from pathlib import Path

import modal

from car_builder.machine import (
    GRAPHICS_CARDS,
    LONGEST_BUILD_SECONDS,
    MEMORY_GIB,
    PROCESSOR_CORES,
    builder,
    card_here,
    dollars,
    image,
    most_dollars,
)

PRACTICE = Path("/practice")
CARD_WAIT_SECONDS = 600

app = modal.App("otto-car-builder")
practice_photos = modal.Volume.from_name("otto-practice-photos", create_if_missing=True)


@app.function(image=image, gpu=GRAPHICS_CARDS, timeout=300)
def graphics() -> str:
    seen = subprocess.run(["vulkaninfo", "--summary"], capture_output=True, text=True, check=False)
    return seen.stdout + seen.stderr


@app.function(image=image, volumes={str(PRACTICE): practice_photos}, timeout=1800)
def fetch_practice_photos() -> None:
    from car_builder.practice.truck import fetch_truck

    fetch_truck(PRACTICE)
    practice_photos.commit()


@app.function(
    image=image,
    gpu=GRAPHICS_CARDS,
    cpu=PROCESSOR_CORES,
    memory=MEMORY_GIB * 1024,
    volumes={str(PRACTICE): practice_photos.read_only()},
    timeout=LONGEST_BUILD_SECONDS,
    max_containers=1,
)
def build_practice_truck(steps: int) -> tuple[bytes, float, str]:
    from car_builder.practice.truck import fetch_truck, lay_out_walk

    began = time.monotonic()
    with tempfile.TemporaryDirectory() as folder:
        walk, car = Path(folder) / "walk", Path(folder) / "car.zip"
        card = card_here()
        print(f"card={card} photos={lay_out_walk(fetch_truck(PRACTICE), walk)}")
        builder(steps).build(walk, car)
        return car.read_bytes(), time.monotonic() - began, card


def drivers_on_a_card() -> str:
    asked = graphics.spawn()
    try:
        return asked.get(timeout=CARD_WAIT_SECONDS)
    except TimeoutError:
        asked.cancel()
        raise SystemExit(f"Modal gave no graphics card in {CARD_WAIT_SECONDS} seconds. Nothing was built.") from None


@app.local_entrypoint()
def practice(car: str = "car.zip", steps: int = 30_000, confirm_spend: bool = False) -> None:
    if not confirm_spend:
        raise SystemExit(f"This run spends up to ${most_dollars():.2f} of the owner's Modal credit. Ask him first, then pass --confirm-spend.")
    drivers = drivers_on_a_card()
    print(drivers)
    if "NVIDIA" not in drivers:
        raise SystemExit("Brush needs Vulkan, and it does not reach the graphics card here. Nothing was built.")
    fetch_practice_photos.remote()
    print("The photos are there. The build starts.")
    built, seconds, card = build_practice_truck.remote(steps)
    Path(car).write_bytes(built)
    print(f"card={card} seconds={seconds:.0f} dollars={dollars(seconds, card):.2f} bytes={len(built)}")
