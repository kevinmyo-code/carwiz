import re
import unittest
from pathlib import Path

from car_builder.spots import SPOTS

ROOT = Path(__file__).resolve().parents[2]
CAR_3D = ROOT / "shared/garage/src/commonMain/kotlin/app/otto/garage/model3d"


def read(file: Path) -> str:
    return file.read_text(encoding="utf-8")


class AppSelftest(unittest.TestCase):
    def test_the_app_knows_each_spot(self) -> None:
        known = re.findall(r'^    \w+\("([\w-]+)", CarPart\.', read(CAR_3D / "CarSpot.kt"), re.MULTILINE)
        self.assertEqual(sorted(spot.id for spot in SPOTS), sorted(known))


if __name__ == "__main__":
    unittest.main()
