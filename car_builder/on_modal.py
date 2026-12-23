import subprocess
import tempfile
import time
from pathlib import Path

import modal

from car_builder.gsplat_trainer import GsplatTrainer
from car_builder.machine import (
    GRAPHICS_CARDS,
    LONGEST_BUILD_SECONDS,
    MEMORY_GIB,
    PROCESSOR_CORES,
    TRAINER_PYTHON,
    builder,
    card_here,
    dollars,
    image,
    most_dollars,
)

PRACTICE = Path("/practice")
CARD_WAIT_SECONDS = 600
ONE_SPLAT_DRAWN = "The card draws splats."
ONE_SPLAT = f"""
import torch, gsplat
one = lambda *numbers: torch.tensor([numbers], device="cuda")
lens = torch.tensor([[[64.0, 0, 32], [0, 64, 32], [0, 0, 1]]], device="cuda")
splat = dict(means=one(0.0, 0, 2), quats=one(1.0, 0, 0, 0), scales=one(0.1, 0.1, 0.1), opacities=one(1.0)[0], colors=one(1.0, 1, 1))
picture, _, _ = gsplat.rasterization(**splat, viewmats=torch.eye(4, device="cuda")[None], Ks=lens, width=64, height=64)
assert picture[0, 32, 32].min() > 0.5
print("{ONE_SPLAT_DRAWN}")
"""

app = modal.App("otto-car-builder")
practice_photos = modal.Volume.from_name("otto-practice-photos", create_if_missing=True)


@app.function(image=image, gpu=GRAPHICS_CARDS, timeout=300)
def draw_one_splat() -> str:
    drawn = subprocess.run([TRAINER_PYTHON, "-I", "-c", ONE_SPLAT], capture_output=True, text=True, check=False)
    return ONE_SPLAT_DRAWN if ONE_SPLAT_DRAWN in drawn.stdout else drawn.stderr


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


def require_a_card_that_draws() -> None:
    asked = draw_one_splat.spawn()
    try:
        said = asked.get(timeout=CARD_WAIT_SECONDS)
    except TimeoutError:
        asked.cancel()
        raise SystemExit(f"Modal gave no graphics card in {CARD_WAIT_SECONDS} seconds. Nothing was built.") from None
    print(said)
    if said != ONE_SPLAT_DRAWN:
        raise SystemExit("The trainer does not run on the graphics card. Nothing was built.")


@app.local_entrypoint()
def practice(car: str = "car.zip", steps: int = GsplatTrainer.steps, confirm_spend: bool = False) -> None:
    if not confirm_spend:
        raise SystemExit(f"This run spends up to ${most_dollars():.2f} of the owner's Modal credit. Ask him first, then pass --confirm-spend.")
    require_a_card_that_draws()
    fetch_practice_photos.remote()
    print("The photos are there. The build starts.")
    built, seconds, card = build_practice_truck.remote(steps)
    Path(car).write_bytes(built)
    print(f"card={card} seconds={seconds:.0f} dollars={dollars(seconds, card):.2f} bytes={len(built)}")
