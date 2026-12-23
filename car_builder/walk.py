import json
import math
from dataclasses import dataclass
from pathlib import Path

from car_builder.failures import Reason, StageStopped

SLOTS = 36
RINGS = ("low", "eye", "high")
WALK_JSON = "walk.json"
WALK_VERSION = 1


@dataclass(frozen=True)
class Shot:
    ring: str
    slot: int

    def __post_init__(self) -> None:
        if self.ring not in RINGS or type(self.slot) is not int or not 0 <= self.slot < SLOTS:
            raise ValueError("no such place on the walk")

    @property
    def file(self) -> str:
        return f"{self.ring}-{self.slot:03}.jpg"

    @property
    def bearing(self) -> float:
        return self.slot * math.tau / SLOTS


@dataclass(frozen=True)
class Walk:
    shots: tuple[Shot, ...]
    focal_per_long_side: float | None


def read_walk(folder: Path) -> Walk:
    try:
        walk = parse_walk(json.loads((folder / WALK_JSON).read_text(encoding="utf-8")))
    except (OSError, ValueError, KeyError, TypeError) as error:
        raise StageStopped(Reason.PHOTOS_UNREADABLE, f"walk.json is damaged ({type(error).__name__})") from None
    missing = sum(not (folder / shot.file).is_file() for shot in walk.shots)
    if missing:
        raise StageStopped(Reason.PHOTOS_UNREADABLE, f"{missing} of {len(walk.shots)} photos are missing")
    return walk


def parse_walk(record: dict) -> Walk:
    if record["version"] != WALK_VERSION:
        raise ValueError("unknown walk version")
    shots = tuple(parse_shot(shot) for shot in record["shots"])
    if len(set(shots)) != len(shots):
        raise ValueError("a place on the walk is there twice")
    frame = record["frame"]
    long_side = max(frame["width"], frame["height"])
    focal = frame["focalPx"]
    if long_side <= 0 or (focal is not None and not 0 < focal < math.inf):
        raise ValueError("the frame is not a photo")
    return Walk(shots, None if focal is None else focal / long_side)


def parse_shot(record: dict) -> Shot:
    shot = Shot(record["ring"], record["slot"])
    if record["file"] != shot.file:
        raise ValueError("the photo is not named for its place")
    return shot


def slots_between(one: int, other: int) -> int:
    apart = abs(one - other) % SLOTS
    return min(apart, SLOTS - apart)


def widest_gap(slots: set[int]) -> int:
    if not slots:
        return SLOTS
    ordered = sorted(slots)
    following = [*ordered[1:], ordered[0] + SLOTS]
    return max(after - before - 1 for before, after in zip(ordered, following, strict=True))


def spread_evenly(shots: list[Shot], count: int) -> list[Shot]:
    ordered = sorted(shots, key=lambda shot: (RINGS.index(shot.ring), shot.slot))
    if len(ordered) <= count:
        return ordered
    return [ordered[index * len(ordered) // count] for index in range(count)]
