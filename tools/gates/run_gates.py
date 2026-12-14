"""Run the model gates: each case's Gemini request, several times, against the text model the app uses.

    ./gradlew :androidApp:dumpGates                        # writes build/gates/<case>.json from tools/gates/cases
    python tools/gates/run_gates.py                        # every dumped case, 5 runs each
    python tools/gates/run_gates.py --case A9 --case T1 --runs 10

The request bodies come from the dump, which builds them with the app's own brief, car facts and tools. The
expectations come from tools/gates/cases/<case>.json, so an edited expectation needs no new dump. The key is the
GEMINI_API_KEY line of local.properties (OTTO_LOCAL_PROPERTIES or --properties). It is never printed, it goes
only to https (or to http on this machine), and no redirect is followed.
"""

from __future__ import annotations

import argparse
import copy
import json
import os
import re
import sys
import urllib.error
import urllib.parse
import urllib.request
from collections import Counter
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "fixed_clips"))
import gemini_speech

REPO = Path(__file__).resolve().parents[2]
BODIES = REPO / "build" / "gates"
CASES = REPO / "tools" / "gates" / "cases"
PROPERTIES_ENV = "OTTO_LOCAL_PROPERTIES"
KEY_HEADER = "x-goog-api-key"
TIMEOUT_S = 60
LOOPBACK = {"127.0.0.1", "localhost", "::1"}
FATAL_STATUS = {400, 401, 403, 404}
SHOWN_CHARS = 80

# Google's thought signature guide (ai.google.dev/gemini-api/docs/generate-content/thought-signatures) gives this
# value for function calls the model did not make in this request, such as replayed history: it skips validation.
SKIP_SIGNATURE = "skip_thought_signature_validator"

TONE = re.compile(r"^\s*\[tone:\s*([A-Za-z _-]+?)\s*\]\s*")
CLOSERS = re.compile(r"(?i)\banything else\b|\blet me know\b")
EXPECTS = {"reply_matches", "reply_not_matches", "tool_called", "no_tool_call", "tool_call_count", "tone"}


class GateError(Exception):
    """A problem that stops the whole run: no key, no dump, an unsafe URL or a refused request."""


