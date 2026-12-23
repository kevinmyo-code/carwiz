"""The card of the exported repair cases: README.md, which says in plain words what the files hold and may be used for."""

from __future__ import annotations

from datetime import datetime, timedelta

from repair_cases import RepairCases
from score import waiting

GOOD_FOR = timedelta(days=7)
GRADES = {
    "gold": "A scan proves it. The code is gone and the car has finished all its own tests, or the code came back.",
    "silver": "The code is gone two weeks after the repair, but the car has not finished all its tests. Or the problem had no code, and the driver says that it is still fixed after two weeks.",
    "bronze": "Only the driver's word.",
    "set_aside": "Something else could explain the result. Another repair was logged within 7 days, or the driver says that it did not work while scans two weeks later stay clean.",
}


def delete_by(exported: datetime) -> str:
    return f"{exported + GOOD_FOR:%Y-%m-%d}"


def grade_rows(cases: list[dict]) -> str:
    judged = [case["grade"] for case in cases if not waiting(case)]
    return "\n".join(f"| `{grade}` | {judged.count(grade)} | {meaning} |" for grade, meaning in GRADES.items())


def wording_rows(wordings: list[dict]) -> str:
    return "\n".join(f"| {wording['number']} | {wording['from']} | {wording['text']} | {', '.join(f'`{use}`' for use in wording['uses'])} |" for wording in wordings)


def card(read: RepairCases, use: str, exported: datetime) -> str:
    return f"""# Otto's repair cases

Exported at {exported:%Y-%m-%d %H:%M} UTC, for the use `{use}`.

**Run the export again or delete this folder by {delete_by(exported)}.** People can delete their data at any time, and a case that somebody deleted leaves this folder only with the next export.

## What a row is

A row of `repairs.csv` is one case: a car's problem, the repairs that Otto guessed, the repair that was done, and whether it worked. A row of `readings.csv` is one engine reading of a case, from before or after the repair. `case_id` joins the two. `fields.csv` says what each column means.

- A blank cell means not known, not read, or never sent. `none` in a list means that the list was read and was empty.
- A text that starts with a sign that a spreadsheet takes for a formula has an apostrophe in front of it.

## How many cases it holds

- Cases that allow `{use}`, which are in these files: {len(read.cases)}
- Cases left out, because they do not allow it: {read.without_permission}

A case may be used only as the privacy policy said, both when the phone first sent it and when it last did. These are the policy's wordings:

| Number | From | What the policy says | Uses it allows |
| --- | --- | --- | --- |
{wording_rows(read.wordings)}

## How well each result is proven

Cases that still wait for a result: {sum(map(waiting, read.cases))}. The driver's word can already give such a case the grade `bronze`. The table counts only the other cases.

| Grade | Cases with a result | What proves it |
| --- | --- | --- |
{grade_rows(read.cases)}

The first versions of the app sent no grade. Such a case counts as `silver` when a scan showed the result, and as `bronze` when only the driver did.

## Limits

- Do not share these files. A rare car can point to one person.
- Do not use Otto's guesses as training targets. They come from Claude.
- Two cases can come from one car, and the files do not say so.
- `cost_cents` names no currency, so do not add costs up or compare them.
- `miles` are in steps of 5,000.
"""
