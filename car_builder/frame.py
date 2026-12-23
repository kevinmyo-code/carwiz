import numpy as np

from car_builder.failures import Reason, StageStopped
from car_builder.scene import CarFrame, Ground, Splats, View

ASSUMED_CAR_LENGTH_METRES = 4.6
STRAY_PERCENT = 0.5
LEAST_AGREEMENT_ON_FRONT = 0.8
MOST_TURN_FROM_WALK_FRONT = np.radians(45)
TURN_STEP = np.radians(0.5)


def find_frame(car: Splats, ground: Ground, views: tuple[View, ...]) -> CarFrame:
    walk_front = front_from_slots(views, ground.up)
    axes = squared_to_body(car.at, facing(walk_front, ground.up))
    low, high = extent(car.at @ axes.T)
    length, _, width = high - low
    if width >= length:
        raise StageStopped(Reason.FRONT_NOT_KNOWN, "the walk began at a side of the car")
    middle = (low + high) / 2
    origin = axes.T @ np.array([middle[0], ground.level, middle[2]])
    return CarFrame(axes, origin, ASSUMED_CAR_LENGTH_METRES / length)


def front_from_slots(views: tuple[View, ...], up: np.ndarray) -> np.ndarray:
    fronts = []
    for view in views:
        towards_photographer = -(view.forward - view.forward @ up * up)
        towards_photographer /= np.linalg.norm(towards_photographer)
        to_the_right = np.cross(towards_photographer, up)
        fronts.append(np.cos(view.shot.bearing) * towards_photographer - np.sin(view.shot.bearing) * to_the_right)
    front = np.mean(fronts, axis=0)
    agreement = np.linalg.norm(front)
    if agreement < LEAST_AGREEMENT_ON_FRONT:
        raise StageStopped(Reason.FRONT_NOT_KNOWN, f"the photos agree on the front only {agreement:.2f} of 1")
    return front / agreement


def facing(front: np.ndarray, up: np.ndarray) -> np.ndarray:
    return np.stack([front, up, np.cross(front, up)])


def squared_to_body(points: np.ndarray, axes: np.ndarray) -> np.ndarray:
    flat = (points @ axes.T)[:, [0, 2]]

    def footprint(turn: float) -> float:
        low, high = extent(flat @ np.array([[np.cos(turn), -np.sin(turn)], [np.sin(turn), np.cos(turn)]]))
        return float(np.prod(high - low))

    turns = np.arange(-MOST_TURN_FROM_WALK_FRONT, MOST_TURN_FROM_WALK_FRONT, TURN_STEP)
    turn = min(turns, key=footprint)
    front = np.cos(turn) * axes[0] + np.sin(turn) * axes[2]
    return facing(front, axes[1])


def extent(points: np.ndarray) -> np.ndarray:
    return np.percentile(points, [STRAY_PERCENT, 100 - STRAY_PERCENT], axis=0)
