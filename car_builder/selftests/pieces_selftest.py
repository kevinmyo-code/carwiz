import unittest

import numpy as np

from car_builder.pieces import in_big_pieces

CELL = 0.1


def block(count: int, corner: float) -> np.ndarray:
    return corner + np.random.default_rng(1).uniform(0, 3 * CELL, size=(count, 3))


class PiecesSelftest(unittest.TestCase):
    def test_a_loose_wheel_stays_and_a_speck_goes(self) -> None:
        body, wheel, speck = block(9_000, 0), block(800, 2), block(60, 4)
        kept = in_big_pieces(np.concatenate([body, wheel, speck]), CELL, fewest_in_cell=2, least_share=0.01)
        np.testing.assert_array_equal(kept, np.repeat([True, True, False], [len(body), len(wheel), len(speck)]))

    def test_points_too_thin_for_a_piece_all_go(self) -> None:
        self.assertFalse(in_big_pieces(np.arange(30.0).reshape(-1, 3), CELL, fewest_in_cell=2, least_share=0.01).any())


if __name__ == "__main__":
    unittest.main()
