from dataclasses import dataclass
from pathlib import Path

import numpy as np
import pycolmap
from PIL import Image

from car_builder.failures import Reason, StageStopped
from car_builder.features import AlikedLightGlue
from car_builder.pairs import pairs_to_match
from car_builder.scene import View
from car_builder.upright import turn_upright
from car_builder.walk import SLOTS, Shot, Walk, widest_gap

CAMERA_MODEL = "SIMPLE_RADIAL"
PHONE_MAIN_LENS_FOCAL_PER_LONG_SIDE = 0.75
LEAST_POINTS_TO_PLACE_A_PHOTO = 60
LEAST_SHARE_PLACED = 0.6
LEAST_PHOTOS_PLACED = 20
WIDEST_GAP_PLACED = SLOTS // 4
SEED = 0

pycolmap.logging.minloglevel = pycolmap.logging.FATAL


@dataclass(frozen=True)
class PlacedPhotos:
    views: tuple[View, ...]
    dataset: Path

    def photo_of(self, view: View) -> Path:
        return self.dataset / "images" / view.shot.file


@dataclass(frozen=True)
class ColmapCameras:
    threads: int = -1

    def place(self, walk: Walk, photos: Path, work: Path) -> PlacedPhotos:
        upright = work / "upright"
        shots = turn_upright(walk.shots, photos, upright)
        database = work / "matches.db"
        self.keep_matches(shots, walk.focal_per_long_side, upright, database)
        model = self.largest_model(upright, database, work / "models")
        placed = {image.name for image in model.images.values() if image.has_pose}
        require_enough(len(walk.shots), [shot for shot in shots if shot.file in placed])
        return self.without_lens_curve(model, upright, work, shots)

    def keep_matches(self, shots: tuple[Shot, ...], focal: float | None, upright: Path, database: Path) -> None:
        with Image.open(upright / shots[0].file) as first:
            width, height = first.size
        pycolmap.Database.open(database).close()
        pycolmap.import_images(
            database,
            upright,
            camera_mode=pycolmap.CameraMode.SINGLE,
            image_names=[shot.file for shot in shots],
            options=reader_options(width, height, focal),
        )
        finder = AlikedLightGlue(max(self.threads, 0))
        pairs = pairs_to_match(shots)
        with pycolmap.Database.open(database) as kept:
            numbers = {image.name: image.image_id for image in kept.read_all_images()}
            features = {}
            for shot in shots:
                with Image.open(upright / shot.file) as photo:
                    features[shot] = finder.find(photo)
                kept.write_keypoints(numbers[shot.file], features[shot].at)
            for one, other in pairs:
                matches = finder.match(features[one], features[other])
                kept.write_matches(numbers[one.file], numbers[other.file], matches)
        listed = database.with_suffix(".txt")
        listed.write_text("".join(f"{one.file} {other.file}\n" for one, other in pairs), encoding="utf-8")
        pycolmap.verify_matches(database, listed)

    def largest_model(self, upright: Path, database: Path, models: Path) -> pycolmap.Reconstruction:
        models.mkdir()
        pycolmap.set_random_seed(SEED)
        options = pycolmap.IncrementalPipelineOptions(num_threads=self.threads, random_seed=SEED)
        options.mapper.abs_pose_min_num_inliers = LEAST_POINTS_TO_PLACE_A_PHOTO
        found = pycolmap.incremental_mapping(database, upright, models, options)
        if not found:
            raise StageStopped(Reason.TOO_FEW_PHOTOS_PLACED, "no photo was placed")
        return max(found.values(), key=lambda model: model.num_reg_images())

    def without_lens_curve(self, model: pycolmap.Reconstruction, upright: Path, work: Path, shots: tuple[Shot, ...]) -> PlacedPhotos:
        curved, dataset = work / "curved", work / "dataset"
        curved.mkdir()
        model.write(curved)
        pycolmap.undistort_images(dataset, curved, upright, num_threads=self.threads)
        flat = pycolmap.Reconstruction(dataset / "sparse")
        by_file = {shot.file: shot for shot in shots}
        views = tuple(view_of(image, by_file[image.name]) for image in flat.images.values() if image.has_pose)
        return PlacedPhotos(tuple(sorted(views, key=lambda view: view.shot.file)), dataset)


def reader_options(width: int, height: int, focal_per_long_side: float | None) -> pycolmap.ImageReaderOptions:
    options = pycolmap.ImageReaderOptions(
        camera_model=CAMERA_MODEL, default_focal_length_factor=PHONE_MAIN_LENS_FOCAL_PER_LONG_SIDE
    )
    if focal_per_long_side is not None:
        options.camera_params = f"{focal_per_long_side * max(width, height)},{width / 2},{height / 2},0"
    return options


def require_enough(taken: int, placed: list[Shot]) -> None:
    gap = widest_gap({shot.slot for shot in placed})
    if len(placed) < max(LEAST_PHOTOS_PLACED, LEAST_SHARE_PLACED * taken) or gap > WIDEST_GAP_PLACED:
        raise StageStopped(
            Reason.TOO_FEW_PHOTOS_PLACED, f"{len(placed)} of {taken} photos placed, widest gap {gap} of {SLOTS} slots"
        )


def view_of(image: pycolmap.Image, shot: Shot) -> View:
    camera = image.camera
    pose = image.cam_from_world()
    return View(
        shot=shot,
        turn=np.asarray(pose.rotation.matrix()),
        centre=np.asarray(image.projection_center()),
        focal=(camera.focal_length_x, camera.focal_length_y),
        principal=(camera.principal_point_x, camera.principal_point_y),
        size=(camera.width, camera.height),
    )
