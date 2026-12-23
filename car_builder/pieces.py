from collections import Counter, deque
from itertools import product

import numpy as np

NEIGHBOURS = [step for step in product((-1, 0, 1), repeat=3) if step != (0, 0, 0)]


def in_biggest_piece(points: np.ndarray, cell: float, fewest_in_cell: int) -> np.ndarray:
    cells = list(map(tuple, np.floor((points - points.min(axis=0)) / cell).astype(int).tolist()))
    held = Counter(cells)
    full = {place for place, count in held.items() if count >= fewest_in_cell}
    biggest = max(pieces_of(full), key=lambda piece: sum(held[place] for place in piece), default=set())
    return np.array([place in biggest for place in cells], dtype=bool)


def pieces_of(full: set[tuple[int, int, int]]) -> list[set[tuple[int, int, int]]]:
    left, pieces = set(full), []
    while left:
        first = left.pop()
        piece, edge = {first}, deque([first])
        while edge:
            x, y, z = edge.popleft()
            touching = {(x + dx, y + dy, z + dz) for dx, dy, dz in NEIGHBOURS} & left
            left -= touching
            piece |= touching
            edge.extend(touching)
        pieces.append(piece)
    return pieces
