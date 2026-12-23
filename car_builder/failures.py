import logging
import time
from collections.abc import Iterator
from contextlib import contextmanager
from enum import StrEnum

log = logging.getLogger("car_builder")


class Stage(StrEnum):
    PHOTOS = "photos"
    CAMERAS = "cameras"
    MASKS = "masks"
    TRAIN = "train"
    CROP = "crop"
    FRAME = "frame"
    PARTS = "parts"
    PACK = "pack"


class Reason(StrEnum):
    PHOTOS_UNREADABLE = "photos_unreadable"
    TOO_FEW_PHOTOS_PLACED = "too_few_photos_placed"
    NO_CAR_FOUND = "no_car_found"
    TRAINING_FAILED = "training_failed"
    CAR_NOT_SEPARATED = "car_not_separated"
    FRONT_NOT_KNOWN = "front_not_known"
    BUILDER_BROKE = "builder_broke"


class StageStopped(Exception):
    def __init__(self, reason: Reason, detail: str) -> None:
        super().__init__(f"{reason}: {detail}")
        self.reason = reason
        self.detail = detail


class BuildFailed(Exception):
    def __init__(self, stage: Stage, reason: Reason, detail: str) -> None:
        super().__init__(f"{stage} stopped with {reason}: {detail}")
        self.stage = stage
        self.reason = reason
        self.detail = detail


@contextmanager
def running(stage: Stage) -> Iterator[None]:
    began = time.monotonic()
    try:
        yield
        log.info("stage=%s seconds=%.1f", stage, time.monotonic() - began)
    except StageStopped as stopped:
        raise BuildFailed(stage, stopped.reason, stopped.detail) from None
    except Exception as error:
        raise BuildFailed(stage, Reason.BUILDER_BROKE, type(error).__name__) from None
