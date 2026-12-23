# The 3D car builder

The app stopped using this builder on 2026-12-23, when Kevin [dropped the photo walk](../docs/architecture.md#what-the-photo-walk-left-on-a-phone). It stays online until no released app needs it.

`car_builder` turns the photos from a walk around a car into the 3D car that the app shows. A folder of photos goes in, and one zip comes out. `machine.py`, `on_modal.py`, and `service.py` are the only files that know the cloud provider.

It builds the practice truck on Modal in 6 minutes for $0.13. It has not seen a walk from the app yet. See [what is not proven](#what-is-not-proven).

## Run it

You need Python 3.12 or later, an NVIDIA card, and [uv](https://docs.astral.sh/uv/). The trainer lives in a Python of its own, because gsplat publishes ready-made files only for Python 3.10 and PyTorch 2.4.

```
python -m pip install -r car_builder/requirements.txt
uv venv --python 3.10 trainer
uv pip install --python trainer/bin/python -r car_builder/requirements-trainer.txt
python -m car_builder <photos> <car.zip> --trainer-python trainer/bin/python
```

- `<photos>` holds `walk.json` and its photos, as [the walk around the car](https://github.com/kevinmyo-code/carwiz/blob/ddfa6aaa17615b743f92de888e2646a4288ffbb0/docs/architecture.md#the-walk-around-the-car) describes.
- `<car.zip>` holds `car.json` and `car.bin`, as [the 3D car](https://github.com/kevinmyo-code/carwiz/blob/ddfa6aaa17615b743f92de888e2646a4288ffbb0/docs/architecture.md#the-3d-car) describes.

The first run downloads the model weights. `CAR_BUILDER_WEIGHTS` names the folder for the two ONNX files, and `HF_HOME` names the one for the Hugging Face models. Each file or model is pinned by its hash or its commit in `weights.py`.

## Run it on Modal

Kevin picked [Modal](https://modal.com) on 2026-12-23 to run the builder. Modal rents graphics cards by the second, and nothing runs between two cars. `machine.py` holds the machine image with the weights in it, the card, and the limits of one build.

The `car-builder-practice` workflow builds one car from public photos of a truck, so it needs no user's photos. It gives up when Modal has no graphics card free for 10 minutes. It checks that the trainer draws on the graphics card, builds the truck, prints the seconds of each stage and the estimated cost, and keeps the zip for 7 days. It costs up to $1.54 of Kevin's Modal credit, so it stops unless `confirm_spend` is on. See [ask before any paid run](../docs/cloud-agents.md#ask-before-any-paid-run).

```
gh api -X POST repos/kevinmyo-code/carwiz/actions/workflows/car-builder-practice.yml/dispatches -f ref=dev -f "inputs[confirm_spend]=true"
```

It reads the repository secrets `MODAL_TOKEN_ID` and `MODAL_TOKEN_SECRET`. The zip is public, because the repository is, so never run a user's car through this workflow. The photos are from [Tanks and Temples](https://www.tanksandtemples.org/), CC BY 4.0.

## How the app reaches it

`service.py` puts three functions on Modal: `desk`, the web address that the phone uploads to, `build_car`, which builds one car on a graphics card, and `sweep`, which runs every hour. Photos never pass through Otto's own backend. The backend says who may build a car, and it signs a pass that the desk checks.

1. The phone asks the backend with `POST /car_builds`, and gets the desk's address for this build and a pass. See [the backend's side](../backend/README.md#build-a-3d-car).
2. It sends each photo and `walk.json` to the desk, then `start`.
3. `workshop.py` builds the car, deletes the photos, and tells the backend `ready`, or `failed` with the reason.
4. The phone asks the backend how it went, gets a second pass, takes the car, and tells the desk to delete it.

| Request to the desk | Pass | What it does |
| --- | --- | --- |
| `PUT /builds/:id/photos/:file` | `photos` | Keeps one photo, or `walk.json`, of at most 6 MB. `409` once the build started. |
| `POST /builds/:id/start` | `photos` | Starts the build and answers `202`. `409` with `photos_missing` names the files to send again. `409` with `already_started` means that a build is running or done. When Modal takes no job, it answers `500`, and `start` works again. |
| `GET /builds/:id` | `car` | Answers the zip. |
| `DELETE /builds/:id` | `car` | Deletes the zip. |

- A pass is `<expiry>.<signature>`, sent as `Authorization: Bearer`. It opens one build for one purpose.
- The photos are deleted when the build ends, also when it fails. The sweep deletes photos of a build that never ended after 1 day, and a car that no phone took after 7 days. The mark that a build started stays for 1 day after its files are gone, so a pass starts one build.
- The log holds stages, reasons, and seconds. It holds no build id and no photo.

## Put it online

Do this once, in this order. Until step 3, the backend answers `503` to `POST /car_builds`.

1. Make the secret that the backend and the builder share. `openssl rand -hex 32 | gh secret set CAR_BUILDER_SECRET --repo kevinmyo-code/carwiz`
2. Run the `deploy-car-builder` workflow. It prints the address of `desk`.
3. Save that address, without a slash at the end, as the repository variable `CAR_BUILDER_URL`. Then deploy the backend.

After a change to this package, run `deploy-car-builder` again. Nothing deploys it by itself.

## Stages

| Stage | What it does | File |
| --- | --- | --- |
| `photos` | Reads `walk.json` and checks that each photo is there. | `walk.py` |
| `cameras` | Turns the photos upright, matches the ones of the same side, and works out where each was taken. | `cameras.py` |
| `masks` | Cuts out the car that the walk circles. | `masks.py` |
| `train` | Trains the splats on the placed photos, in the trainer's own Python. | `gsplat_trainer.py`, `gsplat_training.py` |
| `crop` | Keeps the splats inside the masks, above the ground, without loose specks and without splats that reach far into the ground. A piece that hangs loose stays when it holds 1% of the car, such as a wheel in a dark arch. | `crop.py` |
| `frame` | Finds up, the front, and the scale. | `frame.py` |
| `parts` | Finds the tires, lights, windshield, and hood. | `parts.py` |
| `pack` | Writes the zip. | `pack.py` |

`masks` runs before `train`, so a walk with no car in it costs no training.

- The front comes from the slots of the walk, then turns by up to 45 degrees to line up with the body. A walk that began at a side of the car stops with `front_not_known`.
- Photos hold no real size, so every car comes out 5.4 metres long, the length that the app's viewer frames. The constant is `DRAWN_CAR_LENGTH_METRES`.
- A part needs three photos that agree on its place. A part with fewer is left out of the zip.

## When a build fails

`Builder.build` raises `BuildFailed`, which holds a `stage` and a `reason`. The command prints both as JSON and exits with 1. No zip is written.

| Reason | What the user can do |
| --- | --- |
| `photos_unreadable` | Send the photos again. |
| `too_few_photos_placed` | Walk again, slower or in better light. |
| `no_car_found` | Walk again with the car in the middle of each photo. |
| `car_not_separated` | Walk again with more space around the car. |
| `front_not_known` | Walk again and start in front of the car. |
| `training_failed` | Nothing. Try the build again. |
| `builder_broke` | Nothing. Read `detail`, which names the error type. |

The builder deletes its working files when it ends, also after a failure or a `SIGTERM`. A `SIGKILL` leaves them in the temporary folder, so give each build a disk that goes away with it. The builder never deletes `<photos>`, which belongs to the caller. It logs no photo and no path.

## Tools and licences

Otto is a paid app, so every tool and every set of weights here must allow commercial use.

| Tool | Used for | Licence |
| --- | --- | --- |
| [pycolmap 4.2.1](https://github.com/colmap/colmap) | Camera positions | BSD 3-Clause |
| [ALIKED](https://github.com/Shiaoming/ALIKED), code and weights | Points to match in each photo | BSD 3-Clause |
| [LightGlue](https://github.com/cvg/LightGlue#license), code and ALIKED weights | Matches between photos | Apache 2.0 |
| [ONNX Runtime](https://github.com/microsoft/onnxruntime) | Runs ALIKED and LightGlue | MIT |
| [gsplat 1.5.3](https://github.com/nerfstudio-project/gsplat) | Training | Apache 2.0 |
| [OWLv2](https://huggingface.co/google/owlv2-base-patch16-ensemble), code and weights | Boxes around cars, people, and parts | Apache 2.0 |
| [SAM 2.1](https://github.com/facebookresearch/sam2#license), code and weights | The outline of the car | Apache 2.0 |

[Brush](https://github.com/ArthurBrussee/brush), the first trainer, draws through Vulkan. Modal's containers do not hand the card's Vulkan driver over, so Brush cannot run there.

Two common choices are not allowed:

- SIFT in COLMAP. Its graphics card version is SiftGPU, whose licence covers only educational, research, and non-profit use. The pycolmap packages on PyPI are built without ONNX, so they cannot run ALIKED. `features.py` runs COLMAP's own ALIKED and LightGlue files with ONNX Runtime, and pycolmap gets the matches.
- Mask2Former. Its code is MIT, but [its weights](https://github.com/facebookresearch/Mask2Former/blob/main/MODEL_ZOO.md) are CC BY-NC 4.0, which forbids commercial use.

`selftests/licence_selftest.py` fails when the package names either one.

## Test it

```
python -m pip install numpy==2.5.5
python -m unittest discover --start-directory car_builder --top-level-directory . --pattern "*_selftest.py"
```

The tests build a made-up car from made-up photos. They need only numpy, so they do not run COLMAP, the training, or the vision models.

## Practice runs

All ran on 2026-12-23 on an A10, with the same 84 photos of the truck. The score compares every eighth training photo with what the app draws, in decibels, and higher is better. The cost is an estimate from the seconds and Modal's prices.

| Steps | Colours | Seconds | Cost | Splats of the truck | Score |
| --- | --- | --- | --- | --- | --- |
| 7,000 | With shine | 227 | $0.08 | 68,601 | 23.45 |
| 30,000 | With shine | 1,484 | $0.54 | 267,497 | 24.18 |
| 7,000 | Plain | 181 | $0.07 | 68,239 | 24.41 |
| 15,000 | Plain | 362 | $0.13 | 151,988 | 26.67 |

Otto uses the last row. The app draws no shine, so colours that change with the angle are lost on it. Of the 362 seconds, the cameras took 64, the masks 13, and the training 276.

## What is not proven

- Nobody has compared photos larger than 1,024 pixels, the size that the training shrinks them to.
- No walk from the app has gone through. The practice photos came from another camera, at one height, of one truck.
- The limits in `crop.py` and `spots.py` were tried on that truck only.
