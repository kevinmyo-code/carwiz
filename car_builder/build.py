import tempfile
from dataclasses import dataclass
from pathlib import Path
from typing import Protocol

from car_builder.crop import cut_out_car
from car_builder.failures import Stage, running
from car_builder.frame import find_frame
from car_builder.masks import Photos, examine
from car_builder.pack import write_car
from car_builder.parts import find_parts
from car_builder.ply import read_splats
from car_builder.sightings import Eyes
from car_builder.walk import Walk, read_walk


class PlacedPhotos(Photos, Protocol):
    dataset: Path


class Cameras(Protocol):
    def place(self, walk: Walk, photos: Path, work: Path) -> PlacedPhotos: ...


class Trainer(Protocol):
    def train(self, dataset: Path, into: Path) -> Path: ...


@dataclass(frozen=True)
class Builder:
    cameras: Cameras
    eyes: Eyes
    trainer: Trainer

    def build(self, photos: Path, car_zip: Path) -> None:
        with tempfile.TemporaryDirectory(prefix="car-builder-") as folder:
            self.build_in(Path(folder), photos, car_zip)

    def build_in(self, work: Path, photos: Path, car_zip: Path) -> None:
        with running(Stage.PHOTOS):
            walk = read_walk(photos)
        with running(Stage.CAMERAS):
            placed = self.cameras.place(walk, photos, work)
        with running(Stage.MASKS):
            looks = examine(placed, self.eyes)
        with running(Stage.TRAIN):
            splats = read_splats(self.trainer.train(placed.dataset, work / "splats"))
        with running(Stage.CROP):
            car, ground = cut_out_car(splats, looks, placed.views)
        with running(Stage.FRAME):
            frame = find_frame(car, ground, placed.views)
        with running(Stage.PARTS):
            car = frame.place_splats(car)
            parts = find_parts(car, looks, frame)
        with running(Stage.PACK):
            write_car(car, parts, car_zip)
