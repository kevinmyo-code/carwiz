import argparse
import random
import sys
import traceback
from dataclasses import dataclass
from pathlib import Path

import numpy as np
import pycolmap
import torch
import torch.nn.functional as F
from gsplat import DefaultStrategy, export_splats, rasterization
from gsplat.strategy.ops import reset_opa
from PIL import Image

COLOUR_PER_FIRST_HARMONIC = 0.28209479177387814
MOST_HARMONICS = 3
STEPS_PER_HARMONIC = 1000
START_OPACITY = 0.1
RESET_OPACITY_EVERY = 3000
RESET_OPACITY_TO = 0.01
FINAL_SHARE_OF_PLACE_RATE = 0.01
SHARE_OF_SSIM = 0.2
SSIM_WINDOW = 11
SSIM_SIGMA = 1.5
NEIGHBOURS = 3
POINTS_AT_ONCE = 2048
REPORT_EVERY = 5000
MEASURE_EVERY_NTH_PHOTO = 8
SEED = 0


@dataclass(frozen=True)
class Photo:
    pixels: torch.Tensor
    world_to_camera: torch.Tensor
    lens: torch.Tensor

    def seen(self) -> torch.Tensor:
        return self.pixels[None].float() / 255


def read_photos(model: pycolmap.Reconstruction, images: Path, longest_side: int, device: str) -> list[Photo]:
    photos = []
    for image in sorted(model.images.values(), key=lambda image: image.name):
        with Image.open(images / image.name) as file:
            whole = file.convert("RGB")
        shrink = min(1.0, longest_side / max(whole.size))
        size = (round(whole.width * shrink), round(whole.height * shrink))
        lens = np.array(image.camera.calibration_matrix(), dtype=np.float32)
        lens[0] *= size[0] / image.camera.width
        lens[1] *= size[1] / image.camera.height
        pose = np.eye(4, dtype=np.float32)
        pose[:3] = image.cam_from_world().matrix()
        photos.append(
            Photo(
                torch.from_numpy(np.array(whole.resize(size, Image.Resampling.LANCZOS))).to(device),
                torch.from_numpy(pose)[None].to(device),
                torch.from_numpy(lens)[None].to(device),
            )
        )
    return photos


def reach_of(photos: list[Photo]) -> float:
    centres = torch.cat([torch.linalg.inv(photo.world_to_camera)[:, :3, 3] for photo in photos])
    return float((centres - centres.mean(dim=0)).norm(dim=1).max()) * 1.1


def distance_to_neighbours(points: torch.Tensor) -> torch.Tensor:
    nearest = [
        torch.cdist(some, points).topk(NEIGHBOURS + 1, largest=False).values[:, 1:].square().mean(dim=1).sqrt()
        for some in points.split(POINTS_AT_ONCE)
    ]
    return torch.cat(nearest).clamp_min(1e-7)


def first_splats(model: pycolmap.Reconstruction, device: str) -> torch.nn.ParameterDict:
    points = list(model.points3D.values())
    at = torch.tensor(np.array([point.xyz for point in points]), dtype=torch.float32, device=device)
    colour = torch.tensor(np.array([point.color for point in points]), dtype=torch.float32, device=device) / 255
    turns = torch.zeros(len(points), 4, device=device)
    turns[:, 0] = 1
    values = {
        "means": at,
        "scales": distance_to_neighbours(at).log()[:, None].repeat(1, 3),
        "quats": turns,
        "opacities": torch.full((len(points),), START_OPACITY, device=device).logit(),
        "sh0": ((colour - 0.5) / COLOUR_PER_FIRST_HARMONIC)[:, None],
        "shN": torch.zeros(len(points), (MOST_HARMONICS + 1) ** 2 - 1, 3, device=device),
    }
    return torch.nn.ParameterDict({name: torch.nn.Parameter(value) for name, value in values.items()})


def optimizers_of(splats: torch.nn.ParameterDict, reach: float) -> dict[str, torch.optim.Optimizer]:
    rates = {"means": 1.6e-4 * reach, "scales": 5e-3, "quats": 1e-3, "opacities": 5e-2, "sh0": 2.5e-3, "shN": 2.5e-3 / 20}
    return {name: torch.optim.Adam([{"params": splats[name], "lr": rate, "name": name}], eps=1e-15) for name, rate in rates.items()}


def drawn(splats: torch.nn.ParameterDict, photo: Photo, harmonics: int) -> tuple[torch.Tensor, dict]:
    height, width, _ = photo.pixels.shape
    picture, _, info = rasterization(
        means=splats["means"],
        quats=splats["quats"],
        scales=splats["scales"].exp(),
        opacities=splats["opacities"].sigmoid(),
        colors=torch.cat([splats["sh0"], splats["shN"]], dim=1),
        viewmats=photo.world_to_camera,
        Ks=photo.lens,
        width=width,
        height=height,
        sh_degree=harmonics,
        packed=False,
    )
    return picture, info