class NoRedirects(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


OPENER = urllib.request.build_opener(NoRedirects)


def safe(url: str) -> bool:
    parts = urllib.parse.urlparse(url)
    return parts.scheme == "https" or (parts.scheme == "http" and parts.hostname in LOOPBACK)


def checked_expect(name: str, case: dict) -> dict:
    expect = case.get("expect")
    if not isinstance(expect, dict) or not expect:
        raise GateError(f"case {name} has no expect")
    unknown = set(expect) - EXPECTS
    if unknown:
        raise GateError(f"case {name} expects {', '.join(sorted(unknown))}; known: {', '.join(sorted(EXPECTS))}")
    for rule in ("reply_matches", "reply_not_matches"):
        for pattern in expect.get(rule, []):
            try:
                re.compile(pattern)
            except re.error as e:
                raise GateError(f"case {name}: {rule} {pattern!r} is not a regex ({e})") from None
    counts = expect.get("tool_call_count")
    if counts is not None and (not isinstance(counts, dict) or not counts
                               or not all(type(n) is int and n >= 0 for n in counts.values())):
        raise GateError(f"case {name}: tool_call_count maps each tool name to a whole number from 0")
    min_passes = case.get("min_passes")
    if min_passes is not None and (not isinstance(min_passes, int) or min_passes < 1):
        raise GateError(f"case {name}: min_passes must be a whole number from 1")
    return expect


def load(bodies: Path, cases: Path, wanted: list[str]) -> list[dict]:
    """Every dumped case, or the --case ones, each with its URL, body and expectations."""
    names = wanted or sorted(p.stem for p in bodies.glob("*.json"))
    if not names:
        raise GateError(f"no dumped case in {bodies}; run ./gradlew :androidApp:dumpGates")
    gates = []
    for name in names:
        dumped, case = bodies / f"{name}.json", cases / f"{name}.json"
        if not dumped.is_file():
            raise GateError(f"{name} is not dumped in {bodies}; run ./gradlew :androidApp:dumpGates")
        if not case.is_file():
            raise GateError(f"{name} is dumped but {case} is gone; dump again")
        dump, spec = json.loads(dumped.read_text(encoding="utf-8")), json.loads(case.read_text(encoding="utf-8"))
        if not safe(dump["url"]):
            raise GateError(f"{name}: refusing {dump['url']}; the key goes only to https")
        gates.append({"name": name, "url": dump["url"], "body": dump["body"], "expect": checked_expect(name, spec),
                      "min_passes": spec.get("min_passes")})
    return gates


def signed(body: dict) -> dict:
    """The body with the skip value on the first functionCall part of each model step that has no signature."""
    out = copy.deepcopy(body)
    for content in out.get("contents", []):
        if content.get("role") != "model":
            continue
        first = next((part for part in content.get("parts", []) if "functionCall" in part), None)
        if first is not None and "thoughtSignature" not in first:
            first["thoughtSignature"] = SKIP_SIGNATURE
    return out


def ask(url: str, key: str, body: dict) -> tuple[str, list[str]]:
    """One streamed request, as the app sends it: the reply's words and the names of the tools it called."""
    request = urllib.request.Request(url, data=json.dumps(signed(body)).encode("utf-8"), method="POST",
                                     headers={"Content-Type": "application/json", KEY_HEADER: key})
    text, calls = [], []
    with OPENER.open(request, timeout=TIMEOUT_S) as answer:
        for raw in answer:
            line = raw.decode("utf-8").strip()
            if not line.startswith("data:"):
                continue
            event = json.loads(line[5:].strip())
            if "error" in event:
                raise ValueError(f"model refused: {event['error'].get('status', 'error')}")
            for part in ((event.get("candidates") or [{}])[0].get("content") or {}).get("parts", []):
                if "functionCall" in part:
                    calls.append(part["functionCall"].get("name", "?"))
                elif "text" in part and not part.get("thought"):
                    text.append(part["text"])
    return "".join(text), calls


def tone_of(reply: str) -> tuple[str, str]:
    """The reply's tone tag, or "none", and the words after it."""
    found = TONE.match(reply)
    return (found.group(1).strip().lower(), reply[found.end():]) if found else ("none", reply.strip())


def failed(expect: dict, words: str, tone: str, calls: list[str]) -> str | None:
    """Why a run failed its expectations, or None when it passed."""
    for pattern in expect.get("reply_matches", []):
        if not re.search(pattern, words):
            return f"missed /{pattern}/"
    for pattern in expect.get("reply_not_matches", []):
        hit = re.search(pattern, words)
        if hit:
            return f"said {hit.group(0)!r}"
    if "tool_called" in expect and expect["tool_called"] not in calls:
        return f"did not call {expect['tool_called']}"
    if expect.get("no_tool_call") and calls:
        return f"called {', '.join(calls)}"
    for tool, wanted in expect.get("tool_call_count", {}).items():
        if calls.count(tool) != wanted:
            return f"called {tool} {calls.count(tool)} times, wanted {wanted}"
    if "tone" in expect and tone not in expect["tone"]:
        return f"tone {tone}, wanted {' or '.join(expect['tone'])}"
    return None


def passes_needed(min_passes: int | None, runs: int) -> int:
    """Every run without min_passes; with it, min_passes, or all but one run when there are fewer runs."""
    if min_passes is None:
        return runs
    return min_passes if runs > min_passes else max(1, runs - 1)


def run_case(gate: dict, runs: int, key: str, send) -> bool:
    passes, closers, lengths, tones = 0, 0, [], Counter()
    for run in range(1, runs + 1):
        try:
            reply, calls = send(gate["url"], key, gate["body"])
        except urllib.error.HTTPError as e:
            if e.code in FATAL_STATUS:
                raise GateError(f"Gemini refused {gate['name']} with HTTP {e.code}") from None
            reply, calls, why = "", [], f"HTTP {e.code}"
        except (urllib.error.URLError, OSError, ValueError, KeyError) as e:
            reply, calls, why = "", [], f"{type(e).__name__}: {e}"[:SHOWN_CHARS]
        else:
            why = None
        tone, words = tone_of(reply)
        why = why or failed(gate["expect"], words, tone, calls)
        passes += why is None
        count, stock = len(words.split()), len(CLOSERS.findall(words))
        closers += stock
        lengths.append(count)
        tones[tone] += 1
        called = f" calls={','.join(calls)}" if calls else ""
        print(f"{gate['name']} run {run}/{runs} {'PASS' if why is None else 'FAIL'} {why or 'ok'} | words={count} "
              f"closers={stock} tone={tone}{called} | {words[:SHOWN_CHARS]!r}")
    needed = passes_needed(gate["min_passes"], runs)
    shown_tones = ", ".join(f"{t} {n}" for t, n in sorted(tones.items()))
    print(f"{gate['name']}: {passes}/{runs} passed (needs {needed}); closers {closers}; "
          f"words mean {sum(lengths) / runs:.0f}, max {max(lengths)}; tones {shown_tones}")
    return passes >= needed


def arguments(argv: list[str]) -> argparse.Namespace:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--case", action="append", default=[], help="run only this case; repeat for more")
    ap.add_argument("--runs", type=int, default=5, help="runs per case (default 5)")
    ap.add_argument("--properties", type=Path, default=Path(os.environ.get(PROPERTIES_ENV, REPO / "local.properties")),
                    help=f"the local.properties that holds GEMINI_API_KEY (default ${PROPERTIES_ENV} or the repository's)")
    args = ap.parse_args(argv)
    if args.runs < 1:
        ap.error("--runs must be at least 1")
    return args


def main(argv: list[str], bodies: Path = BODIES, cases: Path = CASES, send=ask) -> int:
    args = arguments(argv)
    try:
        gates = load(bodies, cases, args.case)
        key = gemini_speech.read_key(args.properties)
        print(f"{len(gates)} cases, {args.runs} runs each; key read from {args.properties}")
        below = [gate["name"] for gate in gates if not run_case(gate, args.runs, key, send)]
    except (GateError, gemini_speech.SpeechRefused) as e:
        print(f"stopped: {e}")
        return 2
    except (OSError, ValueError, KeyError, TypeError) as e:
        print(f"stopped: {type(e).__name__}: {e}")
        return 2
    print(f"gates: {len(gates) - len(below)} of {len(gates)} cases passed" + (f"; below threshold: {', '.join(below)}" if below else ""))
    return 1 if below else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
