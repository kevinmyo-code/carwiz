import logging
import subprocess
from pathlib import Path
from typing import TYPE_CHECKING

import modal

if TYPE_CHECKING:
    from car_builder.build import Builder

BRUSH = "https://github.com/ArthurBrussee/brush/releases/download/v0.3.0/brush-app-x86_64-unknown-linux-gnu.tar.xz"
BRUSH_SHA256 = "4f0f9a8785d1951c62df26aae247c02c5bba32b00f40b06df4e1c9b867399e20"
BRUSH_PROGRAM = "/opt/brush/brush_app"
VULKAN_DRIVER = '{"file_format_version": "1.0.0", "ICD": {"library_path": "libGLX_nvidia.so.0", "api_version": "1.3.0"}}'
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
    .apt_install("curl", "xz-utils", "libvulkan1", "vulkan-tools", "libgl1", "libglib2.0-0", "libx11-6", "libxext6")
    .run_commands(
        f"curl -fsSL {BRUSH} -o /tmp/brush.tar.xz",
        f"echo '{BRUSH_SHA256}  /tmp/brush.tar.xz' | sha256sum --check",
        "mkdir -p /opt/brush && tar -xf /tmp/brush.tar.xz -C /opt/brush --strip-components=1 && rm /tmp/brush.tar.xz",
        f"mkdir -p /etc/vulkan/icd.d && echo '{VULKAN_DRIVER}' > /etc/vulkan/icd.d/nvidia_icd.json",
    )
    .pip_install_from_requirements(str(Path(__file__).with_name("requirements.txt")))
    .env({"NVIDIA_DRIVER_CAPABILITIES": "all", "CAR_BUILDER_WEIGHTS": "/weights", "HF_HOME": "/weights/hub"})
    .add_local_python_source("car_builder", copy=True)
    .run_function(keep_weights)
    .env({"HF_HUB_OFFLINE": "1"})
)


def builder(steps: int) -> "Builder":
    from car_builder.brush import BrushTrainer
    from car_builder.build import Builder
    from car_builder.cameras import ColmapCameras
    from car_builder.eyes import OwlAndSam

    logging.basicConfig(format="%(message)s")
    logging.getLogger("car_builder").setLevel(logging.INFO)
    return Builder(ColmapCameras(PROCESSOR_CORES), OwlAndSam(), BrushTrainer(Path(BRUSH_PROGRAM), steps))
