from itertools import combinations

from car_builder.walk import RINGS, Shot, slots_between

SLOTS_MATCHED_BY_RINGS_APART = {0: 4, 1: 2}


def look_at_the_same_side(one: Shot, other: Shot) -> bool:
    rings_apart = abs(RINGS.index(one.ring) - RINGS.index(other.ring))
    reach = SLOTS_MATCHED_BY_RINGS_APART.get(rings_apart)
    return reach is not None and slots_between(one.slot, other.slot) <= reach


def pairs_to_match(shots: tuple[Shot, ...]) -> list[tuple[Shot, Shot]]:
    return [pair for pair in combinations(shots, 2) if look_at_the_same_side(*pair)]
