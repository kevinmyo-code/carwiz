import sys
import tempfile
import unittest
from pathlib import Path

import numpy as np

from car_builder.failures import Reason, StageStopped
from car_builder.gsplat_trainer import GsplatTrainer
from car_builder.ply import read_splats
from car_builder.selftests.pretend_car import write_ply

WRITES_SPLATS = """
import pathlib, sys
apart, training, dataset, splats, *rest = sys.argv[1:]
said = dict(zip(rest[::2], rest[1::2]))
ready = apart == "-I" and pathlib.Path(training).is_file() and pathlib.Path(dataset, "images").is_dir() and said["--steps"] == "12"
pathlib.Path(splats).write_bytes(b"splats" if ready else b"")
"""


class GsplatTrainerSelftest(unittest.TestCase):
    def setUp(self) -> None:
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.folder = Path(folder.name)
        self.dataset = self.folder / "dataset"
        (self.dataset / "images").mkdir(parents=True)

    def program(self, script: str) -> Path:
        program = self.folder / "python"
        program.write_text(f"#!{sys.executable}\n{script}")
        program.chmod(0o755)
        return program

    def test_the_splats_come_back_from_the_last_step(self) -> None:
        trainer = GsplatTrainer(self.program(WRITES_SPLATS), steps=12)
        self.assertEqual(trainer.train(self.dataset, self.folder / "splats").read_bytes(), b"splats")

    def test_each_way_to_fail_is_failed_training(self) -> None:
        for name, script, seconds in (
            ("exits with an error", "raise SystemExit(3)", 60),
            ("ends well but writes nothing", "", 60),
            ("never ends", "import time; time.sleep(30)", 1),
        ):
            with self.subTest(name):
                self.assert_training_failed(GsplatTrainer(self.program(script), longest_seconds=seconds), name)

    def test_a_missing_program_is_failed_training(self) -> None:
        self.assert_training_failed(GsplatTrainer(self.folder / "none"), "splats")

    def assert_training_failed(self, trainer: GsplatTrainer, into: str) -> None:
        with self.assertRaises(StageStopped) as raised:
            trainer.train(self.dataset, self.folder / into)
        self.assertEqual(raised.exception.reason, Reason.TRAINING_FAILED)


class PlySelftest(unittest.TestCase):
    def setUp(self) -> None:
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.file = Path(folder.name) / "car.ply"
        self.at = np.array([[1.0, 2.0, 3.0], [4.0, 5.0, 6.0]])
        write_ply(self.file, self.at, np.array([[0.9, 0.1, 0.5], [0.2, 0.3, 0.4]]))

    def test_splats_read_back(self) -> None:
        splats = read_splats(self.file)
        np.testing.assert_allclose(splats.at, self.at)
        np.testing.assert_allclose(splats.colour, [[0.9, 0.1, 0.5], [0.2, 0.3, 0.4]], atol=1e-6)
        np.testing.assert_allclose(splats.opacity, 1 / (1 + np.exp(-3.0)), atol=1e-6)

    def test_a_file_cut_short_is_refused(self) -> None:
        self.file.write_bytes(self.file.read_bytes()[:-8])
        with self.assertRaises(ValueError):
            read_splats(self.file)


if __name__ == "__main__":
    unittest.main()
