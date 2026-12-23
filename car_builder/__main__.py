import argparse
import json
import signal
import sys
from pathlib import Path

from car_builder.build import Builder
from car_builder.failures import BuildFailed
from car_builder.gsplat_trainer import GsplatTrainer


def stop(*_: object) -> None:
    sys.exit(1)


def main() -> int:
    parser = argparse.ArgumentParser(prog="python -m car_builder", description="Turn a walk around a car into a 3D car.")
    parser.add_argument("photos", type=Path, help="folder with walk.json and its photos")
    parser.add_argument("car_zip", type=Path, help="where to write the car")
    parser.add_argument("--trainer-python", type=Path, required=True, help="the Python that has requirements-trainer.txt")
    parser.add_argument("--steps", type=int, default=GsplatTrainer.steps, help="training steps")
    parser.add_argument("--threads", type=int, default=-1, help="CPU threads for the cameras, -1 for all")
    asked = parser.parse_args()

    from car_builder.cameras import ColmapCameras
    from car_builder.eyes import OwlAndSam

    # CONSTRAINT: importing pycolmap installs its own SIGTERM handler, which ends the process with the photos still on disk.
    signal.signal(signal.SIGTERM, stop)
    builder = Builder(ColmapCameras(asked.threads), OwlAndSam(), GsplatTrainer(asked.trainer_python, asked.steps))
    try:
        builder.build(asked.photos, asked.car_zip)
    except BuildFailed as failed:
        print(json.dumps({"stage": failed.stage, "reason": failed.reason, "detail": failed.detail}))
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
