import copy
import json
import tempfile
import unittest
from pathlib import Path

from car_builder.failures import StageStopped
from car_builder.pairs import pairs_to_match
from car_builder.selftests.pretend_car import FULL_WALK
from car_builder.walk import WALK_JSON, Shot, read_walk, spread_evenly, widest_gap

GOOD = {
    "frame": {"width": 2048, "height": 1536, "focalPx": 1520.5},
    "shots": [
        {"ring": "low", "slot": 7, "heading": 71.5, "pitch": 3.25, "at": "2026-12-22T15:00:00Z", "file": "low-007.jpg"},
        {"ring": "high", "slot": 35, "heading": 352.0, "pitch": -30.0, "at": "2026-12-22T15:00:00Z", "file": "high-035.jpg"},
    ],
    "version": 1,
}


def changed(*path_and_value) -> dict:
    record = copy.deepcopy(GOOD)
    *path, last, value = path_and_value
    place = record
    for step in path:
        place = place[step]
    place[last] = value
    return record


class WalkSelftest(unittest.TestCase):
    def setUp(self) -> None:
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.folder = Path(folder.name)
        for shot in GOOD["shots"]:
            (self.folder / shot["file"]).write_bytes(b"photo")

    def read(self, text: str):
        (self.folder / WALK_JSON).write_text(text)
        return read_walk(self.folder)

    def test_the_apps_record_is_read(self) -> None:
        walk = self.read(json.dumps(GOOD))
        self.assertEqual(walk.shots, (Shot("low", 7), Shot("high", 35)))
        self.assertAlmostEqual(walk.focal_per_long_side, 1520.5 / 2048)

    def test_a_phone_that_does_not_say_its_focal_length_is_read(self) -> None:
        self.assertIsNone(self.read(json.dumps(changed("frame", "focalPx", None))).focal_per_long_side)

    def test_a_damaged_record_is_refused(self) -> None:
        damaged = {
            "no json": "{",
            "another version": json.dumps(changed("version", 2)),
            "a file elsewhere": json.dumps(changed("shots", 0, "file", "../low-007.jpg")),
            "a slot past the lap": json.dumps(changed("shots", 0, "slot", 36)),
            "an unknown lap": json.dumps(changed("shots", 0, "ring", "roof")),
            "a place twice": json.dumps(changed("shots", [GOOD["shots"][0]] * 2)),
            "no focal length": json.dumps(changed("frame", "focalPx", 0)),
        }
        for name, text in damaged.items():
            with self.subTest(name), self.assertRaises(StageStopped):
                self.read(text)

    def test_the_widest_gap_goes_past_the_front(self) -> None:
        self.assertEqual(widest_gap({3, 12, 20, 30}), 9)
        self.assertEqual(widest_gap({5}), 35)
        self.assertEqual(widest_gap(set()), 36)

    def test_photos_spread_evenly_come_from_each_lap(self) -> None:
        chosen = spread_evenly(list(FULL_WALK.shots), 54)
        self.assertEqual({ring: sum(shot.ring == ring for shot in chosen) for ring in ("low", "eye", "high")}, {"low": 18, "eye": 18, "high": 18})


class PairsSelftest(unittest.TestCase):
    def setUp(self) -> None:
        self.pairs = {frozenset(pair) for pair in pairs_to_match(FULL_WALK.shots)}

    def test_only_photos_of_the_same_side_are_matched(self) -> None:
        self.assertEqual(len(self.pairs), 3 * 36 * 4 + 2 * 36 * 5)
        self.assertNotIn(frozenset((Shot("eye", 0), Shot("eye", 18))), self.pairs)

    def test_a_lap_closes_past_the_front(self) -> None:
        self.assertIn(frozenset((Shot("eye", 35), Shot("eye", 1))), self.pairs)

    def test_the_laps_hold_together(self) -> None:
        self.assertIn(frozenset((Shot("low", 0), Shot("eye", 35))), self.pairs)
        self.assertIn(frozenset((Shot("eye", 4), Shot("high", 4))), self.pairs)


if __name__ == "__main__":
    unittest.main()
