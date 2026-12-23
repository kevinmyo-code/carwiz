import logging
import tempfile
import time
from collections.abc import Callable
from dataclasses import dataclass
from pathlib import Path
from typing import Protocol

from car_builder.failures import BuildFailed
from car_builder.outcome import Outcome
from car_builder.shelf import Shelf

log = logging.getLogger("car_builder")


class BuildsCars(Protocol):
    def build(self, photos: Path, car_zip: Path) -> None: ...


@dataclass(frozen=True)
class Workshop:
    shelf: Shelf
    builder: BuildsCars
    save: Callable[[], None]
    tell: Callable[[Outcome], bool]

    def work(self, build_id: str) -> None:
        began = time.monotonic()
        with tempfile.TemporaryDirectory(prefix="car-") as folder:
            car = Path(folder) / "car.zip"
            reason = self.build(build_id, car)
            self.shelf.finish(build_id, None if reason else car)
        self.save()
        wanted = self.tell(Outcome(build_id, round(time.monotonic() - began), reason))
        if reason or not wanted:
            self.shelf.drop(build_id)
            self.save()

    def build(self, build_id: str, car: Path) -> str | None:
        try:
            self.builder.build(self.shelf.photos_of(build_id), car)
        except BuildFailed as failed:
            log.warning("stage=%s reason=%s detail=%s", failed.stage, failed.reason, failed.detail)
            return failed.reason.value
        return None
