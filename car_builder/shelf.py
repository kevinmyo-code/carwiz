import json
import os
import re
import shutil
import time
from dataclasses import dataclass
from pathlib import Path

from car_builder.walk import RINGS, SLOTS, WALK_JSON, parse_walk

BUILD_ID = re.compile(r"[A-Za-z0-9_-]{22}")
PHOTO_BYTES = 6 * 1024 * 1024
PHOTO_NAMES = frozenset(f"{ring}-{slot:03}.jpg" for ring in RINGS for slot in range(SLOTS))
JPEG = b"\xff\xd8\xff"
PHOTOS_KEPT_SECONDS = 24 * 3600
CAR_KEPT_SECONDS = 7 * 24 * 3600


class Refused(Exception):
    pass


class AlreadyStarted(Exception):
    pass


@dataclass(frozen=True)
class Shelf:
    root: Path

    def photos_of(self, build_id: str) -> Path:
        return self.place(build_id) / "photos"

    def car_of(self, build_id: str) -> Path:
        return self.place(build_id) / "car.zip"

    def started(self, build_id: str) -> bool:
        return (self.place(build_id) / "started").exists()

    def put(self, build_id: str, name: str, content: bytes) -> None:
        if name != WALK_JSON and (name not in PHOTO_NAMES or not content.startswith(JPEG)):
            raise Refused("not a photo of the walk")
        if self.started(build_id):
            raise AlreadyStarted
        photos = self.photos_of(build_id)
        photos.mkdir(parents=True, exist_ok=True)
        arriving = photos / f"{name}.arriving"
        arriving.write_bytes(content)
        arriving.replace(photos / name)

    def start(self, build_id: str) -> list[str]:
        if self.started(build_id):
            raise AlreadyStarted
        missing = self.missing(build_id)
        if not missing:
            (self.place(build_id) / "started").touch()
        return missing

    def unstart(self, build_id: str) -> None:
        (self.place(build_id) / "started").unlink()

    def missing(self, build_id: str) -> list[str]:
        photos = self.photos_of(build_id)
        if not (photos / WALK_JSON).is_file():
            return [WALK_JSON]
        try:
            walk = parse_walk(json.loads((photos / WALK_JSON).read_text(encoding="utf-8")))
        except (ValueError, KeyError, TypeError):
            raise Refused("walk.json is damaged") from None
        return [shot.file for shot in walk.shots if not (photos / shot.file).is_file()]

    def finish(self, build_id: str, car: Path | None) -> None:
        shutil.rmtree(self.photos_of(build_id), ignore_errors=True)
        if car is not None:
            arriving = self.place(build_id) / "car.arriving"
            shutil.copyfile(car, arriving)
            arriving.replace(self.car_of(build_id))

    def drop(self, build_id: str) -> None:
        shutil.rmtree(self.photos_of(build_id), ignore_errors=True)
        self.car_of(build_id).unlink(missing_ok=True)

    def sweep(self, now: float | None = None) -> int:
        now = time.time() if now is None else now
        old = [place for place in self.root.iterdir() if BUILD_ID.fullmatch(place.name) and self.is_old(place, now)]
        for place in old:
            shutil.rmtree(place, ignore_errors=True)
        return len(old)

    def is_old(self, place: Path, now: float) -> bool:
        kept = CAR_KEPT_SECONDS if self.car_of(place.name).exists() else PHOTOS_KEPT_SECONDS
        return now - os.stat(place).st_mtime > kept

    def place(self, build_id: str) -> Path:
        if not BUILD_ID.fullmatch(build_id):
            raise Refused("not a build id")
        return self.root / build_id
