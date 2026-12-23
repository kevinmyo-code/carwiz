import hashlib
import json
import sys
from pathlib import Path


CLIPS = "fixed_clips"


def missing_set(folder: Path) -> list[str]:
    manifest = folder / "manifest.json"
    if not manifest.is_file():
        return [f"{manifest} is not in the app bundle"]
    problems = []
    clips = json.loads(manifest.read_text())["clips"]
    if not clips:
        problems.append(f"{manifest} lists no clips")
    for clip in clips:
        wav = folder / clip["file"]
        if not wav.is_file():
            problems.append(f"{wav} is not in the app bundle")
        elif hashlib.sha256(wav.read_bytes()).hexdigest() != clip["sha256"]:
            problems.append(f"{wav} does not match its sha256 in the manifest")
    return problems


def missing_clips(app: Path) -> list[str]:
    lines = app / CLIPS / "lines.json"
    problems = [] if lines.is_file() else [f"{lines} is not in the app bundle"]
    voices = sorted(folder for folder in (app / CLIPS).glob("*") if folder.is_dir())
    return problems + [problem for folder in [app / CLIPS, *voices] for problem in missing_set(folder)]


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
    print(f"{app}: every clip that each voice's manifest lists is bundled")
    return 0


if __name__ == "__main__":
    sys.exit(main())
