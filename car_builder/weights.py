import hashlib
import os
import urllib.request
from dataclasses import dataclass
from pathlib import Path

WEIGHTS_FOLDER_SETTING = "CAR_BUILDER_WEIGHTS"
DOWNLOAD_SECONDS = 120


@dataclass(frozen=True)
class WeightsFile:
    url: str
    sha256: str

    @property
    def name(self) -> str:
        return self.url.rsplit("/", 1)[-1]


@dataclass(frozen=True)
class HubModel:
    name: str
    revision: str


COLMAP_WEIGHTS = "https://github.com/colmap/colmap/releases/download/3.13.0/"
ALIKED_N16ROT = WeightsFile(
    COLMAP_WEIGHTS + "aliked-n16rot.onnx",
    "39c423d0a6f03d39ec89d3d1d61853765c2fb6a8b8381376c703e5758778a547",
)
ALIKED_LIGHTGLUE = WeightsFile(
    COLMAP_WEIGHTS + "aliked-lightglue.onnx",
    "b9a5de7204648b18a8cf5dcac819f9d30de1a5961ef03756803c8b86c2dceb8d",
)
OWLV2 = HubModel("google/owlv2-base-patch16-ensemble", "cfd3195ba4ea9592eec887ded089f4c08eff231d")
SAM2 = HubModel("facebook/sam2.1-hiera-small", "ee5bba1d82bb8749febdf90f45e84b687142ba03")


def weights_folder() -> Path:
    return Path(os.environ.get(WEIGHTS_FOLDER_SETTING) or Path.home() / ".cache" / "car_builder")


def fetched(weights: WeightsFile) -> Path:
    folder = weights_folder()
    kept = folder / weights.name
    if kept.is_file() and sha256_of(kept.read_bytes()) == weights.sha256:
        return kept
    with urllib.request.urlopen(weights.url, timeout=DOWNLOAD_SECONDS) as answer:
        data = answer.read()
    if sha256_of(data) != weights.sha256:
        raise ValueError(f"{weights.name} is not the pinned file")
    folder.mkdir(parents=True, exist_ok=True)
    arriving = folder / f"{weights.name}.{os.getpid()}"
    arriving.write_bytes(data)
    arriving.replace(kept)
    return kept


def sha256_of(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()
