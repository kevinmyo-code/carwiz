from dataclasses import dataclass, field
from pathlib import Path

import numpy as np

from car_builder.scene import View
from car_builder.sightings import Box, Sighting, Thing
from car_builder.walk import RINGS, Shot, Walk

HALF_LENGTH, HALF_WIDTH, HEIGHT = 2.3, 0.9, 1.5
NEIGHBOUR_AT = np.array([0.0, 0.0, 3.4])
PHOTO_SIZE = (400, 300)
MASK_SIZE = (100, 75)
FOCAL = 260.0
WALK_RADIUS = 4.2
RING_HEIGHTS = {"low": 0.7, "eye": 1.6, "high": 2.4}
WORLD_SCALE = 0.37
WORLD_SHIFT = np.array([3.0, -2.0, 5.0])
RED, GREY = (0.9, 0.1, 0.1), (0.5, 0.5, 0.5)
PLY_COLUMNS = (
    "x", "y", "z", "scale_0", "scale_1", "scale_2", "rot_0", "rot_1", "rot_2", "rot_3", "f_dc_0", "f_dc_1", "f_dc_2", "opacity",
)

TRUE_SPOTS = {
    "front-left": (Thing.WHEEL, (1.4, 0.35, -0.9), (0, 0, -1)),
    "front-right": (Thing.WHEEL, (1.4, 0.35, 0.9), (0, 0, 1)),
    "rear-left": (Thing.WHEEL, (-1.4, 0.35, -0.9), (0, 0, -1)),
    "rear-right": (Thing.WHEEL, (-1.4, 0.35, 0.9), (0, 0, 1)),
    "hood": (Thing.HOOD, (1.6, 0.9, 0), (0, 1, 0)),
    "windshield": (Thing.WINDSHIELD, (0.8, 1.2, 0), (1, 0, 0)),
    "headlight-left": (Thing.HEADLIGHT, (2.3, 0.65, -0.6), (1, 0, 0)),
    "headlight-right": (Thing.HEADLIGHT, (2.3, 0.65, 0.6), (1, 0, 0)),
    "tail-left": (Thing.TAIL_LIGHT, (-2.3, 0.7, -0.6), (-1, 0, 0)),
    "tail-right": (Thing.TAIL_LIGHT, (-2.3, 0.7, 0.6), (-1, 0, 0)),
}
FULL_WALK = Walk(tuple(Shot(ring, slot) for ring in RINGS for slot in range(36)), None)


def world_turn() -> np.ndarray:
    turn, _ = np.linalg.qr(np.random.default_rng(7).normal(size=(3, 3)))
    return turn * np.sign(np.linalg.det(turn))


def into_world(points: np.ndarray) -> np.ndarray:
    return np.asarray(points) * WORLD_SCALE @ world_turn().T + WORLD_SHIFT


def box_surface(low: tuple, high: tuple, spacing: float = 0.03) -> np.ndarray:
    axes = [np.arange(one, other + spacing / 2, spacing) for one, other in zip(low, high)]
    faces = []
    for across in range(3):
        for end in (low[across], high[across]):
            sides = [np.array([end]) if axis == across else axes[axis] for axis in range(3)]
            faces.append(np.stack(np.meshgrid(*sides, indexing="ij"), axis=-1).reshape(-1, 3))
    return np.concatenate(faces)


def car_surface() -> np.ndarray:
    body = box_surface((-HALF_LENGTH, 0.15, -HALF_WIDTH), (HALF_LENGTH, 0.9, HALF_WIDTH))
    cabin = box_surface((-1.6, 0.9, -0.8), (0.8, HEIGHT, 0.8))
    return np.concatenate([body, cabin])


def ground_surface() -> np.ndarray:
    dice = np.random.default_rng(3)
    flat = dice.uniform(-5, 5, size=(40_000, 3))
    flat[:, 1] = dice.normal(0, 0.004, size=len(flat))
    return flat


def view_from(shot: Shot, slots_late: int) -> View:
    bearing = shot.bearing + slots_late * np.radians(10)
    at = np.array([WALK_RADIUS * np.cos(bearing), RING_HEIGHTS[shot.ring], WALK_RADIUS * np.sin(bearing)])
    forward = np.array([0, 0.7, 0]) - at
    forward /= np.linalg.norm(forward)
    right = np.cross(forward, (0, 1, 0))
    right /= np.linalg.norm(right)
    turn = np.stack([right, np.cross(forward, right), forward])
    middle = (PHOTO_SIZE[0] / 2, PHOTO_SIZE[1] / 2)
    return View(shot, turn @ world_turn().T, into_world(at[None])[0], (FOCAL, FOCAL), middle, PHOTO_SIZE)


