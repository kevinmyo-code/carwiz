"""Self-test for replay_fixture.py: an invented upload in a temporary folder, no network.

    python tools/evals/replay_fixture_selftest.py

Every value in the upload below is invented. Never paste a real upload into this file, because the repository is public.
"""

from __future__ import annotations

import contextlib
import io
import json
import sys
import tempfile
from pathlib import Path

import replay_fixture

SECRETS = ("Dana", "1FAHP3F20CL123456", "carwiz-api.example.com", "inst-invented-77", "call-invented-99", "code_playbook", "P0171")
UPLOAD = {
    "id": 4242, "install_id": SECRETS[3], "call_id": SECRETS[4],
    "log": [
        {"at_ms": 5, "line": f"voice route=backend url=https://{SECRETS[2]}"},
        {"at_ms": 60, "line": "mic on rate=16000 window=512"},
        {"at_ms": 900, "line": "turn_start state=listening via=vad quiet_ms=840 onset_ms=607 peak=28613 floor=0"},
        {"at_ms": 1500, "line": "speculation start on_pause after_last_word_ms=206 chars=16"},
        {"at_ms": 2000, "line": "end_of_turn reason=early after_last_word_ms=416"},
        {"at_ms": 2290, "line": "stt_final ms=291 chars=48"},
        {"at_ms": 2300, "line": f"tool_args name={SECRETS[5]} args={{\"code\":\"{SECRETS[6]}\",\"vin\":\"{SECRETS[1]}\"}}"},
        {"at_ms": 2400, "line": f"user name not read: {SECRETS[0]}"},
        {"at_ms": 2500, "line": "bedrock_call model=us.anthropic.claude-haiku status=ok first_chunk_ms=860 total_ms=1142 output_tokens=101"},
        {"at_ms": 2550, "line": "anthropic_call model=claude-haiku-5-5 status=529 first_chunk_ms=none first_text_ms=none total_ms=40 output_tokens=none"},
        {"at_ms": 2600, "line": f"reply_cut reason={SECRETS[0]} shown_chars=644 spoken_chars=145"},
        {"at_ms": 2700, "line": "turn_let_go why=nod"},
        {"at_ms": 2800, "line": "nod_waited ms=1240"},
        {"at_ms": 3000, "line": "speaker on rate=24000 speed=1.05"},
        {"at_ms": 9000, "line": "mic off"},
    ],
}
EXPECTED = [
    "60 mic on",
    "900 turn_start state=listening via=vad quiet_ms=840",
    "1500 speculation start on_pause after_last_word_ms=206 chars=16",
    "2000 end_of_turn reason=early after_last_word_ms=416",
    "2290 stt_final ms=291 chars=48",
    "2500 bedrock_call status=ok first_chunk_ms=860 total_ms=1142 output_tokens=101",
    "2550 anthropic_call status=529 first_chunk_ms=none total_ms=40 output_tokens=none",
    "2600 reply_cut shown_chars=644 spoken_chars=145",
    "2700 turn_let_go why=nod",
    "2800 nod_waited ms=1240",
    "3000 speaker on",
    "9000 mic off",
]

failures = []


def check(what: str, passed: bool) -> None:
    if not passed:
        failures.append(what)


def write(folder: Path, name: str, upload: dict) -> tuple[int, str]:
    source = folder / "upload.json"
    source.write_text(json.dumps(upload), encoding="utf-8")
    err = io.StringIO()
    with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(err):
        code = replay_fixture.main([str(source), "--name", name, "--out", str(folder)])
    return code, err.getvalue()


with tempfile.TemporaryDirectory() as temporary:
    folder = Path(temporary)
    check("keeps only timing lines and keys", replay_fixture.timing(UPLOAD) == EXPECTED)
    code, _ = write(folder, "barge_in_early", UPLOAD)
    fixture = folder / "BargeInEarlyCall.kt"
    check("writes the fixture", code == 0 and fixture.exists())
    written = fixture.read_text(encoding="utf-8") if fixture.exists() else ""
    check("names the value after the call", "internal val bargeInEarlyCall = RecordedCall(" in written)
    for secret in SECRETS:
        check(f"leaves out {secret}", secret not in written)
    check("leaves out the upload id", "4242" not in written)
    code, err = write(folder, "Call 4242", UPLOAD)
    check("refuses a name that is not snake case", code == 2 and "snake case" in err)
    try:
        replay_fixture.timing({"log": [{"at_ms": 1, "line": "mic on"}]})
        check("refuses a log with no turn", False)
    except ValueError:
        pass

if failures:
    print("replay_fixture self-test FAILED:\n- " + "\n- ".join(failures))
    sys.exit(1)
print("replay_fixture self-test passed")
