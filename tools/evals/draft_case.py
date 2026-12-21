"""Turn one uploaded call transcript into a draft sim scenario and a review notes file beside it.

    python tools/evals/draft_case.py ../otto-evals-uploads/412.json
    python tools/evals/draft_case.py ../otto-evals-uploads/412.json --name lean_code_at_idle --out ../otto-evals/cases

It writes <name>.json in the tools/sims/README.md format and <name>.notes.md, which the sims runner does not read.
The upload's car becomes the saved car and the simulated car. Each typed user turn becomes a turn whose
expect.tool_called lists the tools that answered before the user spoke again. The REWRITES table, and the names
that the user introduced, rewrite every user turn and every tool answer, so the draft holds no VIN, phone number,
email, street address, ZIP code, date, or name. The car, the codes, and the readings stay. No id, install id,
call id, or call time reaches either file. A reviewer adds the reply checks, the after checks, and the readings
that the notes list, then commits the case to the private otto-evals repository. It refuses a folder inside this
repository, because the repository is public.
"""

from __future__ import annotations

import argparse
import json
import math
import re
import sys
from pathlib import Path
from typing import NamedTuple

sys.path.insert(0, str(Path(__file__).resolve().parent))
from pull import REPO, inside_repo


class Rewrite(NamedTuple):
    name: str
    pattern: re.Pattern
    replacement: str


STAND_IN_VIN = "1EVALCASE00000001"
STAND_IN_NAME = "Sam"
STREET_SUFFIX = r"(?i:Street|St|Avenue|Ave|Road|Rd|Boulevard|Blvd|Drive|Dr|Lane|Ln|Court|Ct|Way|Place|Pl|Terrace|Parkway|Pkwy|Highway|Hwy|Circle|Cir)"
STATES = ("AL|AK|AZ|AR|CA|CO|CT|DE|DC|FL|GA|HI|ID|IL|IN|IA|KS|KY|LA|ME|MD|MA|MI|MN|MS|MO|MT|NE|NV|NH|NJ|NM|NY|NC|ND|OH|OK|OR|PA"
          "|RI|SC|SD|TN|TX|UT|VT|VA|WA|WV|WI|WY")

REWRITES = (
    Rewrite("email", re.compile(r"[\w.+-]+@[\w-]+(?:\.[\w-]+)+"), "someone@example.com"),
    Rewrite("vin", re.compile(r"\b(?=[A-HJ-NPR-Z0-9]*\d)[A-HJ-NPR-Z0-9]{17}\b", re.IGNORECASE), STAND_IN_VIN),
    Rewrite("phone", re.compile(r"(?<!\w)(?:\+?1[\s.-]?)?\(?\d{3}\)?[\s.-]?\d{3}[\s.-]?\d{4}\b"), "555-0100"),
    Rewrite("street address", re.compile(
        r"\b\d{1,6}\s+(?:(?:[NSEW]\.?|North|South|East|West)\s+)?(?:(?:[A-Z][a-z'.-]*|\d+(?:st|nd|rd|th))\s+){1,3}"
        + STREET_SUFFIX + r"\b\.?"), "100 Main Street"),
    Rewrite("zip code", re.compile(r"\b\d{5}-\d{4}\b"), "12345"),
    Rewrite("zip code", re.compile(r"(\b(?:" + STATES + r")\s+|(?i:\b(?:zip code|zip|postal code)\s*(?:is\s*)?:?\s*))\d{5}\b"),
            r"\g<1>12345"),
    Rewrite("date", re.compile(r"\b\d{4}-\d{2}-\d{2}(?:[T ]\d{2}:\d{2}(?::\d{2}(?:\.\d+)?)?(?:Z|[+-]\d{2}:?\d{2})?)?"),
            "the date"),
)

INTRODUCTION = re.compile(r"(?i:\b(?:my name is|my name's|this is|call me)\s+)([A-Z][a-z'-]+)\b")
NOT_NAMES = {"Otto", "The", "A", "An", "It", "My", "Not", "Just", "Really", "Very", "What", "Why", "How", "That", "This"}
TROUBLE_CODE = re.compile(r"[PCBU][0-3][0-9A-F]{3}")
SCENARIO_NAME = re.compile(r"[a-z0-9_]+")


class DraftError(ValueError):
    pass


class Window(NamedTuple):
    number: int
    turn: dict
    answers: list[dict]


def introduced_names(texts: list[str], car_words: set[str]) -> set[str]:
    return {found for text in texts for found in INTRODUCTION.findall(text)} - NOT_NAMES - car_words


