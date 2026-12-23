from collections import Counter
from pathlib import Path

from PIL import Image, ImageOps

from car_builder.failures import Reason, StageStopped
from car_builder.walk import Shot

JPEG_QUALITY = 95


def turn_upright(shots: tuple[Shot, ...], photos: Path, into: Path) -> tuple[Shot, ...]:
    into.mkdir()
    sizes = {shot: save_upright(photos / shot.file, into / shot.file) for shot in shots}
    if not sizes:
        raise StageStopped(Reason.PHOTOS_UNREADABLE, "the walk has no photos")
    usual, _ = Counter(sizes.values()).most_common(1)[0]
    for shot in (shot for shot in shots if sizes[shot] != usual):
        (into / shot.file).unlink()
    return tuple(shot for shot in shots if sizes[shot] == usual)


def save_upright(photo: Path, into: Path) -> tuple[int, int]:
    try:
        with Image.open(photo) as stored:
            upright = ImageOps.exif_transpose(stored).convert("RGB")
    except OSError as error:
        raise StageStopped(Reason.PHOTOS_UNREADABLE, f"a photo does not open ({type(error).__name__})") from None
    upright.info.clear()
    upright.save(into, quality=JPEG_QUALITY)
    return upright.size
