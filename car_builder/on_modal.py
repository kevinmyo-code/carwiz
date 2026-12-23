import logging
import subprocess
import tempfile
import time
from pathlib import Path

import modal

BRUSH = "https://github.com/ArthurBrussee/brush/releases/download/v0.3.0/brush-app-x86_64-unknown-linux-gnu.tar.xz"
BRUSH_SHA256 = "4f0f9a8785d1951c62df26aae247c02c5bba32b00f40b06df4e1c9b867399e20"
BRUSH_PROGRAM = "/opt/brush/brush_app"
VULKAN_DRIVER = '{"file_format_version": "1.0.0", "ICD": {"library_path": "libGLX_nvidia.so.0", "api_version": "1.3.0"}}'
GRAPHICS_CARD = "L4"
PRACTICE = Path("/practice")
LONGEST_BUILD_SECONDS = 3600
PROCESSOR_CORES = 4
MEMORY_GIB = 16
DOLLARS_PER_SECOND = 0.000206 + PROCESSOR_CORES * 0.0000131 + MEMORY_GIB * 0.00000222


def keep_weights() -> None:
    from car_builder.eyes import OwlAndSam
    from car_builder.weights import ALIKED_LIGHTGLUE, ALIKED_N16ROT, fetched

    fetched(ALIKED_N16ROT)
    fetched(ALIKED_LIGHTGLUE)
    OwlAndSam()


app = modal.App("otto-car-builder")
practice_photos = modal.Volume.from_name("otto-practice-photos", create_if_missing=True)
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


@app.function(image=image, gpu=GRAPHICS_CARD, timeout=300)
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
    gpu=GRAPHICS_CARD,
    cpu=PROCESSOR_CORES,
    memory=MEMORY_GIB * 1024,
    volumes={str(PRACTICE): practice_photos.read_only()},
    timeout=LONGEST_BUILD_SECONDS,
    max_containers=1,
)
def build_practice_truck(steps: int) -> tuple[bytes, float]:
    from car_builder.brush import BrushTrainer
    from car_builder.build import Builder
    from car_builder.cameras import ColmapCameras
    from car_builder.eyes import OwlAndSam
    from car_builder.practice.truck import fetch_truck, lay_out_walk

    logging.basicConfig(format="%(message)s")
    logging.getLogger("car_builder").setLevel(logging.INFO)
    began = time.monotonic()
    with tempfile.TemporaryDirectory() as folder:
        walk, car = Path(folder) / "walk", Path(folder) / "car.zip"
        print(f"photos={lay_out_walk(fetch_truck(PRACTICE), walk)}")
        Builder(ColmapCameras(PROCESSOR_CORES), OwlAndSam(), BrushTrainer(Path(BRUSH_PROGRAM), steps)).build(walk, car)
        return car.read_bytes(), time.monotonic() - began


@app.local_entrypoint()
def practice(car: str = "car.zip", steps: int = 30_000, confirm_spend: bool = False) -> None:
    most = LONGEST_BUILD_SECONDS * DOLLARS_PER_SECOND
    if not confirm_spend:
        raise SystemExit(f"This run spends up to ${most:.2f} of the owner's Modal credit. Ask him first, then pass --confirm-spend.")
    drivers = graphics.remote()
    print(drivers)
    if "NVIDIA" not in drivers:
        raise SystemExit("Brush needs Vulkan, and it does not reach the graphics card here. Nothing was built.")
    fetch_practice_photos.remote()
    built, seconds = build_practice_truck.remote(steps)
    Path(car).write_bytes(built)
    print(f"seconds={seconds:.0f} dollars={seconds * DOLLARS_PER_SECOND:.2f} bytes={len(built)}")
