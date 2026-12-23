from dataclasses import dataclass

import numpy as np
import onnxruntime
from PIL import Image

from car_builder.failures import Reason, StageStopped
from car_builder.weights import ALIKED_LIGHTGLUE, ALIKED_N16ROT, fetched

LONGEST_SIDE = 1600
SIDE_MULTIPLE = 32
MOST_FEATURES = 2048
LEAST_FEATURE_SCORE = 0.2
LEAST_MATCH_SCORE = 0.1
PIXEL_CENTRE = 0.5


@dataclass(frozen=True)
class Features:
    at: np.ndarray
    descriptors: np.ndarray
    photo_size: tuple[int, int]


def model(path: str, threads: int) -> onnxruntime.InferenceSession:
    options = onnxruntime.SessionOptions()
    options.intra_op_num_threads = threads
    options.log_severity_level = 3
    if "CUDAExecutionProvider" in onnxruntime.get_available_providers():
        onnxruntime.preload_dlls()
    wanted = [name for name in ("CUDAExecutionProvider", "CPUExecutionProvider") if name in onnxruntime.get_available_providers()]
    session = onnxruntime.InferenceSession(path, options, providers=wanted)
    if session.get_providers()[0] != wanted[0]:
        raise StageStopped(Reason.BUILDER_BROKE, "ONNX Runtime does not reach the graphics card")
    return session


def padded(pixels: np.ndarray) -> np.ndarray:
    height, width = pixels.shape[:2]
    return np.pad(pixels, ((0, -height % SIDE_MULTIPLE), (0, -width % SIDE_MULTIPLE), (0, 0)), mode="edge")


class AlikedLightGlue:
    def __init__(self, threads: int) -> None:
        self.extractor = model(str(fetched(ALIKED_N16ROT)), threads)
        self.matcher = model(str(fetched(ALIKED_LIGHTGLUE)), threads)

    def find(self, photo: Image.Image) -> Features:
        shrink = min(1.0, LONGEST_SIDE / max(photo.size))
        small = photo.resize((round(photo.width * shrink), round(photo.height * shrink)), Image.Resampling.LANCZOS)
        pixels = padded(np.asarray(small, dtype=np.float32) / 255)
        spots, descriptors, scores = self.extractor.run(
            None,
            {
                "image": pixels.transpose(2, 0, 1)[None],
                "max_keypoints": np.array(MOST_FEATURES, dtype=np.int64),
                "min_score": np.array(LEAST_FEATURE_SCORE, dtype=np.float32),
            },
        )
        padded_size = np.array([pixels.shape[1], pixels.shape[0]])
        at = (spots[0] + 1) * (padded_size - 1) / 2 + PIXEL_CENTRE
        kept = (scores[0] >= LEAST_FEATURE_SCORE) & (at >= 0).all(axis=1) & (at < small.size).all(axis=1)
        stretch = np.array(photo.size) / np.array(small.size)
        return Features((at[kept] * stretch).astype(np.float32), descriptors[0][kept], photo.size)

    def match(self, one: Features, other: Features) -> np.ndarray:
        if not len(one.at) or not len(other.at):
            return np.empty((0, 2), dtype=np.uint32)
        partner, scores = self.matcher.run(
            None,
            {
                "kpts0": one.at[None] - np.float32(PIXEL_CENTRE),
                "kpts1": other.at[None] - np.float32(PIXEL_CENTRE),
                "desc0": one.descriptors[None],
                "desc1": other.descriptors[None],
                "image_size0": np.array([one.photo_size], dtype=np.float32),
                "image_size1": np.array([other.photo_size], dtype=np.float32),
            },
        )
        found = np.flatnonzero((partner >= 0) & (scores >= LEAST_MATCH_SCORE))
        return np.column_stack([found, partner[found]]).astype(np.uint32)