@dataclass(frozen=True)
class PretendPhotos:
    views: tuple[View, ...]
    dataset: Path

    def photo_of(self, view: View) -> Path:
        return self.dataset / view.shot.file


@dataclass(frozen=True)
class PretendCameras:
    slots_late: int = 0

    def place(self, walk: Walk, photos: Path, work: Path) -> PretendPhotos:
        dataset = work / "dataset"
        dataset.mkdir()
        (dataset / "copy.jpg").write_bytes(b"a home")
        return PretendPhotos(tuple(view_from(shot, self.slots_late) for shot in walk.shots), dataset)


def outline(view: View, points: np.ndarray) -> tuple[Box, np.ndarray]:
    spots = view.project(into_world(points))
    x, y = spots.x[spots.inside], spots.y[spots.inside]
    mask = np.zeros((MASK_SIZE[1], MASK_SIZE[0]), dtype=bool)
    if not len(x):
        return Box(0, 0, 0, 0), mask
    mask[(y * MASK_SIZE[1] / view.size[1]).astype(int), (x * MASK_SIZE[0] / view.size[0]).astype(int)] = True
    return Box(x.min(), y.min(), x.max(), y.max()), mask


@dataclass
class PretendEyes:
    slots_late: int = 0
    sees_the_car: bool = True
    most_views_of: dict[str, int] = field(default_factory=dict)
    shown: dict[str, int] = field(default_factory=dict)

    def view_of(self, photo: Path) -> View:
        ring, slot = photo.stem.split("-")
        return view_from(Shot(ring, int(slot)), self.slots_late)

    def objects(self, view: View) -> list[tuple[Box, np.ndarray]]:
        neighbour = outline(view, car_surface() + NEIGHBOUR_AT)
        return [neighbour, outline(view, car_surface())] if self.sees_the_car else [neighbour]

    def spot(self, photo: Path) -> list[Sighting]:
        view = self.view_of(photo)
        vehicles = [Sighting(Thing.CAR, 0.5, box) for box, _ in self.objects(view) if box.area]
        return vehicles + [seen for name in TRUE_SPOTS for seen in self.spot_part(name, view)]

    def spot_part(self, name: str, view: View) -> list[Sighting]:
        thing, at, out = TRUE_SPOTS[name]
        camera = (view.centre - WORLD_SHIFT) @ world_turn() / WORLD_SCALE
        away = camera - at
        if away @ np.array(out) < 0.2 * np.linalg.norm(away) or self.shown.get(name, 0) >= self.most_views_of.get(name, 99):
            return []
        spot = view.project(into_world(np.array([at])))
        if not spot.inside[0]:
            return []
        self.shown[name] = self.shown.get(name, 0) + 1
        x, y = spot.x[0], spot.y[0]
        return [Sighting(thing, 0.4, Box(x - 16, y - 12, x + 16, y + 12))]

    def cut_out(self, photo: Path, boxes: list[Box]) -> np.ndarray:
        objects = self.objects(self.view_of(photo))
        return np.stack([next(mask for box, mask in objects if box == asked) for asked in boxes])


class PretendTrainer:
    def train(self, dataset: Path, into: Path) -> Path:
        into.mkdir()
        car, neighbour, ground = car_surface(), car_surface() + NEIGHBOUR_AT, ground_surface()
        colour = np.concatenate([np.where(car[:, :1] > 2.25, RED, GREY), np.tile(GREY, (len(neighbour) + len(ground), 1))])
        return write_ply(into / "car.ply", into_world(np.concatenate([car, neighbour, ground])), colour)


def write_ply(path: Path, at: np.ndarray, colour: np.ndarray) -> Path:
    count = len(at)
    size = np.full((count, 3), np.log(0.02 * WORLD_SCALE))
    turn = np.tile([1.0, 0, 0, 0], (count, 1))
    table = np.column_stack([at, size, turn, (colour - 0.5) / 0.28209479177387814, np.full(count, 3.0)]).astype("<f4")
    header = ["ply", "format binary_little_endian 1.0", "comment Vertical axis: y", f"element vertex {count}"]
    header += [f"property float {name}" for name in PLY_COLUMNS] + ["end_header", ""]
    path.write_bytes("\n".join(header).encode("ascii") + table.tobytes())
    return path
