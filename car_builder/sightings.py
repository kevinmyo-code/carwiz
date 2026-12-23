from dataclasses import dataclass
from enum import StrEnum
from pathlib import Path
from typing import Protocol

import numpy as np


class Thing(StrEnum):
    CAR = "a car"
    TRUCK = "a truck"
    VAN = "a van"
    BUS = "a bus"
    PERSON = "a person"
    WHEEL = "a car wheel"
    HEADLIGHT = "a headlight"
    TAIL_LIGHT = "a tail light"
    WINDSHIELD = "a windshield"
    HOOD = "an engine hood"


VEHICLES = frozenset({Thing.CAR, Thing.TRUCK, Thing.VAN, Thing.BUS})


@dataclass(frozen=True)
class Box:
    left: float
    top: float
    right: float
    bottom: float

    @property
    def width(self) -> float:
        return self.right - self.left

    @property
    def height(self) -> float:
        return self.bottom - self.top

    @property
    def area(self) -> float:
        return max(self.width, 0) * max(self.height, 0)

    def holds(self, x: float, y: float) -> bool:
        return self.left <= x <= self.right and self.top <= y <= self.bottom


@dataclass(frozen=True)
class Sighting:
    thing: Thing
    score: float
    box: Box


class Eyes(Protocol):
    def spot(self, photo: Path) -> list[Sighting]: ...

    def cut_out(self, photo: Path, boxes: list[Box]) -> np.ndarray: ...
