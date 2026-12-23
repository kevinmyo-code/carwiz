import logging
import subprocess
from pathlib import Path
from typing import TYPE_CHECKING

import modal

if TYPE_CHECKING:
    from car_builder.build import Builder

TRAINER_PYTHON = "/opt/trainer/bin/python"
TRAINER_REQUIREMENTS = "/opt/trainer-requirements.txt"
CARD_DOLLARS_PER_SECOND = {"A10": 0.000275, "L4": 0.000206, "L40S": 0.000553}
GRAPHICS_CARDS = list(CARD_DOLLARS_PER_SECOND)
LONGEST_BUILD_SECONDS = 3600
PROCESSOR_CORES = 4
MEMORY_GIB = 16
COMPUTER_DOLLARS_PER_SECOND = PROCESSOR_CORES * 0.0000131 + MEMORY_GIB * 0.00000222


def dollars(seconds: float, card: str) -> float:
    return seconds * (CARD_DOLLARS_PER_SECOND[card] + COMPUTER_DOLLARS_PER_SECOND)


def most_dollars() -> float:
    return max(dollars(LONGEST_BUILD_SECONDS, card) for card in GRAPHICS_CARDS)


def card_named(name: str) -> str:
    return next(card for card in sorted(GRAPHICS_CARDS, key=len, reverse=True) if card in name)


def card_here() -> str:
    told = subprocess.run(["nvidia-smi", "--query-gpu=name", "--format=csv,noheader"], capture_output=True, text=True, check=True)
    return card_named(told.stdout)


def keep_weights() -> None:
    from car_builder.eyes import OwlAndSam
    from car_builder.weights import ALIKED_LIGHTGLUE, ALIKED_N16ROT, fetched

    fetched(ALIKED_N16ROT)
    fetched(ALIKED_LIGHTGLUE)
    OwlAndSam()


image = (
    modal.Image.debian_slim(python_version="3.12")
    .apt_install("libgl1", "libglib2.0-0")
    .pip_install("uv==0.11.32")
    .add_local_file(Path(__file__).with_name("requirements-trainer.txt"), TRAINER_REQUIREMENTS, copy=True)
    .run_commands(
        "uv venv --python 3.10 /opt/trainer",
        f"uv pip install --python {TRAINER_PYTHON} --requirement {TRAINER_REQUIREMENTS}",
    )
    .pip_install_from_requirements(str(Path(__file__).with_name("requirements.txt")))
    .env({"CAR_BUILDER_WEIGHTS": "/weights", "HF_HOME": "/weights/hub"})
    .add_local_python_source("car_builder", copy=True)
    .run_function(keep_weights)
    .env({"HF_HUB_OFFLINE": "1"})
)


def builder(steps: int) -> "Builder":
    from car_builder.build import Builder
    from car_builder.cameras import ColmapCameras
    from car_builder.eyes import OwlAndSam
    from car_builder.gsplat_trainer import GsplatTrainer

    logging.basicConfig(format="%(message)s")
    logging.getLogger("car_builder").setLevel(logging.INFO)
    return Builder(ColmapCameras(PROCESSOR_CORES), OwlAndSam(), GsplatTrainer(Path(TRAINER_PYTHON), steps))
