"""Run the distil cases: each written call's after-call distil request, several times, against the app's text model.

    ./gradlew :androidApp:dumpDistils                       # writes build/distils/<case>.json from tools/gates/distil_cases
    python tools/gates/run_distils.py --confirm-spend       # every dumped case, 3 runs each
    python tools/gates/run_distils.py --confirm-spend --case CH1 --runs 5

The request bodies come from the dump, which builds them with the app's own GeminiDistilRequest, so the distil
still runs on Gemini. The expectations come from tools/gates/distil_cases/<case>.json, so an edited expectation needs
no new dump. The key is the GEMINI_API_KEY line of local.properties, and the runner sends it only to https (or to http
on this machine) with no redirect followed, as run_gates.py does for Bedrock. The spend cap is run_gates.py's. Without
--confirm-spend the runner stops before it reads the key.
"""

from __future__ import annotations

import argparse
import json
import os
import re
import sys
import urllib.error
import urllib.request
from pathlib import Path

import run_gates
from run_gates import GateError, prices, spend_approval

sys.path.insert(0, str(run_gates.REPO / "tools" / "fixed_clips"))
import gemini_speech

BODIES = run_gates.REPO / "build" / "distils"
CASES = run_gates.REPO / "tools" / "gates" / "distil_cases"
DEFAULT_CAP_USD = 0.10
SPEND_BUCKET = "distils"
KEY_HEADER = "x-goog-api-key"
MODEL_IN_URL = re.compile(r"/models/([^/:]+):")
EXPECTS = {"profile", "profile_absent", "changes_not_matching", "most_changes"}


def checked_expect(name: str, case: dict) -> dict:
    expect = case.get("expect")
    if not isinstance(expect, dict) or not expect:
        raise GateError(f"case {name} has no expect")
    unknown = set(expect) - EXPECTS
    if unknown:
        raise GateError(f"case {name} expects {', '.join(sorted(unknown))}; known: {', '.join(sorted(EXPECTS))}")
    if not isinstance(expect.get("profile", {}), dict) or not isinstance(expect.get("profile_absent", []), list):
        raise GateError(f"case {name}: profile maps a slot to its value, and profile_absent lists slots")
    for pattern in expect.get("changes_not_matching", []):
        try:
            re.compile(pattern)
        except re.error as e:
            raise GateError(f"case {name}: changes_not_matching {pattern!r} is not a regex ({e})") from None
    most = expect.get("most_changes")
    if most is not None and (type(most) is not int or most < 0):
        raise GateError(f"case {name}: most_changes must be a whole number from 0")
    min_passes = case.get("min_passes")
    if min_passes is not None and (not isinstance(min_passes, int) or min_passes < 1):
        raise GateError(f"case {name}: min_passes must be a whole number from 1")
    return expect


def load(bodies: Path, cases: Path, wanted: list[str]) -> list[dict]:
    """Every dumped case, or the --case ones, each with its URL, body and expectations."""
    names = wanted or sorted(p.stem for p in bodies.glob("*.json"))
    if not names:
        raise GateError(f"no dumped case in {bodies}; run ./gradlew :androidApp:dumpDistils")
    loaded = []
    for name in names:
        dumped, case = bodies / f"{name}.json", cases / f"{name}.json"
        if not dumped.is_file():
            raise GateError(f"{name} is not dumped in {bodies}; run ./gradlew :androidApp:dumpDistils")
        if not case.is_file():
            raise GateError(f"{name} is dumped but {case} is gone; dump again")
        dump, spec = json.loads(dumped.read_text(encoding="utf-8")), json.loads(case.read_text(encoding="utf-8"))
        if not run_gates.safe(dump["url"]):
            raise GateError(f"{name}: refusing {dump['url']}; the key goes only to https")
        loaded.append({"name": name, "url": dump["url"], "model": priced_model(name, dump["url"]),
                       "body": dump["body"], "expect": checked_expect(name, spec), "min_passes": spec.get("min_passes")})
    return loaded


def priced_model(name: str, url: str) -> str:
    found = MODEL_IN_URL.search(url)
    if not found:
        raise GateError(f"{name}: no model in {url}")
    return run_gates.priced_model(name, found.group(1))


def ask(url: str, key: str, body: dict) -> tuple[str, dict]:
    """One streamed Gemini request, as the app sends it: the reply's words and its usageMetadata."""
    request = urllib.request.Request(url, data=json.dumps(body).encode("utf-8"), method="POST",
                                     headers={"Content-Type": "application/json", KEY_HEADER: key})
    text, usage = [], {}
    with run_gates.OPENER.open(request, timeout=run_gates.TIMEOUT_S) as answer:
        for raw in answer:
            line = raw.decode("utf-8").strip()
            if not line.startswith("data:"):
                continue
            event = json.loads(line[5:].strip())
            if "error" in event:
                raise ValueError(f"model refused: {event['error'].get('status', 'error')}")
            usage = event.get("usageMetadata") or usage
            for part in ((event.get("candidates") or [{}])[0].get("content") or {}).get("parts", []):
                if "text" in part and not part.get("thought"):
                    text.append(part["text"])
    return "".join(text), usage


