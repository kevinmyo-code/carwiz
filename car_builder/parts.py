from dataclasses import dataclass

import numpy as np

from car_builder.masks import Look
from car_builder.scene import CarFrame, Projected, Splats, View
from car_builder.sightings import Box
from car_builder.spots import MIDDLE, SPOTS, Spot

FEWEST_VIEWS = 3
SURFACE_OPACITY = 0.4
FEWEST_SPLATS_IN_BOX = 30
NEAREST_PERCENT = 8
SURFACE_DEPTH_METRES = 0.15
EDGE_SHARE = 0.01
LEAST_FACING = 0.2
SAME_PLACE_METRES = 0.4


@dataclass(frozen=True)
class Part:
    spot: Spot
    at: tuple[float, float, float]
    seen: int


@dataclass(frozen=True)
class Hit:
    shot: str
    thing: str
    score: float
    at: np.ndarray
    towards_camera: np.ndarray


def find_parts(car: Splats, looks: list[Look], frame: CarFrame) -> list[Part]:
    surface = car.at[car.opacity > SURFACE_OPACITY]
    half = np.abs(np.percentile(surface, [1, 99], axis=0)).max(axis=0)
    hits = [hit for look in looks for hit in hits_in(look, frame.place_view(look.view), surface)]
    found = (place(spot, [hit for hit in hits if fits(hit, spot, half)]) for spot in SPOTS)
    return [part for part in found if part is not None]


def hits_in(look: Look, view: View, surface: np.ndarray) -> list[Hit]:
    spots = view.project(surface)
    hits = []
    for sighting in look.sightings:
        at = lifted(sighting.box, view, spots, surface)
        if at is not None:
            away = view.centre - at
            hits.append(Hit(look.view.shot.file, sighting.thing, sighting.score, at, away / np.linalg.norm(away)))
    return hits


def lifted(box: Box, view: View, spots: Projected, surface: np.ndarray) -> np.ndarray | None:
    width, height = view.size
    cut_off = box.left < EDGE_SHARE * width or box.right > (1 - EDGE_SHARE) * width or box.bottom > (1 - EDGE_SHARE) * height
    if cut_off:
        return None
    inner = Box(box.left + box.width / 4, box.top + box.height / 4, box.right - box.width / 4, box.bottom - box.height / 4)
    inside = spots.inside & (spots.x > inner.left) & (spots.x < inner.right) & (spots.y > inner.top) & (spots.y < inner.bottom)
    behind = np.flatnonzero(inside)
    if len(behind) < FEWEST_SPLATS_IN_BOX:
        return None
    depth = spots.depth[behind]
    near = depth < np.percentile(depth, NEAREST_PERCENT) + SURFACE_DEPTH_METRES
    return view.point_at((box.left + box.right) / 2, (box.top + box.bottom) / 2, float(np.median(depth[near])))


def fits(hit: Hit, spot: Spot, half: np.ndarray) -> bool:
    return hit.thing == spot.thing and spot.region.holds(hit.at / half) and facing(hit, spot) > LEAST_FACING


def facing(hit: Hit, spot: Spot) -> float:
    return float(hit.towards_camera @ spot.out / np.linalg.norm(spot.out))


def place(spot: Spot, hits: list[Hit]) -> Part | None:
    best = max((close_to(hit, hits) for hit in hits), key=lambda group: sum(hit.score for hit in group), default=[])
    seen = len({hit.shot for hit in best})
    if seen < FEWEST_VIEWS:
        return None
    squarest = sorted(best, key=lambda hit: facing(hit, spot), reverse=True)[: max(FEWEST_VIEWS, len(best) // 2)]
    x, y, z = np.median([hit.at for hit in squarest], axis=0).round(3).tolist()
    return Part(spot, (x, y, 0.0 if spot.side == MIDDLE else z), seen)


def close_to(hit: Hit, hits: list[Hit]) -> list[Hit]:
    return [other for other in hits if np.linalg.norm(other.at - hit.at) < SAME_PLACE_METRES]
