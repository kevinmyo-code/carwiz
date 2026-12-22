"""Open a GitHub issue when Otto's server is down, and close it when the server works again.

    python tools/uptime/watch_server.py          # one check, as the uptime workflow runs it
    python tools/uptime/watch_server.py --drill  # one check, then an issue that opens and closes, to test the alarm

It sends a made-up install token to GET /install. The server has to ask its database before it can refuse the token,
so a 401 shows that the server and its database both work. GET /up answers 200 even while the database is down.
"""

from __future__ import annotations

import argparse
import json
import os
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

REFUSED = 401
TRIES = 5
PAUSE_S = 60
TIMEOUT_S = 20
GITHUB_RETRY_PAUSES_S = (5, 30)
SETTINGS = ("OTTO_BACKEND_URL", "GITHUB_TOKEN")
LABEL = "outage"
AUTHOR = "github-actions[bot]"
TITLE = "Otto's server is down"
RUNBOOK = "docs/server-down.md"


def trouble(server: str) -> str | None:
    request = urllib.request.Request(f"{server.rstrip('/')}/install", headers={"Authorization": "Bearer made-up"})
    try:
        with urllib.request.urlopen(request, timeout=TIMEOUT_S) as answer:
            return f"answered {answer.status}"
    except urllib.error.HTTPError as answer:
        return None if answer.code == REFUSED else f"answered {answer.code}"
    except OSError as error:
        return f"gave no answer ({getattr(error, 'reason', error)})"


def lasting_trouble(server: str, pause) -> str | None:
    found = None
    for turn in range(TRIES):
        if turn:
            pause(PAUSE_S)
        found = trouble(server)
        print(f"Try {turn + 1}: the server {found or 'works'}.")
        if not found:
            break
    return found


class OutageIssues:
    def __init__(self, env, pause):
        repo = f"{env['GITHUB_SERVER_URL']}/{env['GITHUB_REPOSITORY']}"
        self.url = f"{env['GITHUB_API_URL']}/repos/{env['GITHUB_REPOSITORY']}/issues"
        self.headers = {"Authorization": f"Bearer {env['GITHUB_TOKEN']}", "Accept": "application/vnd.github+json"}
        self.owner = env["GITHUB_REPOSITORY_OWNER"]
        self.links = (
            f"- [What to do when the server is down]({repo}/blob/dev/{RUNBOOK})\n"
            f"- [The run that opened this issue]({repo}/actions/runs/{env['GITHUB_RUN_ID']})"
        )
        self.pause = pause

    def send(self, method: str, path: str, body: dict | None = None):
        data = json.dumps(body).encode() if body else None
        request = urllib.request.Request(self.url + path, method=method, headers=self.headers, data=data)
        for wait in (*GITHUB_RETRY_PAUSES_S, None):
            try:
                with urllib.request.urlopen(request, timeout=TIMEOUT_S) as answer:
                    return json.load(answer)
            except OSError:
                if wait is None:
                    raise
                self.pause(wait)

    def still_open(self) -> list[dict]:
        return self.send("GET", "?" + urllib.parse.urlencode({"state": "open", "labels": LABEL, "creator": AUTHOR}))

    def open(self, title: str, text: str) -> dict:
        body = f"{text}\n\n{self.links}"
        issue = self.send("POST", "", {"title": title, "body": body, "labels": [LABEL], "assignees": [self.owner]})
        print(f"Opened {issue['html_url']}")
        return issue

    def close(self, issue: dict, comment: str):
        self.send("POST", f"/{issue['number']}/comments", {"body": comment})
        self.send("PATCH", f"/{issue['number']}", {"state": "closed"})
        print(f"Closed {issue['html_url']}")


def watch(server: str, issues: OutageIssues, pause):
    found = lasting_trouble(server, pause)
    known = issues.still_open()
    if found and not known:
        issues.open(
            TITLE,
            f"The alarm asked the server {TRIES} times over {PAUSE_S * (TRIES - 1) // 60} minutes. "
            f"The last time, it {found}. The alarm closes this issue when the server works again.",
        )
    if not found:
        for issue in known:
            issues.close(issue, "The server works again.")


def drill(issues: OutageIssues):
    issue = issues.open(f"Drill: {TITLE}", "This is a drill. It does not mean that the server is down.")
    issues.close(issue, "The drill is over.")


def main(argv: list[str], env=os.environ, pause=time.sleep) -> int:
    parser = argparse.ArgumentParser(description="Open a GitHub issue when Otto's server is down.")
    parser.add_argument("--drill", action="store_true", help="also open and close an issue, to test the alarm")
    args = parser.parse_args(argv)
    missing = [name for name in SETTINGS if not env.get(name)]
    if missing:
        print(f"::error::Set {' and '.join(missing)} for the uptime workflow. See {RUNBOOK}.")
        return 1
    issues = OutageIssues(env, pause)
    watch(env["OTTO_BACKEND_URL"], issues, pause)
    if args.drill:
        drill(issues)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
