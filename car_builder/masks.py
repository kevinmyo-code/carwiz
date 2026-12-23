from dataclasses import dataclass
from pathlib import Path
from typing import Protocol

import numpy as np

from car_builder.failures import Reason, StageStopped
from car_builder.scene import Projected, View
from car_builder.sightings import VEHICLES, Box, Eyes, Sighting, Thing
from car_builder.walk import spread_evenly

PHOTOS_EXAMINED = 54
LEAST_PERSON_SCORE = 0.3
LEAST_SHARE_OF_PHOTO = 0.03
LEAST_SHARE_WITH_CAR = 0.5


class Photos(Protocol):
    views: tuple[View, ...]

    def photo_of(self, view: View) -> Path: ...


@dataclass(frozen=True)
class CarMask:
    car: np.ndarray
    hidden: np.ndarray

    def read(self, view: View, spots: Projected) -> tuple[np.ndarray, np.ndarray]:
        rows, columns = self.car.shape
        seen = np.flatnonzero(spots.inside)
        column = (spots.x[seen] * columns / view.size[0]).astype(int)
        row = (spots.y[seen] * rows / view.size[1]).astype(int)
        clear = ~self.hidden[row, column]
        return seen[clear], self.car[row, column][clear]


@dataclass(frozen=True)
class Look:
    view: View
    sightings: tuple[Sighting, ...]
    mask: CarMask | None


def circled_point(views: tuple[View, ...]) -> np.ndarray:
    return where_looks_meet([view.centre for view in views], [view.forward for view in views])


def where_looks_meet(centres: list[np.ndarray], forwards: list[np.ndarray]) -> np.ndarray:
    across = [np.eye(3) - np.outer(forward, forward) for forward in forwards]
    towards = [flat @ centre for flat, centre in zip(across, centres)]
    return np.linalg.lstsq(np.sum(across, axis=0), np.sum(towards, axis=0), rcond=None)[0]


def circled_vehicle(sightings: list[Sighting], view: View, point: np.ndarray) -> Box | None:
    middle = view.project(point[None])
    if middle.depth[0] <= 0:
        return None
    x, y = middle.x[0], middle.y[0]
    around = [seen.box for seen in sightings if seen.thing in VEHICLES and seen.box.holds(x, y)]
    return max(around, key=lambda box: box.area, default=None)


def examine(photos: Photos, eyes: Eyes) -> list[Look]:
    by_shot = {view.shot: view for view in photos.views}
    chosen = [by_shot[shot] for shot in spread_evenly(list(by_shot), PHOTOS_EXAMINED)]
    point = circled_point(photos.views)
    looks = [look_at(photos.photo_of(view), view, point, eyes) for view in chosen]
    found = sum(look.mask is not None for look in looks)
    if found < LEAST_SHARE_WITH_CAR * len(looks):
        raise StageStopped(Reason.NO_CAR_FOUND, f"a car is in the middle of {found} of {len(looks)} photos")
    return looks


def look_at(photo: Path, view: View, point: np.ndarray, eyes: Eyes) -> Look:
    sightings = eyes.spot(photo)
    vehicle = circled_vehicle(sightings, view, point)
    if vehicle is None:
        return Look(view, tuple(sightings), None)
    people = [seen.box for seen in sightings if seen.thing is Thing.PERSON and seen.score >= LEAST_PERSON_SCORE]
    car, *hiding = eyes.cut_out(photo, [vehicle, *people])
    hidden = np.any(hiding, axis=0) if hiding else np.zeros_like(car)
    mask = CarMask(car & ~hidden, hidden) if car.mean() >= LEAST_SHARE_OF_PHOTO else None
    return Look(view, tuple(sightings), mask)
