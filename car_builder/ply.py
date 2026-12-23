from pathlib import Path

import numpy as np

from car_builder.scene import Splats

COLOUR_PER_FIRST_HARMONIC = 0.28209479177387814
NUMBER_TYPES = {"float": "<f4", "float32": "<f4", "double": "<f8", "uchar": "u1", "uint8": "u1"}
END_OF_HEADER = b"end_header\n"
LONGEST_HEADER = 65536


def read_splats(path: Path) -> Splats:
    columns = read_columns(path)

    def together(*names: str) -> np.ndarray:
        return np.stack([np.asarray(columns[name], dtype=np.float64) for name in names], axis=1)

    turn = together("rot_0", "rot_1", "rot_2", "rot_3")
    splats = Splats(
        at=together("x", "y", "z"),
        size=np.exp(together("scale_0", "scale_1", "scale_2")),
        turn=turn / np.maximum(np.linalg.norm(turn, axis=1, keepdims=True), 1e-12),
        colour=np.clip(0.5 + COLOUR_PER_FIRST_HARMONIC * together("f_dc_0", "f_dc_1", "f_dc_2"), 0, 1),
        opacity=1 / (1 + np.exp(-np.asarray(columns["opacity"], dtype=np.float64))),
    )
    whole = np.isfinite(np.column_stack([splats.at, splats.size, splats.turn, splats.colour, splats.opacity])).all(axis=1)
    return splats.only(whole)


def read_columns(path: Path) -> np.ndarray:
    with path.open("rb") as file:
        start = file.read(LONGEST_HEADER)
    end = start.find(END_OF_HEADER)
    if end < 0:
        raise ValueError("the splat file has no header")
    lines = start[:end].decode("ascii").split("\n")
    if "format binary_little_endian 1.0" not in lines:
        raise ValueError("the splat file is not little-endian binary")
    elements = [line.split() for line in lines if line.startswith("element ")]
    if len(elements) != 1 or elements[0][1] != "vertex":
        raise ValueError("the splat file holds more than splats")
    fields = [line.split() for line in lines if line.startswith("property ")]
    layout = np.dtype([(name, NUMBER_TYPES[kind]) for _, kind, name in fields])
    return np.memmap(path, dtype=layout, mode="r", offset=end + len(END_OF_HEADER), shape=(int(elements[0][2]),))
