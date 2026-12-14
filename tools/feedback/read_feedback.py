"""Print the feedback that users asked Otto to send, from the backend's admin read route.

    python tools/feedback/read_feedback.py              # the last 30 days
    python tools/feedback/read_feedback.py --days 7
    python tools/feedback/read_feedback.py --since 2026-12-01T00:00:00Z

It reads OTTO_BACKEND_URL and FEEDBACK_READ_KEY from local.properties at the repository root,
and never prints the key. It talks only https, except to this machine, and follows no redirect.
"""

from __future__ import annotations

import argparse
import json
import sys
import urllib.error
import urllib.parse
import urllib.request
from datetime import datetime, timedelta, timezone
from pathlib import Path

PROPERTIES = Path(__file__).resolve().parents[2] / "local.properties"
HEADER = "X-Otto-Admin-Key"
TIMEOUT_S = 30
LOOPBACK = {"127.0.0.1", "localhost", "::1"}


class NoRedirects(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


OPENER = urllib.request.build_opener(NoRedirects)


def properties(path: Path) -> dict[str, str]:
    found = {}
    for line in path.read_text().splitlines() if path.exists() else []:
        name, sep, value = line.partition("=")
        if sep and not name.lstrip().startswith("#"):
            found[name.strip()] = value.strip()
    return found


def since_of(args) -> str:
    if args.since:
        return args.since
    start = datetime.now(timezone.utc) - timedelta(days=args.days)
    return start.strftime("%Y-%m-%dT%H:%M:%SZ")


def page(backend: str, key: str, query: dict) -> dict:
    url = f"{backend.rstrip('/')}/feedback?{urllib.parse.urlencode(query)}"
    request = urllib.request.Request(url, headers={HEADER: key, "Accept": "application/json"})
    with OPENER.open(request, timeout=TIMEOUT_S) as answer:
        return json.load(answer)


def safe(backend: str) -> bool:
    url = urllib.parse.urlparse(backend)
    return url.scheme == "https" or (url.scheme == "http" and url.hostname in LOOPBACK)


def refusal(status: int) -> str:
    if status == 404:
        return "the key is wrong, or FEEDBACK_READ_KEY is not set on the server"
    if 300 <= status < 400:
        return "it redirected, and this reader does not follow redirects"
    return "see the backend log"


def fetch(backend: str, key: str, since: str) -> list[dict]:
    rows, query = [], {"since": since}
    while query:
        answer = page(backend, key, query)
        rows.extend(answer["feedback"])
        query = answer.get("next")
    return rows


def show(row: dict) -> str:
    lines = [
        f"{row['created_at']}  {row['kind']}  {row['platform']} {row['app_version']}  install {row['install_id']}",
        f"  summary: {row['summary']}",
        f"  user said: {row['user_said']}",
    ]
    for number, turn in enumerate(row.get("turn_marks") or [], start=1):
        lines.append(f"  turn {number}:")
        lines.extend(f"    {mark}" for mark in turn)
    return "\n".join(lines)


def main(argv: list[str], path: Path = PROPERTIES) -> int:
    parser = argparse.ArgumentParser(description="Print the feedback users asked Otto to send.")
    parser.add_argument("--since", help="an ISO 8601 time, such as 2026-12-01T00:00:00Z")
    parser.add_argument("--days", type=int, default=30, help="how many days back to read, when --since is not given")
    args = parser.parse_args(argv)
    settings = properties(path)
    missing = [name for name in ("OTTO_BACKEND_URL", "FEEDBACK_READ_KEY") if not settings.get(name)]
    if missing:
        print(f"Set {' and '.join(missing)} in {path}.", file=sys.stderr)
        return 2
    if not safe(settings["OTTO_BACKEND_URL"]):
        print("OTTO_BACKEND_URL must start with https://, so the key never travels in the clear.", file=sys.stderr)
        return 2
    try:
        rows = fetch(settings["OTTO_BACKEND_URL"], settings["FEEDBACK_READ_KEY"], since_of(args))
    except urllib.error.HTTPError as refused:
        print(f"The backend answered {refused.code}: {refusal(refused.code)}.", file=sys.stderr)
        return 1
    except urllib.error.URLError as unreachable:
        print(f"Could not reach the backend: {unreachable.reason}.", file=sys.stderr)
        return 1
    except (OSError, ValueError, KeyError, TypeError) as unreadable:
        print(f"Could not read the backend's answer: {type(unreadable).__name__}.", file=sys.stderr)
        return 1
    print(f"{len(rows)} feedback since {since_of(args)}")
    for row in rows:
        print()
        print(show(row))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
