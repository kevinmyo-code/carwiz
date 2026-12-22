from __future__ import annotations

import contextlib
import io
import json
import os
import re
import sys
import textwrap
import threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from unittest import mock
from urllib.parse import parse_qsl

import watch_server

ROOT = Path(__file__).resolve().parents[2]
REPO = "someone/otto"
GITHUB_TOKEN = "github-token"
CODE_ON_AWS = re.compile(r"ZipFile: \|\n((?: {10}.*\n|\n)+)")


def opened(number, by="github-actions[bot]", **body):
    return {"number": number, "html_url": f"https://github.com/{REPO}/issues/{number}", "user": by, "state": "open", "comments": [], **body}


def matches(issue, question):
    return question == {"state": issue["state"], "labels": issue["labels"][0], "creator": issue["user"]}


class Handler(BaseHTTPRequestHandler):
    def answer(self, status: int, body=None):
        self.send_response(status)
        self.end_headers()
        self.wfile.write(json.dumps(body).encode())

    def body(self):
        return json.loads(self.rfile.read(int(self.headers["Content-Length"])))

    def log_message(self, *args):
        pass


class OttoHandler(Handler):
    def do_GET(self):
        if self.path != "/install":
            return self.answer(200)
        if not self.headers["Authorization"].startswith("Bearer "):
            return self.answer(401)
        self.server.tokens.append(self.headers["Authorization"])
        answers = self.server.answers
        return self.answer(answers.pop(0) if len(answers) > 1 else answers[0])


class GitHubHandler(Handler):
    def handle_call(self):
        if self.headers["Authorization"] != f"Bearer {GITHUB_TOKEN}":
            return self.answer(401)
        if self.server.outages:
            return self.answer(self.server.outages.pop())
        issues = self.server.issues
        path = self.path.removeprefix(f"/repos/{REPO}/issues")
        if self.command == "GET":
            question = dict(parse_qsl(path.removeprefix("?")))
            return self.answer(200, [issue for issue in issues[: self.server.listed] if matches(issue, question)])
        body = self.body()
        if path == "":
            issues.append(opened(len(issues) + 1, **body))
            return self.answer(201, issues[-1])
        issue = issues[int(path.split("/")[1]) - 1]
        if path.endswith("/comments"):
            issue["comments"].append(body["body"])
        else:
            issue.update(body)
        return self.answer(200, issue)

    do_GET = do_POST = do_PATCH = handle_call


@contextlib.contextmanager
def serving(handler, **state):
    server = ThreadingHTTPServer(("127.0.0.1", 0), handler)
    vars(server).update(state)
    threading.Thread(target=server.serve_forever, args=(0.01,), daemon=True).start()
    try:
        yield server, f"http://127.0.0.1:{server.server_port}"
    finally:
        server.shutdown()
        server.server_close()


def run(server_answers, issues, *argv, outages=(), otto=None, leave_out=()):
    waits, out = [], io.StringIO()
    with serving(OttoHandler, answers=list(server_answers), tokens=[]) as (server, server_url), serving(GitHubHandler, issues=issues, listed=len(issues), outages=list(outages)) as (_, github_url):
        env = {
            "OTTO_BACKEND_URL": otto or server_url,
            "GITHUB_TOKEN": GITHUB_TOKEN,
            "GITHUB_API_URL": github_url,
            "GITHUB_SERVER_URL": "https://github.com",
            "GITHUB_REPOSITORY": REPO,
            "GITHUB_REPOSITORY_OWNER": "someone",
            "GITHUB_RUN_ID": "7",
        }
        env = {name: value for name, value in env.items() if name not in leave_out}
        with contextlib.redirect_stdout(out):
            code = watch_server.main(list(argv), env, waits.append)
    return code, waits, server.tokens, out.getvalue()


