"""Self-test for code_spellings.py: the mention finder, the shapes, a tally over a fake model, and a whole run against
run_gates_selftest.py's fake Bedrock on localhost, with no network.

    python tools/gates/code_spellings_selftest.py
"""

from __future__ import annotations

import contextlib
import io
import os
import sys
import threading
from http.server import HTTPServer

import code_spellings
import run_gates
from run_gates_selftest import Bedrock, workspace

FOUND = {
    "You have P0420 stored.": ["P9999"],
    "The P0420s are common.": ["P9999s"],
    "That is P zero four twenty.": ["P <zero> <one> <ten>"],
    "P-O-4-2-0, then P oh four two oh.": ["P-O-9-9-9", "P <oh> <one> <one> <oh>"],
    "Your P0300, P0301 and U0100.": ["P9999", "P9999", "U9999"],
    "Bone two three. Up to you. Cone. P0 is odd.": [],
}


def check(failures: list[str]) -> None:
    for reply, shapes in FOUND.items():
        got = [code_spellings.shape(span) for span in code_spellings.mentions(reply)]
        if got != shapes:
            failures.append(f"{reply!r}: {got} != {shapes}")
    gate = {"name": "C3", "url": "https://example.test", "body": {}}
    replies = iter(["It is P0420.", "P zero four two zero means the catalyst.", "No code."])
    shapes, examples, count = code_spellings.tally([gate], 3, "key", lambda url, key, body: (next(replies), []))
    if count != 3 or shapes != {"P9999": 1, "P <zero> <one> <one> <zero>": 1} or examples["P9999"] != ["P0420"]:
        failures.append(f"tally: {count} {dict(shapes)} {dict(examples)}")


def check_a_run_against_bedrock(failures: list[str]) -> None:
    for name in (run_gates.KEY_NAME, run_gates.REGION_NAME):
        os.environ.pop(name, None)
    server = HTTPServer(("127.0.0.1", 0), Bedrock)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    Bedrock.seen.clear()
    bodies, cases, props = workspace({"C3": ("What does P0420 mean?", {"reply_matches": ["P0420"]}, None),
                                      "G3": ("My light is on.", {"tone": ["concerned"]}, None)})
    argv = ["--runs", "2", "--properties", str(props), "--endpoint-url", f"http://127.0.0.1:{server.server_port}", "--confirm-spend"]
    out = io.StringIO()
    with contextlib.redirect_stdout(out):
        code = code_spellings.main(argv, bodies=bodies, cases=cases)
    server.shutdown()
    if code != 0 or "1 cases (C3), 2 runs each" not in out.getvalue() or "2 replies, 2 code mentions" not in out.getvalue() or len(Bedrock.seen) != 2:
        failures.append(f"run against the fake Bedrock gave exit {code}: {out.getvalue()}")


def main() -> int:
    failures: list[str] = []
    check(failures)
    check_a_run_against_bedrock(failures)
    for failure in failures:
        print(f"FAIL {failure}")
    print("code_spellings self-test: " + ("ok" if not failures else f"{len(failures)} failed"))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
