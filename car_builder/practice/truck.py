import json
import shutil
import urllib.request
import zipfile
from pathlib import Path

import numpy as np
import pycolmap

from car_builder.masks import where_looks_meet
from car_builder.walk import RINGS, SLOTS, WALK_JSON, WALK_VERSION, Shot

DATASET_URL = "https://repo-sam.inria.fr/fungraph/3d-gaussian-splatting/datasets/input/tandt_db.zip"
DATASET_BYTES = 682_628_995
TRUCK = "tandt/truck/"
TAKEN_IN_FRONT = "000157.jpg"


def fetch_truck(folder: Path) -> Path:
    truck = folder / TRUCK
    if truck.is_dir():
        return truck
    folder.mkdir(parents=True, exist_ok=True)
    archive = folder / "arriving.zip"
    urllib.request.urlretrieve(DATASET_URL, archive)
    if archive.stat().st_size != DATASET_BYTES:
        raise ValueError("the practice photos changed on the server")
    with zipfile.ZipFile(archive) as packed:
        packed.extractall(folder, [name for name in packed.namelist() if name.startswith(TRUCK)])
    archive.unlink()
    return truck


def lay_out_walk(truck: Path, walk: Path) -> int:
    walk.mkdir()
    taken = pycolmap.Reconstruction(truck / "sparse" / "0").images.values()
    centres = {image.name: image.projection_center() for image in taken}
    turns = [image.cam_from_world().rotation.matrix() for image in taken]
    middle = where_looks_meet(list(centres.values()), [turn[2] for turn in turns])
    chosen = nearest_to_each_slot({name: centre - middle for name, centre in centres.items()}, across_the_laps(list(centres.values()), turns))
    for shot, photo in chosen.items():
        shutil.copyfile(truck / "images" / photo, walk / shot.file)
    camera = next(iter(taken)).camera
    record = {
        "version": WALK_VERSION,
        "frame": {"width": camera.width, "height": camera.height, "focalPx": None},
        "shots": [{"ring": shot.ring, "slot": shot.slot, "file": shot.file} for shot in chosen],
    }
    (walk / WALK_JSON).write_text(json.dumps(record), encoding="utf-8")
    return len(chosen)


def across_the_laps(centres: list[np.ndarray], turns: list[np.ndarray]) -> np.ndarray:
    _, directions = np.linalg.eigh(np.cov(np.transpose(centres)))
    flattest = directions[:, 0]
    return flattest * -np.sign(flattest @ np.mean([turn[1] for turn in turns], axis=0))


def nearest_to_each_slot(from_middle: dict[str, np.ndarray], up: np.ndarray) -> dict[Shot, str]:
    names = sorted(from_middle)
    places = np.array([from_middle[name] for name in names])
    height = places @ up
    level = places - np.outer(height, up)
    ahead = level[names.index(TAKEN_IN_FRONT)]
    ahead = ahead / np.linalg.norm(ahead)
    clockwise = np.cross(ahead, up)
    slots = np.arctan2(level @ clockwise, level @ ahead) * SLOTS / (2 * np.pi)
    ring = np.searchsorted(np.quantile(height, [1 / 3, 2 / 3]), height)
    nearest = {}
    for index in np.argsort(np.abs(slots - np.round(slots)))[::-1]:
        nearest[Shot(RINGS[ring[index]], int(round(slots[index])) % SLOTS)] = names[index]
    return nearest
