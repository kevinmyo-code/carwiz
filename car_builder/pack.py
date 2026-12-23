import json
import math
import os
import zipfile
from pathlib import Path

import numpy as np

from car_builder.parts import Part
from car_builder.scene import Splats

MOST_SPLATS = 300_000
SMALLEST_SPLAT_METRES = 1e-4
BIGGEST_SPLAT_METRES = 1.0
SPLAT_RECORD = np.dtype([("at", "<u2", 3), ("size", "u1", 3), ("turn", "u1", 3), ("colour", "u1", 4)])
CAR_JSON = "car.json"
CAR_BIN = "car.bin"


def write_car(car: Splats, parts: list[Part], into: Path) -> None:
    car = most_visible(car)
    low, high = car.at.min(axis=0), car.at.max(axis=0)
    about = {
        "count": len(car),
        "min": low.tolist(),
        "max": high.tolist(),
        "scaleLog": [math.log(SMALLEST_SPLAT_METRES), math.log(BIGGEST_SPLAT_METRES)],
        "parts": [described(part) for part in parts],
    }
    arriving = into.with_name(f"{into.name}.{os.getpid()}.part")
    try:
        with zipfile.ZipFile(arriving, "w", zipfile.ZIP_DEFLATED) as archive:
            archive.writestr(CAR_JSON, json.dumps(about, allow_nan=False))
            archive.writestr(CAR_BIN, packed(car, low, high).tobytes())
        arriving.replace(into)
    finally:
        arriving.unlink(missing_ok=True)


def described(part: Part) -> dict:
    spot = part.spot
    return {"id": spot.id, "name": spot.name, "at": part.at, "out": spot.out, "reach": spot.reach, "seen": part.seen}


def most_visible(car: Splats) -> Splats:
    sizes = np.sort(car.size, axis=1)
    return car.only(np.argsort(-car.opacity * sizes[:, 1] * sizes[:, 2])[:MOST_SPLATS])


def packed(car: Splats, low: np.ndarray, high: np.ndarray) -> np.ndarray:
    smallest, biggest = math.log(SMALLEST_SPLAT_METRES), math.log(BIGGEST_SPLAT_METRES)
    size = np.log(np.clip(car.size, SMALLEST_SPLAT_METRES, BIGGEST_SPLAT_METRES))
    turn = car.turn * np.where(car.turn[:, :1] < 0, -1, 1)
    records = np.zeros(len(car), SPLAT_RECORD)
    records["at"] = np.round((car.at - low) / np.where(high > low, high - low, 1) * 65535)
    records["size"] = np.round((size - smallest) / (biggest - smallest) * 255)
    records["turn"] = np.round((np.clip(turn[:, 1:], -1, 1) / 2 + 0.5) * 255)
    records["colour"] = np.round(np.clip(np.column_stack([car.colour, car.opacity]), 0, 1) * 255)
    return records
