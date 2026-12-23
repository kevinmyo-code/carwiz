"""Self-test for pull.py: a fake backend on localhost, no network, a temporary local.properties and folder.

    python tools/evals/pull_selftest.py

Every upload below is invented. Never paste a real upload into this file, because the repository is public.
"""

from __future__ import annotations

import contextlib
import io
import json
import os
import sys
import tempfile
import threading
import time
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlparse

import pull

KEY = "fake-admin-key-for-the-pull-self-test"
TURN_TEXT = "invented user words that must never print"
ANSWER_TEXT = "invented tool answer that must never print"
LOG_LINE = "invented log line that must never print"
UPLOADS = {
    7: {"id": 7, "uploaded_at": "2026-12-02T09:00:00.000000Z", "turn_count": 2},
    9: {"id": 9, "uploaded_at": "2026-12-03T09:00:00.000000Z", "turn_count": 4},
}


def full(number: int) -> dict:
    listed = {key: value for key, value in UPLOADS[number].items() if key != "turn_count"}
    return listed | {"turns": [{"who": "user", "at_ms": 0, "text": TURN_TEXT, "photo": False}],
                     "tool_answers": [{"at_ms": 1, "tool": "read_codes", "answer": ANSWER_TEXT}],
                     "log": [{"at_ms": 2, "line": LOG_LINE}], "car": None}


class Backend(BaseHTTPRequestHandler):
    seen: list = []

    def do_GET(self):
        url = urlparse(self.path)
        Backend.seen.append((url.path, parse_qs(url.query)))
        if self.headers.get("X-Otto-Admin-Key") != KEY:
            self.send_response(404)
            self.end_headers()
            return
        if url.path == "/call_transcripts":
            after = parse_qs(url.query).get("after_id")
            body = ({"transcripts": [UPLOADS[7]], "next": {"since": UPLOADS[7]["uploaded_at"], "after_id": 7}} if not after
                    else {"transcripts": [UPLOADS[9]], "next": None})
        else:
            body = full(int(url.path.rsplit("/", 1)[1]))
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(json.dumps(body).encode())

    def log_message(self, *args):
        pass


def run(argv: list[str], properties: Path) -> tuple[int, str]:
    out, err = io.StringIO(), io.StringIO()
    with contextlib.redirect_stdout(out), contextlib.redirect_stderr(err):
        try:
            code = pull.main(argv, properties)
        except SystemExit as stopped:
            code = stopped.code
    return code, out.getvalue() + err.getvalue()


def main() -> int:
    server = HTTPServer(("127.0.0.1", 0), Backend)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    failures = []

    def check(name, ok):
        if not ok:
            failures.append(name)

    with tempfile.TemporaryDirectory() as temporary:
        folder = Path(temporary)
        good = folder / "good.properties"
        good.write_text(f"OTTO_BACKEND_URL=http://127.0.0.1:{server.server_port}\nFEEDBACK_READ_KEY={KEY}\n")
        uploads = folder / "uploads"

        code, printed = run(["--since", "2026-12-01T00:00:00Z", "--out", str(uploads)], good)
        check("pulls every page", code == 0 and sorted(p.name for p in uploads.glob("*.json")) == ["7.json", "9.json"])
        check("asks for the next page from where the last ended",
              ("/call_transcripts", {"since": [UPLOADS[7]["uploaded_at"]], "after_id": ["7"]}) in Backend.seen)
        check("saves the whole upload", json.loads((uploads / "9.json").read_text()) == full(9))
        check("prints each id, upload time, and turn count", "9  2026-12-03T09:00:00.000000Z  4 turns  pulled" in printed)
        check("never prints a turn, a tool answer, or a log line", not any(text in printed for text in (TURN_TEXT, ANSWER_TEXT, LOG_LINE)))
        check("never prints the key", KEY not in printed)
        check("leaves no partial file", not list(uploads.glob("*.part")))

        (uploads / "9.json").unlink()
        before = len(Backend.seen)
        code, printed = run(["--since", "2026-12-01T00:00:00Z", "--out", str(uploads)], good)
        fetched = [path for path, _ in Backend.seen[before:] if path.count("/") == 2]
        check("a second run fetches only the uploads it lacks", code == 0 and fetched == ["/call_transcripts/9"])
        check("a second run says which it already had", "7  2026-12-02T09:00:00.000000Z  2 turns  already pulled" in printed)

        eight_days_ago = time.time() - 8 * 24 * 3600
        for name in ("5.json", "6.json.part", "9.json", "notes.txt"):
            (uploads / name).write_text("{}")
            os.utime(uploads / name, (eight_days_ago, eight_days_ago))
        code, printed = run(["--since", "2026-12-01T00:00:00Z", "--out", str(uploads)], good)
        check("a run deletes what it saved more than 7 days ago, and nothing else", code == 0 and sorted(p.name for p in uploads.iterdir()) == ["7.json", "9.json", "notes.txt"])
        check("an old upload that the server still keeps is fetched again", json.loads((uploads / "9.json").read_text()) == full(9))

        before = len(Backend.seen)
        code, printed = run(["--call", "7", "--out", str(folder / "one")], good)
        check("one call is fetched by its number, and no list", code == 0 and [path for path, _ in Backend.seen[before:]] == ["/call_transcripts/7"])
        check("one call is saved and printed like the rest",
              json.loads((folder / "one" / "7.json").read_text()) == full(7) and printed == f"7  2026-12-02T09:00:00.000000Z  1 turns  pulled\n1 pulled to {folder / 'one'}\n")

        before = len(Backend.seen)
        code, printed = run(["--out", str(pull.REPO / "build" / "uploads")], good)
        check("refuses a folder inside the repository before any request",
              code == 2 and "inside the repository" in printed and len(Backend.seen) == before)

        wrong = folder / "wrong.properties"
        wrong.write_text(f"OTTO_BACKEND_URL=http://127.0.0.1:{server.server_port}\nFEEDBACK_READ_KEY=not-the-key\n")
        code, printed = run(["--out", str(folder / "other")], wrong)
        check("a refused key fails and says why, without the key", code == 1 and "404" in printed and "not-the-key" not in printed)

        remote = folder / "remote.properties"
        remote.write_text(f"OTTO_BACKEND_URL=http://uploads.example.com\nFEEDBACK_READ_KEY={KEY}\n")
        code, printed = run(["--out", str(folder / "other")], remote)
        check("plain http to a remote host is refused", code == 2 and KEY not in printed)

    server.shutdown()
    for name in failures:
        print(f"FAIL: {name}")
    print("pull selftest: " + ("ok" if not failures else f"{len(failures)} failed"))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
