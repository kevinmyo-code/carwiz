"""Self-test for run.py: invented audio and turn ends, no network and no key.

    python tools/bench/turn_end/run_selftest.py
"""

from __future__ import annotations

import os
import struct
import subprocess
import sys
import tempfile
from pathlib import Path

import run

RUNNER = Path(__file__).with_name("run.py")
LOUD, QUIET = 5_000, 0


def started(*argv: str) -> subprocess.CompletedProcess:
    without_key = {name: value for name, value in os.environ.items() if name != "CARTESIA_API_KEY"}
    return subprocess.run([sys.executable, str(RUNNER), *argv], capture_output=True, text=True, env=without_key)


def pcm(*levels_ms: tuple[int, int]) -> bytes:
    return b"".join(struct.pack("<h", level) * (ms * run.SPEECH_RATE // 1_000) for level, ms in levels_ms)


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

    spoken = run.trimmed(pcm((QUIET, 300), (LOUD, 200), (QUIET, 400)))
    check("a spoken piece loses the silence around it", len(spoken) in range(run.ms_to_bytes(199 + 2 * run.EDGE_MS), run.ms_to_bytes(200 + 2 * run.EDGE_MS) + 1))

    clip = run.Clip("pause", b"", speech_end_ms=2_000, pauses=[(800, 1_500)])
    check("a turn that ends in a pause counts as cut", run.judged([1_100, 2_300], clip) == (True, 300))
    check("a turn that ends after the last word does not", run.judged([2_350], clip) == (False, 350))

    request = run.spoken_request("Yes.")
    check("Sonic is asked for the rate that Ink hears", request["output_format"]["sample_rate"] == run.SPEECH_RATE and request["transcript"] == "Yes.")
    check("the bench speaks at Sonic's own pace, not Otto's", "generation_config" not in request)

    for name in failures:
        print(f"FAIL: {name}")
    print(f"turn_end selftest: {f'{len(failures)} failed' if failures else 'ok'}")
    return 1 if failures else 0


if __name__ == "__main__":
    raise SystemExit(main())
