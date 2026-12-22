"""Run the distil cases: each written call's after-call distil request, several times, against Claude Haiku 4.5 on Bedrock.

    ./gradlew :androidApp:dumpDistils                       # writes build/distils/<case>.json from tools/gates/distil_cases
    python tools/gates/run_distils.py --confirm-spend       # every dumped case, 3 runs each
    python tools/gates/run_distils.py --confirm-spend --case CH1 --runs 5

The request bodies come from the dump, which builds them with the app's own DistilRequest, as the Converse body that
the app sends. The expectations come from tools/gates/distil_cases/<case>.json, so an edited expectation needs no new
dump. The key, the region, the endpoint and the spend cap work as in run_gates.py: AWS_BEARER_TOKEN_BEDROCK and
BEDROCK_REGION from local.properties or the environment, sent only to https (or to http on this machine) with no
redirect followed. Without --confirm-spend the runner stops before it reads the key.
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

BODIES = run_gates.REPO / "build" / "distils"
CASES = run_gates.REPO / "tools" / "gates" / "distil_cases"
DEFAULT_CAP_USD = 0.40
SPEND_BUCKET = "distils"
TOOL = "remember_call"
CODE = re.compile(r"[PCBU][0-3][0-9A-F]{3}")
EXPECTS = {"profile", "profile_absent", "changes_not_matching", "most_changes", "diagnosis_codes", "diagnosis_first_kinds", "diagnosis_symptom", "diagnosis_absent", "repairs"}
DIAGNOSIS_EXPECTS = ("diagnosis_codes", "diagnosis_first_kinds", "diagnosis_symptom")
REPAIR_FIELDS = ("number", "kind", "worked")
NO_NEWS = "no_news"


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
    for field in ("diagnosis_codes", "diagnosis_first_kinds"):
        listed = expect.get(field, [])
        if not isinstance(listed, list) or not all(isinstance(value, str) for value in listed):
            raise GateError(f"case {name}: {field} lists text")
    if expect.get("diagnosis_absent", True) is not True:
        raise GateError(f"case {name}: diagnosis_absent is true or left out")
    if "diagnosis_absent" in expect and any(field in expect for field in DIAGNOSIS_EXPECTS):
        raise GateError(f"case {name}: a case expects a diagnosis or its absence, not both")
    repairs = expect.get("repairs", [])
    if not isinstance(repairs, list) or not all(isinstance(repair, dict) and set(repair) == set(REPAIR_FIELDS) for repair in repairs):
        raise GateError(f"case {name}: repairs lists objects with {', '.join(REPAIR_FIELDS)}")
    min_passes = case.get("min_passes")
    if min_passes is not None and (not isinstance(min_passes, int) or min_passes < 1):
        raise GateError(f"case {name}: min_passes must be a whole number from 1")
    return expect


def repaired_in(spec: dict) -> dict[int, str]:
    """The repair already recorded for each listed diagnosis, by its number."""
    return {number: listed["repair"] for number, listed in enumerate(spec.get("diagnoses", []), 1) if listed.get("repair")}


def load(bodies: Path, cases: Path, wanted: list[str], endpoint_url: str) -> list[dict]:
    """Every dumped case, or the --case ones, each with its Converse URL, model, body and expectations."""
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
        model = run_gates.priced_model(name, dump["model"])
        loaded.append({"name": name, "url": run_gates.converse_url(endpoint_url, model), "model": model,
                       "body": dump["body"], "expect": checked_expect(name, spec), "repaired": repaired_in(spec), "min_passes": spec.get("min_passes")})
    return loaded


def ask(url: str, key: str, body: dict) -> tuple[dict, dict]:
    """One Converse request, as the app sends it: the remember_call tool's input and the reply's usage."""
    request = urllib.request.Request(url, data=json.dumps(body).encode("utf-8"), method="POST",
                                     headers={"Content-Type": "application/json", "Authorization": f"Bearer {key}"})
    with run_gates.OPENER.open(request, timeout=run_gates.TIMEOUT_S) as answer:
        reply = json.load(answer)
    if reply.get("stopReason") == "max_tokens":
        raise ValueError("the answer was cut off at max_tokens")
    used = [block["toolUse"] for block in reply["output"]["message"]["content"] if "toolUse" in block]
    inputs = [use["input"] for use in used if use.get("name") == TOOL]
    if not inputs:
        raise ValueError(f"the answer did not call {TOOL}")
    return inputs[0], reply["usage"]


def answer_of(answer: dict, repaired: dict[int, str]) -> dict:
    """The distil answer as the app reads it: a note, a list of change objects, and the profile slots set to a value."""
    if not isinstance(answer, dict) or not isinstance(answer.get("changes"), list):
        raise ValueError("the answer is not an object with a changes list")
    if not all(isinstance(change, dict) for change in answer["changes"]):
        raise ValueError("a change is not an object")
    profile = answer.get("profile") or {}
    if not isinstance(profile, dict):
        raise ValueError("the profile is not an object")
    return {"note": str(answer.get("note", "")), "changes": answer["changes"],
            "profile": {slot: value for slot, value in profile.items() if value is not None},
            "diagnosis": diagnosis_of(answer.get("diagnosis")), "repairs": repairs_of(answer.get("repairs"), repaired)}


def diagnosis_of(diagnosis) -> dict | None:
    """The diagnosis as the app reads it: the kinds in order, with the codes, upper case, or the symptom when there is no code."""
    if not isinstance(diagnosis, dict):
        return None
    codes = [code.strip().upper() for code in diagnosis.get("codes") or [] if isinstance(code, str) and CODE.fullmatch(code.strip().upper())]
    kinds = [kind for kind in diagnosis.get("kinds") or [] if isinstance(kind, str)]
    symptom = None if codes else diagnosis.get("symptom")
    return {"codes": codes, "symptom": symptom, "kinds": kinds} if kinds and (codes or symptom) else None


def repairs_of(repairs, repaired: dict[int, str]) -> list[dict]:
    """The repairs the answer says were done: no entry for a case with no news, and the case's own repair when the answer names none."""
    listed = [repair for repair in repairs if isinstance(repair, dict)] if isinstance(repairs, list) else []
    return [{"number": repair.get("number"), "kind": repair.get("kind") or repaired.get(repair.get("number")), "worked": repair.get("worked")}
            for repair in listed if repair.get("worked") != NO_NEWS]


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
    if "repairs" in expect and answer["repairs"] != expect["repairs"]:
        return f"repairs {repairs_text(answer['repairs'])}, wanted {repairs_text(expect['repairs'])}"
    return diagnosis_failed(expect, answer["diagnosis"])


