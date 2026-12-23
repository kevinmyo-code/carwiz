from dataclasses import dataclass, replace

import numpy as np

from car_builder.walk import Shot

NEAREST_DEPTH = 1e-6


@dataclass(frozen=True)
class View:
    shot: Shot
    turn: np.ndarray
    centre: np.ndarray
    focal: tuple[float, float]
    principal: tuple[float, float]
    size: tuple[int, int]

    @property
    def forward(self) -> np.ndarray:
        return self.turn[2]

    @property
    def up(self) -> np.ndarray:
        return -self.turn[1]

    def project(self, points: np.ndarray) -> "Projected":
        seen = (points - self.centre) @ self.turn.T
        depth = seen[:, 2]
        ahead = np.maximum(depth, NEAREST_DEPTH)
        x = seen[:, 0] / ahead * self.focal[0] + self.principal[0]
        y = seen[:, 1] / ahead * self.focal[1] + self.principal[1]
        width, height = self.size
        inside = (depth > NEAREST_DEPTH) & (x >= 0) & (x < width) & (y >= 0) & (y < height)
        return Projected(x, y, depth, inside)

    def point_at(self, x: float, y: float, depth: float) -> np.ndarray:
        seen = np.array([(x - self.principal[0]) / self.focal[0], (y - self.principal[1]) / self.focal[1], 1])
        return self.centre + depth * seen @ self.turn


@dataclass(frozen=True)
class Projected:
    x: np.ndarray
    y: np.ndarray
    depth: np.ndarray
    inside: np.ndarray


@dataclass(frozen=True)
class Splats:
    at: np.ndarray
    size: np.ndarray
    turn: np.ndarray
    colour: np.ndarray
    opacity: np.ndarray

    def __len__(self) -> int:
        return len(self.at)

    def only(self, chosen: np.ndarray) -> "Splats":
        return Splats(self.at[chosen], self.size[chosen], self.turn[chosen], self.colour[chosen], self.opacity[chosen])

    def spread_along(self, direction: np.ndarray) -> np.ndarray:
        w, axis = self.turn[:, :1], self.turn[:, 1:]
        across = np.cross(axis, direction)
        in_own_axes = direction + 2 * (np.cross(axis, across) - w * across)
        return np.linalg.norm(in_own_axes * self.size, axis=1)


@dataclass(frozen=True)
class Ground:
    up: np.ndarray
    level: float

    def height_of(self, points: np.ndarray) -> np.ndarray:
        return points @ self.up - self.level


@dataclass(frozen=True)
class CarFrame:
    axes: np.ndarray
    origin: np.ndarray
    metres_per_unit: float

    def place(self, points: np.ndarray) -> np.ndarray:
        return (points - self.origin) @ self.axes.T * self.metres_per_unit

    def place_view(self, view: View) -> View:
        return replace(view, turn=view.turn @ self.axes.T, centre=self.place(view.centre[None])[0])

    def place_splats(self, splats: Splats) -> Splats:
        return replace(
            splats,
            at=self.place(splats.at),
            size=splats.size * self.metres_per_unit,
            turn=turned_by(self.axes, splats.turn),
        )


def turned_by(axes: np.ndarray, quaternions: np.ndarray) -> np.ndarray:
    w0, x0, y0, z0 = quaternion_of(axes)
    w1, x1, y1, z1 = quaternions.T
    return np.stack(
        [
            w0 * w1 - x0 * x1 - y0 * y1 - z0 * z1,
            w0 * x1 + x0 * w1 + y0 * z1 - z0 * y1,
            w0 * y1 - x0 * z1 + y0 * w1 + z0 * x1,
            w0 * z1 + x0 * y1 - y0 * x1 + z0 * w1,
        ],
        axis=1,
    )


def quaternion_of(turn: np.ndarray) -> np.ndarray:
    (a, b, c), (d, e, f), (g, h, i) = turn
    fourfold = np.array(
        [
            [a + e + i, h - f, c - g, d - b],
            [h - f, a - e - i, b + d, c + g],
            [c - g, b + d, e - a - i, f + h],
            [d - b, c + g, f + h, i - a - e],
        ]
    )
    _, vectors = np.linalg.eigh(fourfold)
    return vectors[:, -1]