def answer_of(reply: str) -> dict:
    """The distil answer as the app reads it: a note, a list of change objects, and the profile slots set to a value."""
    answer = json.loads(reply)
    if not isinstance(answer, dict) or not isinstance(answer.get("changes"), list):
        raise ValueError("the answer is not an object with a changes list")
    if not all(isinstance(change, dict) for change in answer["changes"]):
        raise ValueError("a change is not an object")
    profile = answer.get("profile") or {}
    if not isinstance(profile, dict):
        raise ValueError("the profile is not an object")
    return {"note": str(answer.get("note", "")), "changes": answer["changes"],
            "profile": {slot: value for slot, value in profile.items() if value is not None}}


def failed(expect: dict, answer: dict) -> str | None:
    """Why a run failed its expectations, or None when it passed."""
    profile = answer["profile"]
    for slot, wanted in expect.get("profile", {}).items():
        if profile.get(slot) != wanted:
            return f"{slot} {profile.get(slot, 'unset')}, wanted {wanted}"
    for slot in expect.get("profile_absent", []):
        if slot in profile:
            return f"set {slot} {profile[slot]}"
    texts = [answer["note"]] + [str(change.get("text", "")) for change in answer["changes"]]
    for pattern in expect.get("changes_not_matching", []):
        for text in texts:
            hit = re.search(pattern, text)
            if hit:
                return f"kept {hit.group(0)!r}"
    most = expect.get("most_changes")
    if most is not None and len(answer["changes"]) > most:
        return f"{len(answer['changes'])} changes, wanted at most {most}"
    return None


def one_run(case: dict, key: str, send, ledger: prices.Ledger) -> tuple[str | None, dict]:
    """One request, refused once the ledger is at its cap: why it failed or None, and the answer it read."""
    ledger.check()
    empty = {"note": "", "changes": [], "profile": {}}
    try:
        reply, usage = send(case["url"], key, case["body"])
        ledger.charge(SPEND_BUCKET, case["model"], usage)
        answer = answer_of(reply)
    except urllib.error.HTTPError as e:
        if e.code in run_gates.FATAL_STATUS:
            raise GateError(f"Gemini refused {case['name']} with HTTP {e.code}") from None
        return f"HTTP {e.code}", empty
    except (urllib.error.URLError, OSError, ValueError, KeyError) as e:
        return f"{type(e).__name__}: {e}"[:run_gates.SHOWN_CHARS], empty
    return failed(case["expect"], answer), answer


def run_line(name: str, run: int, runs: int, why: str | None, answer: dict) -> str:
    profile = ",".join(f"{slot}={value}" for slot, value in sorted(answer["profile"].items())) or "none"
    return (f"{name} run {run}/{runs} {'PASS' if why is None else 'FAIL'} {why or 'ok'} | profile={profile} "
            f"changes={len(answer['changes'])} | {answer['note'][:run_gates.SHOWN_CHARS]!r}")


def run_case(case: dict, runs: int, key: str, send, ledger: prices.Ledger) -> bool:
    passes = 0
    for run in range(1, runs + 1):
        why, answer = one_run(case, key, send, ledger)
        passes += why is None
        print(run_line(case["name"], run, runs, why, answer))
    needed = run_gates.passes_needed(case["min_passes"], runs)
    print(f"{case['name']}: {passes}/{runs} passed (needs {needed})")
    return passes >= needed


def arguments(argv: list[str]) -> argparse.Namespace:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--case", action="append", default=[], help="run only this case; repeat for more")
    ap.add_argument("--runs", type=int, default=run_gates.DEFAULT_RUNS, help=f"runs per case (default {run_gates.DEFAULT_RUNS})")
    ap.add_argument("--cap", type=float, default=DEFAULT_CAP_USD,
                    help=f"stop once this many US dollars are spent (default {DEFAULT_CAP_USD:.2f})")
    ap.add_argument("--properties", type=Path,
                    default=Path(os.environ.get(run_gates.PROPERTIES_ENV, run_gates.REPO / "local.properties")),
                    help=f"the local.properties that holds GEMINI_API_KEY (default ${run_gates.PROPERTIES_ENV} or the repository's)")
    spend_approval.add_flag(ap)
    args = ap.parse_args(argv)
    spend_approval.require(ap, args)
    if args.runs < 1:
        ap.error("--runs must be at least 1")
    if args.cap <= 0:
        ap.error("--cap must be above 0")
    return args


def main(argv: list[str], bodies: Path = BODIES, cases: Path = CASES, send=ask) -> int:
    args = arguments(argv)
    ledger = prices.Ledger(cap_usd=args.cap)
    try:
        loaded = load(bodies, cases, args.case)
        key = gemini_speech.read_key(args.properties)
        print(f"{len(loaded)} cases, {args.runs} runs each; key read from {args.properties}")
        below = [case["name"] for case in loaded if not run_case(case, args.runs, key, send, ledger)]
    except prices.OverBudget as e:
        print(f"stopped: {e}")
        return 2
    except (GateError, gemini_speech.SpeechRefused) as e:
        print(f"stopped: {e}")
        return 2
    except (OSError, ValueError, KeyError, TypeError) as e:
        print(f"stopped: {type(e).__name__}: {e}")
        return 2
    print(f"distils: {len(loaded) - len(below)} of {len(loaded)} cases passed" + (f"; below threshold: {', '.join(below)}" if below else ""))
    print(run_gates.spent(ledger))
    return 1 if below else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
