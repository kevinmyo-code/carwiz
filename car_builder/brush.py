import subprocess
from dataclasses import dataclass
from pathlib import Path

from car_builder.failures import Reason, StageStopped

SPLAT_FILE = "car.ply"


@dataclass(frozen=True)
class BrushTrainer:
    binary: Path
    steps: int = 30_000
    most_splats: int = 2_000_000
    longest_side: int = 1024
    longest_seconds: int = 2700

    def train(self, dataset: Path, into: Path) -> Path:
        into.mkdir()
        try:
            ended = subprocess.run(
                self.command(dataset, into),
                stdin=subprocess.DEVNULL,
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
                timeout=self.longest_seconds,
                check=False,
            )
        except subprocess.TimeoutExpired:
            raise StageStopped(Reason.TRAINING_FAILED, f"Brush ran longer than {self.longest_seconds} seconds") from None
        except OSError as error:
            raise StageStopped(Reason.TRAINING_FAILED, f"Brush did not start ({type(error).__name__})") from None
        if ended.returncode != 0:
            raise StageStopped(Reason.TRAINING_FAILED, f"Brush exited with {ended.returncode}")
        splats = into / SPLAT_FILE
        if not splats.is_file() or not splats.stat().st_size:
            raise StageStopped(Reason.TRAINING_FAILED, "Brush wrote no splats")
        return splats

    def command(self, dataset: Path, into: Path) -> list[str]:
        return [
            str(self.binary),
            str(dataset),
            "--total-steps",
            str(self.steps),
            "--export-every",
            str(self.steps),
            "--max-resolution",
            str(self.longest_side),
            "--max-splats",
            str(self.most_splats),
            "--export-path",
            str(into),
            "--export-name",
            SPLAT_FILE,
        ]
