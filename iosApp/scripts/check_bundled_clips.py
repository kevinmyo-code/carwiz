import hashlib
import json
import sys
from pathlib import Path


CLIP_SETS_NEED_CLIPS = {"fixed_clips": True, "fixed_clips_sonic": False}


def missing_set(folder: Path, needs_clips: bool) -> list[str]:
    manifest = folder / "manifest.json"
    if not manifest.is_file():
        return [f"{manifest} is not in the app bundle"]
    problems = []
    clips = json.loads(manifest.read_text())["clips"]
    if needs_clips and not clips:
        problems.append(f"{manifest} lists no clips")
    for clip in clips:
        wav = folder / clip["file"]
        if not wav.is_file():
            problems.append(f"{wav} is not in the app bundle")
        elif hashlib.sha256(wav.read_bytes()).hexdigest() != clip["sha256"]:
            problems.append(f"{wav} does not match its sha256 in the manifest")
    return problems


def missing_clips(app: Path) -> list[str]:
    lines = app / "fixed_clips" / "lines.json"
    problems = [] if lines.is_file() else [f"{lines} is not in the app bundle"]
    for name, needs_clips in CLIP_SETS_NEED_CLIPS.items():
        problems += missing_set(app / name, needs_clips)
    return problems


def main() -> int:
    if len(sys.argv) != 2:
        print("usage: check_bundled_clips.py <path to Otto.app>", file=sys.stderr)
        return 2
    app = Path(sys.argv[1])
    problems = missing_clips(app)
    for problem in problems:
        print(problem, file=sys.stderr)
    if problems:
        return 1
    print(f"{app}: every clip that a clip set's manifest lists is bundled")
    return 0


if __name__ == "__main__":
    sys.exit(main())
