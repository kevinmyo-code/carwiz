import hashlib
import json
import sys
from pathlib import Path


def missing_clips(app: Path) -> list[str]:
    folder = app / "fixed_clips"
    manifest = folder / "manifest.json"
    if not manifest.is_file():
        return [f"{manifest} is not in the app bundle"]
    problems = [] if (folder / "lines.json").is_file() else [f"{folder / 'lines.json'} is not in the app bundle"]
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
    print(f"{app}: every clip in fixed_clips/manifest.json is bundled")
    return 0


if __name__ == "__main__":
    sys.exit(main())