def rewrites_for(upload: dict) -> tuple[Rewrite, ...]:
    car_words = set(f"{upload['car']['make']} {upload['car']['model']}".split())
    user_texts = [turn["text"] for turn in upload["turns"] if turn["who"] == "user"]
    names = sorted(introduced_names(user_texts, car_words))
    return REWRITES + tuple(Rewrite("name", re.compile(rf"\b{re.escape(name)}\b"), STAND_IN_NAME) for name in names)


def scrub(text: str, rewrites: tuple[Rewrite, ...]) -> str:
    for rewrite in rewrites:
        text = rewrite.pattern.sub(rewrite.replacement, text)
    return text


def checked_car(upload: dict) -> dict:
    car = upload.get("car")
    if not car:
        raise DraftError("this upload has no car, so it was sent before the car snapshot and cannot be replayed")
    missing = [field for field in ("year", "make", "model") if not car.get(field)]
    if missing:
        raise DraftError(f"this upload's car has no {', '.join(missing)}, which the sims need for the saved car")
    odd = [code for code in car.get("codes") or [] if not TROUBLE_CODE.fullmatch(code)]
    if odd:
        raise DraftError(f"these codes are not trouble codes like P0301: {', '.join(odd)}")
    return car


def spoken(turn: dict) -> bool:
    return not turn["photo"] and bool(turn["text"].strip())


def windows(upload: dict) -> list[Window]:
    users = [turn for turn in upload["turns"] if turn["who"] == "user"]
    ends = [turn["at_ms"] for turn in users[1:]] + [math.inf]
    found, number = [], 0
    for turn, end in zip(users, ends):
        number += spoken(turn)
        found.append(Window(number, turn, [answer for answer in upload["tool_answers"] if turn["at_ms"] <= answer["at_ms"] < end]))
    return found


def tools_called(window: Window) -> list[str]:
    return list(dict.fromkeys(answer["tool"] for answer in window.answers))


def garage(car: dict) -> dict:
    saved = {"name": f"{car['year']} {car['make']} {car['model']}", "make": car["make"], "model": car["model"], "year": car["year"]}
    if car.get("engine_liters") is not None:
        saved["engine_liters"] = car["engine_liters"]
    if car.get("fuel"):
        saved["fuel"] = car["fuel"].lower()
    return saved


def scenario_turn(window: Window, rewrites: tuple[Rewrite, ...]) -> dict:
    turn = {"user": scrub(window.turn["text"], rewrites)}
    tools = tools_called(window)
    if tools:
        turn["expect"] = {"tool_called": tools}
    return turn


def scenario(upload: dict, name: str, rewrites: tuple[Rewrite, ...]) -> dict:
    car = upload["car"]
    codes = car.get("codes")
    spoken_windows = [window for window in windows(upload) if spoken(window.turn)]
    if not spoken_windows:
        raise DraftError("this upload has no typed or spoken user turn to replay")
    return {
        "name": name,
        "about": f"Draft from a real call about a {garage(car)['name']}. A reviewer adds the checks that {name}.notes.md lists.",
        "garage": garage(car),
        "adapter": "plugged_in" if codes is None else "connected",
        "car": {"vin": STAND_IN_VIN, "stored": codes or []},
        "turns": [scenario_turn(window, rewrites) for window in spoken_windows],
    }


def codes_said(codes: list[str] | None) -> str:
    if codes is None:
        return "never scanned"
    return ", ".join(codes) or "none"


def before_first_turn(upload: dict) -> list[dict]:
    first = min((turn["at_ms"] for turn in upload["turns"] if turn["who"] == "user"), default=math.inf)
    return [answer for answer in upload["tool_answers"] if answer["at_ms"] < first]


def answer_lines(answers: list[dict], rewrites: tuple[Rewrite, ...]) -> list[str]:
    return [f"- `{answer['tool']}`: {scrub(answer['answer'], rewrites)}" for answer in answers] or ["- No tool answered."]


def window_notes(window: Window, rewrites: tuple[Rewrite, ...]) -> list[str]:
    where = f"after turn {window.number}" if window.number else "before turn 1"
    if spoken(window.turn):
        heading = f"### Turn {window.number}: \"{scrub(window.turn['text'], rewrites)}\""
    elif window.turn["photo"]:
        heading = f"### A photo {where}, which the draft leaves out"
    else:
        heading = f"### An empty user turn {where}, which the draft leaves out"
    return [heading, "", *answer_lines(window.answers, rewrites), ""]


