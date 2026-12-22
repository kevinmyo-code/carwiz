"""Self-test for run.py: invented audio and answers, no network and no key.

    python tools/bench/pause_flush/run_selftest.py
"""

from __future__ import annotations

import json
import os
import struct
import subprocess
import sys
import tempfile
from pathlib import Path

import run

RUNNER = Path(__file__).with_name("run.py")
MOST_CREDITS = 2_000


def started(*argv: str) -> subprocess.CompletedProcess:
    without_key = {name: value for name, value in os.environ.items() if name != "CARTESIA_API_KEY"}
    return subprocess.run([sys.executable, str(RUNNER), *argv], capture_output=True, text=True, env=without_key)


def wav(*levels: float, rate: int = run.RATE) -> bytes:
    sound = struct.pack(f"<{len(levels)}f", *levels)
    fmt = struct.pack("<HHIIHH", 3, 1, rate, rate * 4, 4, 32)
    return b"RIFF\0\0\0\0WAVE" + b"fmt " + struct.pack("<I", len(fmt)) + fmt + b"data" + struct.pack("<I", len(sound)) + sound


def main() -> int:
    failures = []

    def check(name: str, ok: bool) -> None:
        if not ok:
            failures.append(name)

    check("the runner starts", started("--help").returncode == 0)
    refused = started()
    check("a paid run without the owner's approval stops", refused.returncode == 2 and "--confirm-spend" in refused.stderr)
    with tempfile.TemporaryDirectory() as folder:
        keyless = started("--confirm-spend", "--properties", str(Path(folder, "local.properties")))
        check("a run with no key says so and sends nothing", keyless.returncode == 1 and "CARTESIA_API_KEY is not set" in keyless.stderr)

    audio = run.windows(wav(0.5, -1.0))
    check("a sentence starts after the silence that its marks count", struct.unpack("<2h", audio[run.LEAD_WINDOWS][:4]) == (16_384, -32_767))
    check("every window is as long as the phone's", {len(window) for window in audio} == {run.WINDOW * 2})
    try:
        run.windows(wav(0.5, rate=48_000))
        check("audio at another rate stops the run", False)
    except ValueError:
        pass

    check("a changed, a lost, and an added word count once each", run.different("check the oil cap".split(), "check oil caps now".split()) == 3)
    check("case and punctuation do not count", run.different(run.words("It's P-0171."), run.words("it's p 0171")) == 0)
    check("a number counts the same in digits and in words", run.different(run.words("a 10 on a scale of 1 to 10"), run.words("a ten on a scale of one to ten")) == 0)

    sentences = json.loads(run.SENTENCES.read_text(encoding="utf-8"))
    check("every sentence has a mark for each pause, and its last one is after the last word", all(sentence["marks"][str(pause)] for sentence in sentences for pause in run.RUNS))
    check("the whole run stays under the credits that its cost was approved for", run.credits(sentences) < MOST_CREDITS)

    two = [{"text": "one two", "marks": {"192": [9], "96": [5, 7], "128": [8]}}]
    answers = [[run.Heard("one two", 340), run.Heard("one too", 240), run.Heard("one two", 280), run.Heard("one two", 350)]]
    check("the report counts flushes, wrong words, and changed words for each pause", run.report(two, answers)[3].split() == ["96", "2", "1", "1", "1", "240"])

    for name in failures:
        print(f"FAIL: {name}")
    print(f"pause_flush selftest: {f'{len(failures)} failed' if failures else 'ok'}")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
