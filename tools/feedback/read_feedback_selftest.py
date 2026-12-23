"""Self-test for read_feedback.py: a fake backend on localhost, no network, a temporary local.properties.

    python tools/feedback/read_feedback_selftest.py
"""

from __future__ import annotations

import contextlib
import io
import json
import sys
import tempfile
import threading
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlparse

import read_feedback

KEY = "fake-admin-key-for-the-self-test"
ROWS = [
    {"id": 1, "created_at": "2026-12-01T09:00:00Z", "install_id": "a1", "kind": "suggestion", "summary": "Show fuel economy.",
     "user_said": "The app should show my fuel economy.", "turn_marks": None, "app_version": "0.4.1", "platform": "android"},
    {"id": 2, "created_at": "2026-12-13T09:00:00Z", "install_id": "b2", "kind": "problem", "summary": "It keeps disconnecting.",
     "user_said": "It keeps disconnecting from my adapter.", "turn_marks": [["turn_start state=listening via=vad", "typed_turn"]],
     "app_version": "0.4.1", "platform": "android"},
]


class Backend(BaseHTTPRequestHandler):
    seen: list = []

    def do_GET(self):
        url = urlparse(self.path)
        Backend.seen.append((url.path, parse_qs(url.query), self.headers.get("X-Otto-Admin-Key")))
        if url.path == "/away/feedback":
            self.send_response(302)
            self.send_header("Location", f"http://127.0.0.1:{self.server.server_port}/feedback?{url.query}")
            self.end_headers()
            return
        if url.path == "/garbled/feedback":
            self.send_response(200)
            self.end_headers()
            self.wfile.write(b"<html>not json</html>")
            return
        if self.headers.get("X-Otto-Admin-Key") != KEY:
            self.send_response(404)
            self.end_headers()
            return
        after = parse_qs(url.query).get("after_id")
        page = {"feedback": ROWS[:1], "next": {"since": ROWS[0]["created_at"], "after_id": 1}} if not after else {"feedback": ROWS[1:], "next": None}
        body = json.dumps(page).encode()
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, *args):
        pass


def run(argv, properties):
    out, err = io.StringIO(), io.StringIO()
    with contextlib.redirect_stdout(out), contextlib.redirect_stderr(err):
        code = read_feedback.main(argv, properties)
    return code, out.getvalue(), err.getvalue()


def main() -> int:
    server = HTTPServer(("127.0.0.1", 0), Backend)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    url = f"http://127.0.0.1:{server.server_port}"
    failures = []

    def check(name, ok):
        if not ok:
            failures.append(name)

    with tempfile.TemporaryDirectory() as folder:
        good = Path(folder, "good.properties")
        good.write_text(f"OTTO_BACKEND_URL={url}/\nFEEDBACK_READ_KEY={KEY}\n")
        code, out, err = run(["--since", "2026-11-01T00:00:00Z"], good)
        check("reads with the key", code == 0)
        check("sends the key in the admin header", Backend.seen[-1][2] == KEY)
        check("asks for /feedback with since", Backend.seen[-2][:2] == ("/feedback", {"since": ["2026-11-01T00:00:00Z"]}))
        check("asks for the next page from where the last ended", Backend.seen[-1][:2] == ("/feedback", {"since": [ROWS[0]["created_at"]], "after_id": ["1"]}))
        check("prints each row's summary and words", all(r["summary"] in out and r["user_said"] in out for r in ROWS))
        check("prints a problem's turn marks", "turn_start state=listening via=vad" in out)
        check("never prints the key", KEY not in out + err)

        code, out, err = run(["--days", "7"], good)
        since = Backend.seen[-2][1]["since"][0]
        check("--days sends an ISO since", code == 0 and since.endswith("Z") and "T" in since)

        wrong = Path(folder, "wrong.properties")
        wrong.write_text(f"OTTO_BACKEND_URL={url}\nFEEDBACK_READ_KEY=not-the-key\n")
        code, out, err = run([], wrong)
        check("a refused key fails and says why", code != 0 and "404" in err)
        check("a 404 also names a server that is older than the route", "older than this tool" in err)
        check("a refused key is not printed", "not-the-key" not in out + err)

        missing = Path(folder, "missing.properties")
        missing.write_text(f"OTTO_BACKEND_URL={url}\n")
        code, out, err = run([], missing)
        check("a missing key fails before any request", code != 0 and "FEEDBACK_READ_KEY" in err)

        def one_line_failure(name, backend):
            props = Path(folder, f"{name}.properties")
            props.write_text(f"OTTO_BACKEND_URL={backend}\nFEEDBACK_READ_KEY={KEY}\n")
            before = len(Backend.seen)
            code, out, err = run([], props)
            check(f"{name}: fails", code != 0)
            check(f"{name}: one line, no traceback", len(err.strip().splitlines()) == 1 and "Traceback" not in err)
            check(f"{name}: never prints the key", KEY not in out + err)
            return Backend.seen[before:]

        check("plain http to a remote host sends nothing", one_line_failure("plain-http", "http://feedback.example.com") == [])
        check("a redirect is not followed", [path for path, _, _ in one_line_failure("redirect", f"{url}/away")] == ["/away/feedback"])
        one_line_failure("garbled", f"{url}/garbled")
        one_line_failure("unreachable", "http://127.0.0.1:1")

    server.shutdown()
    for name in failures:
        print(f"FAIL: {name}")
    print("read_feedback selftest: " + ("ok" if not failures else f"{len(failures)} failed"))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
