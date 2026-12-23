import re
import unittest
from pathlib import Path

from car_builder.frame import DRAWN_CAR_LENGTH_METRES
from car_builder.pack import SPLAT_RECORD
from car_builder.spots import SPOTS
from car_builder.walk import RINGS, SLOTS

ROOT = Path(__file__).resolve().parents[2]
CAR_3D = ROOT / "shared/garage/src/commonMain/kotlin/app/otto/garage/model3d"
STAGE = ROOT / "androidApp/src/main/assets/car3d/stage.js"
WALK = ROOT / "shared/garage/src/commonMain/kotlin/app/otto/garage/walk"


def read(file: Path) -> str:
    return file.read_text(encoding="utf-8")


class AppSelftest(unittest.TestCase):
    def test_the_app_knows_each_spot(self) -> None:
        known = re.findall(r'^    \w+\("([\w-]+)", CarPart\.', read(CAR_3D / "CarSpot.kt"), re.MULTILINE)
        self.assertEqual(sorted(spot.id for spot in SPOTS), sorted(known))

    def test_the_app_reads_as_many_bytes_a_splat(self) -> None:
        size = re.search(r"BYTES_A_SPLAT = (\d+)L", read(CAR_3D / "Car3dModel.kt"))
        self.assertEqual(SPLAT_RECORD.itemsize, int(size.group(1)))

    def test_the_app_draws_every_car_at_the_length_it_is_built_to(self) -> None:
        half = re.search(r"halfLength = ([\d.]+)", read(STAGE))
        self.assertEqual(DRAWN_CAR_LENGTH_METRES, 2 * float(half.group(1)))

    def test_the_app_walks_the_same_rings_and_slots(self) -> None:
        rings = read(WALK / "WalkRing.kt")
        self.assertEqual(SLOTS, int(re.search(r"const val SLOTS = (\d+)", rings).group(1)))
        self.assertEqual(list(RINGS), re.findall(r'@SerialName\("(\w+)"\)', rings))


if __name__ == "__main__":
    unittest.main()
