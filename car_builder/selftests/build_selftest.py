import json
import tempfile
import unittest
import zipfile
from pathlib import Path
from unittest import mock

import numpy as np

from car_builder.build import Builder
from car_builder.failures import BuildFailed, Reason, Stage, StageStopped
from car_builder.selftests.pretend_car import FULL_WALK, HALF_LENGTH, TRUE_SPOTS, PretendCameras, PretendEyes, PretendTrainer
from car_builder.walk import WALK_JSON

CAR_LENGTH_METRES = 5.4


class BrokenTrainer:
    def train(self, dataset: Path, into: Path) -> Path:
        into.mkdir()
        (into / "half.ply").write_bytes(b"ply")
        raise StageStopped(Reason.TRAINING_FAILED, "training exited with 1")


class CrashingTrainer:
    def train(self, dataset: Path, into: Path) -> Path:
        raise RuntimeError(f"cannot read {dataset}")


class BuildSelftest(unittest.TestCase):
    def setUp(self) -> None:
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.photos, self.out, self.temporary = (Path(folder.name) / name for name in ("walk", "out", "temporary"))
        for place in (self.photos, self.out, self.temporary):
            place.mkdir()
        shots = [{"ring": shot.ring, "slot": shot.slot, "file": shot.file} for shot in FULL_WALK.shots]
        record = {"version": 1, "frame": {"width": 400, "height": 300, "focalPx": None}, "shots": shots}
        (self.photos / WALK_JSON).write_text(json.dumps(record))
        for shot in FULL_WALK.shots:
            (self.photos / shot.file).write_bytes(b"photo")
        self.car_zip = self.out / "car.zip"
        moved = mock.patch.object(tempfile, "tempdir", str(self.temporary))
        moved.start()
        self.addCleanup(moved.stop)

    def build(self, cameras=None, eyes=None, trainer=None) -> dict:
        Builder(cameras or PretendCameras(), eyes or PretendEyes(), trainer or PretendTrainer()).build(self.photos, self.car_zip)
        with zipfile.ZipFile(self.car_zip) as archive:
            self.assertEqual(sorted(archive.namelist()), ["car.bin", "car.json"])
            self.bin = archive.read("car.bin")
            return json.loads(archive.read("car.json"))

    def failure(self, **stages) -> BuildFailed:
        with self.assertRaises(BuildFailed) as raised:
            self.build(**stages)
        self.assertEqual(list(self.out.iterdir()), [])
        self.assertEqual(list(self.temporary.iterdir()), [])
        self.assertNotIn(str(self.temporary), str(raised.exception))
        return raised.exception

    def drawn(self, car: dict) -> tuple[np.ndarray, np.ndarray]:
        records = np.frombuffer(self.bin, dtype=[("at", "<u2", 3), ("rest", "u1", 6), ("colour", "u1", 4)])
        low, high = np.array(car["min"]), np.array(car["max"])
        return low + (high - low) * records["at"] / 65535, records["colour"] / 255

    def test_the_zip_holds_the_circled_car_in_metres_with_its_front_ahead(self) -> None:
        car = self.build()
        self.assertEqual(len(self.bin), 16 * car["count"])
        at, colour = self.drawn(car)
        red = (colour[:, 0] > 0.8) & (colour[:, 1] < 0.2)
        self.assertGreater(np.count_nonzero(red), 100)
        np.testing.assert_allclose(at[red, 0], CAR_LENGTH_METRES / 2, atol=0.1)
        self.assertAlmostEqual(np.ptp(at[:, 0]), CAR_LENGTH_METRES, delta=0.1)
        self.assertLess(np.abs(at[:, 2]).max(), 1.1)
        self.assertGreater(at[:, 1].min(), 0)
        self.assertAlmostEqual(at[:, 1].max(), 1.76, delta=0.1)

    def test_each_part_is_where_the_photos_show_it(self) -> None:
        car = self.build()
        parts = {part["id"]: part for part in car["parts"]}
        self.assertEqual(set(parts), set(TRUE_SPOTS))
        for name, (_, at, _) in TRUE_SPOTS.items():
            off = np.linalg.norm(np.array(parts[name]["at"]) - np.array(at) * CAR_LENGTH_METRES / (2 * HALF_LENGTH))
            self.assertLess(off, 0.3, name)

    def test_a_part_seen_twice_is_left_out(self) -> None:
        car = self.build(eyes=PretendEyes(most_views_of={"hood": 2, "tail-left": 2}))
        self.assertEqual({part["id"] for part in car["parts"]}, set(TRUE_SPOTS) - {"hood", "tail-left"})

    def test_the_working_files_go_after_a_build(self) -> None:
        self.build()
        self.assertEqual(list(self.temporary.iterdir()), [])

    def test_a_parked_neighbour_is_not_the_car(self) -> None:
        failed = self.failure(eyes=PretendEyes(sees_the_car=False))
        self.assertEqual((failed.stage, failed.reason), (Stage.MASKS, Reason.NO_CAR_FOUND))

    def test_a_walk_that_began_at_a_side_has_no_known_front(self) -> None:
        failed = self.failure(cameras=PretendCameras(slots_late=9), eyes=PretendEyes(slots_late=9))
        self.assertEqual((failed.stage, failed.reason), (Stage.FRAME, Reason.FRONT_NOT_KNOWN))

    def test_failed_training_names_its_stage(self) -> None:
        failed = self.failure(trainer=BrokenTrainer())
        self.assertEqual((failed.stage, failed.reason), (Stage.TRAIN, Reason.TRAINING_FAILED))

    def test_an_unforeseen_error_names_its_stage_and_no_path(self) -> None:
        failed = self.failure(trainer=CrashingTrainer())
        self.assertEqual((failed.stage, failed.reason, failed.detail), (Stage.TRAIN, Reason.BUILDER_BROKE, "RuntimeError"))

    def test_a_missing_photo_stops_the_build(self) -> None:
        (self.photos / "low-000.jpg").unlink()
        failed = self.failure()
        self.assertEqual((failed.stage, failed.reason), (Stage.PHOTOS, Reason.PHOTOS_UNREADABLE))


if __name__ == "__main__":
    unittest.main()