def down_for_aws(server_url):
    code = {}
    exec(textwrap.dedent(CODE_ON_AWS.search((ROOT / "infra/server-alarm.yaml").read_text())[1]), code)
    with mock.patch.dict(os.environ, SERVER=server_url):
        try:
            code["ask"]({}, None)
        except (OSError, RuntimeError):
            return True
    return False


def main() -> int:
    failures = []

    def check(name, ok):
        if not ok:
            failures.append(name)

    issues = []
    code, waits, tokens, _ = run([401], issues)
    check("a server that refuses the made-up token is up", (code, waits, issues) == (0, [], []))
    check("the server never gets the GitHub token", tokens and all(GITHUB_TOKEN not in token for token in tokens))

    run([500, 503, 401], issues)
    check("a short interruption opens no issue", issues == [])

    code, waits, tokens, _ = run([500], issues)
    check("a server that cannot ask its database is down", code == 0 and [issue["title"] for issue in issues] == ["Otto's server is down"])
    check("it asks 5 times over 4 minutes first", (len(tokens), sum(waits)) == (5, 240))
    check("the issue goes to the owner with the outage label", (issues[0]["assignees"], issues[0]["labels"]) == (["someone"], ["outage"]))
    check("the issue says what the server did", "answered 500" in issues[0]["body"])
    check("the issue links to a runbook that exists", f"/blob/dev/{watch_server.RUNBOOK}" in issues[0]["body"] and (ROOT / watch_server.RUNBOOK).is_file())
    check("the issue leaves out the server's address", "127.0.0.1" not in issues[0]["body"])

    run([500], issues)
    check("one outage opens one issue", len(issues) == 1)

    run([401], issues)
    check("the issue closes when the server answers again", issues[0]["state"] == "closed" and len(issues[0]["comments"]) == 1)

    run([200], issues)
    check("an answer from something that is not Otto counts as down", [issue["state"] for issue in issues] == ["closed", "open"])

    issues = []
    run([401], issues, otto="http://127.0.0.1:9")
    check("a server that cannot be reached is down", len(issues) == 1 and "gave no answer" in issues[0]["body"])

    issues = [opened(1, labels=["outage"]), opened(2, labels=["outage"])]
    run([401], issues)
    check("every issue of the alarm closes", [issue["state"] for issue in issues] == ["closed", "closed"])

    issues = [opened(1, by="a person", labels=["outage"])]
    run([401], issues)
    check("the alarm leaves an issue that a person opened alone", issues[0]["state"] == "open")

    issues = []
    code, _, _, _ = run([401], issues, "--drill")
    check("a drill closes its issue before GitHub lists it", code == 0 and [(issue["title"], issue["state"]) for issue in issues] == [("Only a test of the server alarm", "closed")])
    check("nobody can mistake a drill for an outage", "down" not in issues[0]["title"] + issues[0]["body"].split("\n")[0])

    issues = []
    run([500], issues, "--drill")
    check("a drill does not hide a server that is down", [(issue["title"], issue["state"]) for issue in issues] == [("Otto's server is down", "open"), ("Only a test of the server alarm", "closed")])

    issues = []
    code, _, _, _ = run([500], issues, outages=[502, 502])
    check("a short GitHub interruption does not lose the report", (code, len(issues)) == (0, 1))

    code, _, _, out = run([401], [], leave_out=["OTTO_BACKEND_URL"])
    check("a missing setting fails the run and names the setting", code == 1 and "OTTO_BACKEND_URL" in out)

    for answer, down in ((401, False), (500, True), (200, True)):
        with serving(OttoHandler, answers=[answer], tokens=[]) as (_, server_url):
            check(f"the alarm on AWS counts {answer} as {'down' if down else 'up'}", down_for_aws(server_url) == down)
    check("the alarm on AWS counts no answer as down", down_for_aws("http://127.0.0.1:9"))

    for name in failures:
        print(f"FAIL: {name}")
    print("watch_server selftest: " + ("ok" if not failures else f"{len(failures)} failed"))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