def repairs_text(repairs: list[dict]) -> str:
    return ",".join(":".join(str(repair[field]) for field in REPAIR_FIELDS) for repair in repairs) or "none"


def diagnosis_failed(expect: dict, diagnosis: dict | None) -> str | None:
    if expect.get("diagnosis_absent") and diagnosis is not None:
        return f"kept a diagnosis {diagnosis_text(diagnosis)}"
    if not any(field in expect for field in DIAGNOSIS_EXPECTS):
        return None
    if diagnosis is None:
        return "no diagnosis"
    codes = expect.get("diagnosis_codes")
    if codes is not None and set(diagnosis["codes"]) != set(codes):
        return f"diagnosis codes {','.join(diagnosis['codes'])}, wanted {','.join(codes)}"
    symptom = expect.get("diagnosis_symptom")
    if symptom is not None and diagnosis["symptom"] != symptom:
        return f"diagnosis {diagnosis_text(diagnosis)}, wanted the symptom {symptom}"
    first = expect.get("diagnosis_first_kinds", [])
    if diagnosis["kinds"][:len(first)] != first:
        return f"diagnosis kinds {','.join(diagnosis['kinds'])}, wanted first {','.join(first)}"
    return None


def diagnosis_text(diagnosis: dict | None) -> str:
    return "none" if diagnosis is None else f"{','.join(diagnosis['codes']) or diagnosis['symptom']}:{','.join(diagnosis['kinds'])}"


def one_run(case: dict, key: str, send, ledger: prices.Ledger) -> tuple[str | None, dict]:
    """One request, refused once the ledger is at its cap: why it failed or None, and the answer it read."""
    ledger.check()
    empty = {"note": "", "changes": [], "profile": {}, "diagnosis": None, "repairs": []}
    try:
        reply, usage = send(case["url"], key, case["body"])
        ledger.charge(SPEND_BUCKET, case["model"], usage)
        answer = answer_of(reply, case["repaired"])
    except urllib.error.HTTPError as e:
        if e.code in run_gates.FATAL_STATUS:
            said = e.read().decode("utf-8", "replace")[:run_gates.SHOWN_CHARS]
            raise GateError(f"Bedrock refused {case['name']} with HTTP {e.code}: {said}") from None
        return f"HTTP {e.code}", empty
    except (urllib.error.URLError, OSError, ValueError, KeyError) as e:
        return f"{type(e).__name__}: {e}"[:run_gates.SHOWN_CHARS], empty
    return failed(case["expect"], answer), answer


def run_line(name: str, run: int, runs: int, why: str | None, answer: dict) -> str:
    profile = ",".join(f"{slot}={value}" for slot, value in sorted(answer["profile"].items())) or "none"
    return (f"{name} run {run}/{runs} {'PASS' if why is None else 'FAIL'} {why or 'ok'} | profile={profile} "
            f"changes={len(answer['changes'])} diagnosis={diagnosis_text(answer['diagnosis'])} | {answer['note'][:run_gates.SHOWN_CHARS]!r}")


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
                    help=f"the local.properties that holds {run_gates.KEY_NAME} and {run_gates.REGION_NAME} "
                         f"(default ${run_gates.PROPERTIES_ENV} or the repository's)")
    ap.add_argument("--endpoint-url", help="send to this endpoint instead of Bedrock's in BEDROCK_REGION; https, or http on this machine")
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
        loaded = load(bodies, cases, args.case, run_gates.endpoint(args.properties, args.endpoint_url))
        key = run_gates.read_key(args.properties)
        print(f"{len(loaded)} cases, {args.runs} runs each; key read from {args.properties}")
        below = [case["name"] for case in loaded if not run_case(case, args.runs, key, send, ledger)]
    except prices.OverBudget as e:
        print(f"stopped: {e}")
        return 2
    except GateError as e:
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
