import unittest

import numpy as np

from car_builder.scene import Splats, quaternion_of


class SplatsSelftest(unittest.TestCase):
    def test_a_turned_splat_spreads_where_its_long_side_points(self) -> None:
        tilt = np.radians(30)
        turn = np.array([[np.cos(tilt), -np.sin(tilt), 0], [np.sin(tilt), np.cos(tilt), 0], [0, 0, 1]])
        splat = Splats(np.zeros((1, 3)), np.array([[2.0, 0, 0]]), quaternion_of(turn)[None], np.zeros((1, 3)), np.ones(1))
        for direction, spread in (((1, 0, 0), 2 * np.cos(tilt)), ((0, 1, 0), 2 * np.sin(tilt)), ((0, 0, 1), 0)):
            with self.subTest(direction):
                np.testing.assert_allclose(splat.spread_along(np.array(direction, dtype=float)), [spread], atol=1e-9)
        leaning = np.array([np.cos(tilt), np.sin(tilt), 0])
        np.testing.assert_allclose(splat.spread_along(leaning), [2], atol=1e-9)


if __name__ == "__main__":
    unittest.main()
