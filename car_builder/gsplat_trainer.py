import subprocess
import sys
from dataclasses import dataclass
from pathlib import Path

from car_builder.failures import Reason, StageStopped

SPLAT_FILE = "car.ply"
TRAINING = Path(__file__).with_name("gsplat_training.py")


@dataclass(frozen=True)
class GsplatTrainer:
    python: Path
    steps: int = 15_000
    most_splats: int = 2_000_000
    longest_side: int = 1024
    longest_seconds: int = 1500

    def train(self, dataset: Path, into: Path) -> Path:
        into.mkdir()
        splats = into / SPLAT_FILE
        try:
            ended = subprocess.run(
                self.command(dataset, splats),
                stdin=subprocess.DEVNULL,
                stdout=sys.stderr.fileno(),
                timeout=self.longest_seconds,
                check=False,
            )
        except subprocess.TimeoutExpired:
            raise StageStopped(Reason.TRAINING_FAILED, f"training ran longer than {self.longest_seconds} seconds") from None
        except OSError as error:
            raise StageStopped(Reason.TRAINING_FAILED, f"training did not start ({type(error).__name__})") from None
        if ended.returncode != 0:
            raise StageStopped(Reason.TRAINING_FAILED, f"training exited with {ended.returncode}")
        if not splats.is_file() or not splats.stat().st_size:
            raise StageStopped(Reason.TRAINING_FAILED, "training wrote no splats")
        return splats

    def command(self, dataset: Path, splats: Path) -> list[str]:
        return [
            str(self.python),
            "-I",
            str(TRAINING),
            str(dataset),
            str(splats),
            "--steps",
            str(self.steps),
            "--longest-side",
            str(self.longest_side),
            "--most-splats",
            str(self.most_splats),
        ]