def ssim_window(device: str) -> torch.Tensor:
    along = torch.arange(SSIM_WINDOW, device=device) - SSIM_WINDOW // 2
    bell = (-along.square() / (2 * SSIM_SIGMA**2)).exp()
    bell = bell / bell.sum()
    return torch.outer(bell, bell).expand(3, 1, SSIM_WINDOW, SSIM_WINDOW)


def ssim(one: torch.Tensor, other: torch.Tensor, window: torch.Tensor) -> torch.Tensor:
    one, other = one.permute(0, 3, 1, 2), other.permute(0, 3, 1, 2)

    def blurred(picture: torch.Tensor) -> torch.Tensor:
        return F.conv2d(picture, window, padding=SSIM_WINDOW // 2, groups=3)

    mean_one, mean_other = blurred(one), blurred(other)
    spread_one = blurred(one * one) - mean_one.square()
    spread_other = blurred(other * other) - mean_other.square()
    together = blurred(one * other) - mean_one * mean_other
    alike = (2 * mean_one * mean_other + 0.01**2) * (2 * together + 0.03**2)
    return (alike / ((mean_one.square() + mean_other.square() + 0.01**2) * (spread_one + spread_other + 0.03**2))).mean()


def train(photos: list[Photo], splats: torch.nn.ParameterDict, steps: int, most_splats: int) -> None:
    reach = reach_of(photos)
    optimizers = optimizers_of(splats, reach)
    slowing = torch.optim.lr_scheduler.ExponentialLR(optimizers["means"], gamma=FINAL_SHARE_OF_PLACE_RATE ** (1 / steps))
    strategy = DefaultStrategy(refine_stop_iter=steps // 2, reset_every=RESET_OPACITY_EVERY, pause_refine_after_reset=len(photos))
    strategy.check_sanity(splats, optimizers)
    state = strategy.initialize_state(scene_scale=reach)
    window = ssim_window(splats["means"].device)
    waiting: list[Photo] = []
    for step in range(steps):
        waiting = waiting or random.sample(photos, len(photos))
        photo = waiting.pop()
        picture, info = drawn(splats, photo, min(step // STEPS_PER_HARMONIC, MOST_HARMONICS))
        strategy.step_pre_backward(splats, optimizers, state, step, info)
        seen = photo.seen()
        loss = (1 - SHARE_OF_SSIM) * F.l1_loss(picture, seen) + SHARE_OF_SSIM * (1 - ssim(picture, seen, window))
        loss.backward()
        for optimizer in optimizers.values():
            optimizer.step()
            optimizer.zero_grad(set_to_none=True)
        slowing.step()
        refining = step < strategy.refine_stop_iter
        strategy.step_post_backward(splats, optimizers, state, step, info)
        # CONSTRAINT: gsplat 1.5.3 never resets the opacity, because its own check reads `== 0 & step > 0`, which is always false.
        if refining and step and step % RESET_OPACITY_EVERY == 0:
            reset_opa(splats, optimizers, state, RESET_OPACITY_TO)
        if refining and len(splats["means"]) >= most_splats:
            strategy.refine_stop_iter = step
        if step % REPORT_EVERY == 0:
            print(f"step={step} splats={len(splats['means'])} loss={loss.item():.4f}", flush=True)


@torch.no_grad()
def likeness(splats: torch.nn.ParameterDict, photos: list[Photo], harmonics: int) -> float:
    misses = [F.mse_loss(drawn(splats, photo, harmonics)[0].clamp(0, 1), photo.seen()) for photo in photos]
    return float(torch.stack([-10 * miss.log10() for miss in misses]).mean())


def main() -> int:
    parser = argparse.ArgumentParser(description="Train splats on placed photos.")
    parser.add_argument("dataset", type=Path)
    parser.add_argument("splats", type=Path)
    parser.add_argument("--steps", type=int, required=True)
    parser.add_argument("--longest-side", type=int, required=True)
    parser.add_argument("--most-splats", type=int, required=True)
    parser.add_argument("--device", default="cuda")
    asked = parser.parse_args()
    random.seed(SEED)
    torch.manual_seed(SEED)
    try:
        model = pycolmap.Reconstruction(asked.dataset / "sparse")
        photos = read_photos(model, asked.dataset / "images", asked.longest_side, asked.device)
        splats = first_splats(model, asked.device)
        train(photos, splats, asked.steps, asked.most_splats)
        some = photos[::MEASURE_EVERY_NTH_PHOTO]
        print(f"splats={len(splats['means'])} psnr={likeness(splats, some, MOST_HARMONICS):.2f} plain_psnr={likeness(splats, some, 0):.2f}")
        with torch.no_grad():
            export_splats(**splats, save_to=str(asked.splats))
    except Exception as error:
        traceback.print_tb(error.__traceback__)
        print(type(error).__name__, "" if isinstance(error, OSError) else error, file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