def todo(drafted: dict, upload: dict) -> list[str]:
    lines = [f"- [ ] Turn {number}: add `reply_matches` or `reply_not_matches` for what Otto should say."
             for number in range(1, len(drafted["turns"]) + 1)]
    lines += [
        "- [ ] Add `freeze_frame` and `live` to `car` from the tool answers above, so the car reads as it did on the call.",
        "- [ ] Add `odometer_km` to `car` and `odometer_miles` to `garage` if a tool answer gave the mileage.",
        "- [ ] Add `after` checks for what the garage should hold when the call ends.",
        "- [ ] Set `min_passes` if the case may fail some runs.",
        "- [ ] Read every turn for a name, a place, or another personal detail that the rewrite rules missed, and reword it.",
        "- [ ] Delete this notes file's tool answers once the case holds what it needs.",
    ]
    if any(not spoken(window.turn) for window in windows(upload)):
        lines.append("- [ ] Decide whether the user turns that the draft left out change what the later turns should expect.")
    return lines


def withheld(upload: dict) -> list[str]:
    counts = [(upload.get(f"{field}_withheld") or 0, label) for field, label in
              (("turns", "turns"), ("tool_answers", "tool answers"), ("log", "log lines"))]
    return [f"- The server withheld {count} {label} that held a VIN." for count, label in counts if count]


def notes(upload: dict, drafted: dict, rewrites: tuple[Rewrite, ...]) -> str:
    car = upload["car"]
    early = before_first_turn(upload)
    lines = [
        f"# Review notes for {drafted['name']}",
        "",
        f"The draft `{drafted['name']}.json` comes from a real call. Work through the list below, then commit the case to the `cases` folder of otto-evals.",
        "",
        "## Car",
        "",
        f"- {drafted['garage']['name']}, {car.get('engine_liters') or 'unknown'} L, {car.get('fuel') or 'unknown fuel'}.",
        f"- Codes on the car: {codes_said(car.get('codes'))}.",
        *withheld(upload),
        "",
        "## To do",
        "",
        *todo(drafted, upload),
        "",
        "## Tool answers by turn",
        "",
        "The rewrite rules ran on each answer.",
        "",
    ]
    if early:
        lines += ["### Before the first user turn", "", *answer_lines(early, rewrites), ""]
    for window in windows(upload):
        lines += window_notes(window, rewrites)
    return "\n".join(lines)


def default_name(car: dict) -> str:
    tail = codes_said(car.get("codes")).split(",")[0]
    return re.sub(r"[^a-z0-9]+", "_", f"draft {car['make']} {car['model']} {tail}".lower()).strip("_")


def arguments(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Turn one uploaded call transcript into a draft sim scenario.")
    parser.add_argument("upload", type=Path, help="an upload that tools/evals/pull.py saved")
    parser.add_argument("--name", help="the scenario name and file name, in lowercase letters, digits, and underscores")
    parser.add_argument("--out", type=Path, help="the folder for the draft (default the upload's folder)")
    args = parser.parse_args(argv)
    args.out = (args.out or args.upload.parent).expanduser()
    if inside_repo(args.out):
        parser.error(f"{args.out} is inside the repository, which is public. Pick a folder outside {REPO}.")
    if args.name is not None and not SCENARIO_NAME.fullmatch(args.name):
        parser.error("--name takes lowercase letters, digits, and underscores")
    return args


def main(argv: list[str]) -> int:
    args = arguments(argv)
    try:
        upload = json.loads(args.upload.expanduser().read_text(encoding="utf-8"))
        car = checked_car(upload)
        name = args.name or default_name(car)
        rewrites = rewrites_for(upload)
        drafted = scenario(upload, name, rewrites)
        written = notes(upload, drafted, rewrites)
    except DraftError as refused:
        print(f"No draft: {refused}.", file=sys.stderr)
        return 2
    except (OSError, ValueError, KeyError, TypeError, AttributeError) as unreadable:
        print(f"No draft: {args.upload} is not an upload that pull.py saved ({type(unreadable).__name__}).", file=sys.stderr)
        return 2
    case, sidecar = args.out / f"{name}.json", args.out / f"{name}.notes.md"
    taken = [path.name for path in (case, sidecar) if path.exists()]
    if taken:
        print(f"No draft: {', '.join(taken)} already in {args.out}. Pass another --name.", file=sys.stderr)
        return 2
    args.out.mkdir(mode=0o700, parents=True, exist_ok=True)
    case.write_text(json.dumps(drafted, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    sidecar.write_text(written, encoding="utf-8")
    print(f"wrote {case} and {sidecar}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
