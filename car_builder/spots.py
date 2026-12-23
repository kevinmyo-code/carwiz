from dataclasses import dataclass

import numpy as np

from car_builder.sightings import Thing

LEFT, MIDDLE, RIGHT = -1, 0, 1
BACK, FRONT = -1, 1


@dataclass(frozen=True)
class Region:
    low: tuple[float, float, float]
    high: tuple[float, float, float]

    def holds(self, share_of_car: np.ndarray) -> bool:
        return bool((share_of_car >= self.low).all() and (share_of_car <= self.high).all())


@dataclass(frozen=True)
class Spot:
    id: str
    name: str
    thing: Thing
    end: int
    side: int
    out: tuple[float, float, float]
    reach: float
    region: Region


def between(one: float, other: float) -> tuple[float, float]:
    return min(one, other), max(one, other)


def region(along: tuple[float, float], up: tuple[float, float], across: tuple[float, float]) -> Region:
    return Region((along[0], up[0], across[0]), (along[1], up[1], across[1]))


def tire(id: str, name: str, end: int, side: int) -> Spot:
    place = region(between(0.2 * end, 1.0 * end), (0.0, 0.5), between(0.5 * side, 1.3 * side))
    return Spot(id, name, Thing.WHEEL, end, side, (0, 0, side), 0.5, place)


def light(id: str, name: str, thing: Thing, end: int, side: int) -> Spot:
    place = region(between(0.6 * end, 1.1 * end), (0.2, 0.9), between(0.25 * side, 1.2 * side))
    return Spot(id, name, thing, end, side, (end, 0, 0), 0.2, place)


SPOTS = (
    tire("front-left", "Front left tire", FRONT, LEFT),
    tire("front-right", "Front right tire", FRONT, RIGHT),
    tire("rear-left", "Rear left tire", BACK, LEFT),
    tire("rear-right", "Rear right tire", BACK, RIGHT),
    Spot("hood", "Under the hood", Thing.HOOD, FRONT, MIDDLE, (0.4, 0.9, 0), 0.75, region((0.3, 1.0), (0.55, 1.0), (-0.6, 0.6))),
    Spot("windshield", "Windshield", Thing.WINDSHIELD, FRONT, MIDDLE, (0.9, 0.3, 0), 0.5, region((-0.1, 0.9), (0.5, 1.0), (-0.7, 0.7))),
    light("headlight-left", "Left headlight", Thing.HEADLIGHT, FRONT, LEFT),
    light("headlight-right", "Right headlight", Thing.HEADLIGHT, FRONT, RIGHT),
    light("tail-left", "Left tail light", Thing.TAIL_LIGHT, BACK, LEFT),
    light("tail-right", "Right tail light", Thing.TAIL_LIGHT, BACK, RIGHT),
)
