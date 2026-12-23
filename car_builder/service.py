import os
from pathlib import Path

import modal

from car_builder.gsplat_trainer import GsplatTrainer
from car_builder.machine import GRAPHICS_CARDS, LONGEST_BUILD_SECONDS, MEMORY_GIB, PROCESSOR_CORES, builder, image

BUILDS = Path("/builds")
CARS_AT_ONCE = 2
UPLOADS_AT_ONCE = 50

app = modal.App("otto-cars")
builds = modal.Volume.from_name("otto-car-builds", create_if_missing=True)
shared = modal.Secret.from_local_environ(["CAR_BUILDER_SECRET", "OTTO_BACKEND_URL"])
small = modal.Image.debian_slim(python_version="3.12").add_local_python_source("car_builder")


@app.function(
    image=image,
    gpu=GRAPHICS_CARDS,
    cpu=PROCESSOR_CORES,
    memory=MEMORY_GIB * 1024,
    volumes={str(BUILDS): builds},
    secrets=[shared],
    timeout=LONGEST_BUILD_SECONDS,
    max_containers=CARS_AT_ONCE,
)
def build_car(build_id: str) -> None:
    from car_builder.outcome import Backend
    from car_builder.passes import Signer
    from car_builder.shelf import Shelf
    from car_builder.workshop import Workshop

    builds.reload()
    backend = Backend(os.environ["OTTO_BACKEND_URL"].rstrip("/"), Signer.of(os.environ["CAR_BUILDER_SECRET"]))
    Workshop(Shelf(BUILDS), builder(GsplatTrainer.steps), builds.commit, backend.tell).work(build_id)


@app.function(image=small, volumes={str(BUILDS): builds}, secrets=[shared], max_containers=1, timeout=300)
@modal.concurrent(max_inputs=UPLOADS_AT_ONCE)
@modal.asgi_app()
def desk():
    from car_builder.desk import Desk
    from car_builder.passes import Signer
    from car_builder.shelf import Shelf

    return Desk(Signer.of(os.environ["CAR_BUILDER_SECRET"]), Shelf(BUILDS), build_car.spawn, builds.commit, builds.reload)


@app.function(image=small, volumes={str(BUILDS): builds}, schedule=modal.Cron("0 * * * *"))
def sweep() -> None:
    from car_builder.shelf import Shelf

    print(f"swept={Shelf(BUILDS).sweep()}")
    builds.commit()
