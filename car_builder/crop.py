import numpy as np

from car_builder.failures import Reason, StageStopped
from car_builder.masks import Look, circled_point
from car_builder.pieces import in_big_pieces
from car_builder.scene import Ground, Splats, View

REACH_IN_WALK_RADII = 1.3
LEAST_OPACITY = 0.05
SOLID_OPACITY = 0.3
LEAST_SHARE_IN_MASKS = 0.8
MOST_SHARE_IN_MASKS_FOR_GROUND = 0.5
LEAST_SHARE_OF_MASKS_SEEING = 0.15
LEAST_MASKS_SEEING = 5
BIGGEST_SPLAT_IN_WALK_RADII = 0.1
CELL_IN_WALK_RADII = 0.022
FEWEST_IN_CELL = 4
LEAST_SHARE_OF_CAR_IN_PIECE = 0.01
GROUND_THICKNESS_IN_WALK_RADII = 0.005
DEEPEST_IN_WALK_RADII = 0.02
VISIBLE_SPREADS = 2
GROUND_TRIES = 600
GROUND_SAMPLE = 20_000
LEAST_GROUND_SPLATS = 200
MOST_GROUND_TILT = np.radians(25)
LEAST_CAR_SPLATS = 2_000
SEED = 0


def cut_out_car(splats: Splats, looks: list[Look], views: tuple[View, ...]) -> tuple[Splats, Ground]:
    middle = circled_point(views)
    radius = float(np.median([np.linalg.norm(view.centre - middle) for view in views]))
    near = np.linalg.norm(splats.at - middle, axis=1) < REACH_IN_WALK_RADII * radius
    splats = splats.only(near & (splats.opacity > LEAST_OPACITY))
    share, seen = share_in_masks(splats.at, looks)
    often = seen >= max(LEAST_MASKS_SEEING, LEAST_SHARE_OF_MASKS_SEEING * sum(look.mask is not None for look in looks))
    around = often & (share < MOST_SHARE_IN_MASKS_FOR_GROUND) & (splats.opacity > SOLID_OPACITY)
    ground = find_ground(splats.at[around], views, GROUND_THICKNESS_IN_WALK_RADII * radius)
    height = ground.height_of(splats.at)
    lowest = height - VISIBLE_SPREADS * splats.spread_along(ground.up)
    above = (height > GROUND_THICKNESS_IN_WALK_RADII * radius) & (lowest > -DEEPEST_IN_WALK_RADII * radius)
    small = splats.size.max(axis=1) < BIGGEST_SPLAT_IN_WALK_RADII * radius
    car = splats.only(often & (share > LEAST_SHARE_IN_MASKS) & above & small)
    if len(car) >= LEAST_CAR_SPLATS:
        car = car.only(in_big_pieces(car.at, CELL_IN_WALK_RADII * radius, FEWEST_IN_CELL, LEAST_SHARE_OF_CAR_IN_PIECE))
    if len(car) < LEAST_CAR_SPLATS:
        raise StageStopped(Reason.CAR_NOT_SEPARATED, f"{len(car)} splats are the car")
    return car, ground


def share_in_masks(points: np.ndarray, looks: list[Look]) -> tuple[np.ndarray, np.ndarray]:
    inside, seen = np.zeros(len(points)), np.zeros(len(points))
    for look in looks:
        if look.mask is None:
            continue
        spots, on_car = look.mask.read(look.view, look.view.project(points))
        seen[spots] += 1
        inside[spots] += on_car
    return inside / np.maximum(seen, 1), seen


def find_ground(points: np.ndarray, views: tuple[View, ...], thickness: float) -> Ground:
    up = np.mean([view.up for view in views], axis=0)
    up /= np.linalg.norm(up)
    lowest_photo = min(view.centre @ up for view in views)
    points = points[points @ up < lowest_photo]
    if len(points) < LEAST_GROUND_SPLATS:
        raise StageStopped(Reason.CAR_NOT_SEPARATED, "the ground is not in view")
    dice = np.random.default_rng(SEED)
    sample = points[dice.permutation(len(points))[:GROUND_SAMPLE]]
    best = max(
        (plane for plane in (plane_through(sample[dice.integers(len(sample), size=3)], up) for _ in range(GROUND_TRIES)) if plane),
        key=lambda plane: np.count_nonzero(np.abs(plane.height_of(sample)) < thickness),
        default=None,
    )
    if best is None:
        raise StageStopped(Reason.CAR_NOT_SEPARATED, "no flat ground is in view")
    return fitted_plane(points[np.abs(best.height_of(points)) < thickness], up)


def plane_through(corners: np.ndarray, up: np.ndarray) -> Ground | None:
    normal = np.cross(corners[1] - corners[0], corners[2] - corners[0])
    length = np.linalg.norm(normal)
    if not length:
        return None
    normal *= np.sign(normal @ up) / length
    return Ground(normal, float(corners[0] @ normal)) if normal @ up > np.cos(MOST_GROUND_TILT) else None


def fitted_plane(points: np.ndarray, up: np.ndarray) -> Ground:
    middle = points.mean(axis=0)
    _, directions = np.linalg.eigh(np.cov((points - middle).T))
    normal = directions[:, 0] * np.sign(directions[:, 0] @ up)
    return Ground(normal, float(middle @ normal))
