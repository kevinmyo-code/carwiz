"""The columns of the exported repair cases: what each one holds, and how it is read from a clean case.

The same columns make the headers of repairs.csv and readings.csv and the rows of fields.csv, so the three agree.
"""

from __future__ import annotations

import csv
import io
from collections.abc import Callable, Iterator
from dataclasses import dataclass

MOST_GUESSES = 5
EMPTY_LIST = "none"
FORMULA_STARTS = ("=", "+", "-", "@", "\t", "\r", "\n")
NOT_KNOWN = "Not known."
NOT_SENT = "Not known, or the phone sent no evidence."
NO_REPAIR = "No repair is logged."
CODES = f"codes joined with a space, or {EMPTY_LIST}"
NO_RESULT = "The case waits for a result."


@dataclass(frozen=True)
class Column:
    name: str
    type: str
    meaning: str
    blank: str
    value: Callable[[dict], object]
    unit: str = ""


def listed(values: list[str] | None) -> str | None:
    if values is None:
        return None
    return " ".join(values) or EMPTY_LIST


def nth_guess(case: dict, number: int) -> str | None:
    guesses = case["guesses"]
    if len(guesses) > MOST_GUESSES:
        raise ValueError(f"a case has more than {MOST_GUESSES} guesses")
    return guesses[number - 1] if number <= len(guesses) else None


def guess(number: int) -> Column:
    return Column(f"guess_{number}", "text", f"Otto's guess number {number}, a kind of repair. Number 1 is the most likely.",
                  f"Otto named fewer than {number} kinds." if number > 1 else "Never blank.",
                  lambda case: nth_guess(case, number))


def of_moment(moment: str, when: str) -> list[Column]:
    def held(field: str) -> Callable[[dict], object]:
        return lambda case: case[moment] and case[moment][field]

    def codes(field: str, kind: str) -> Column:
        return Column(f"{moment}_{field}", CODES, f"The {kind} trouble codes {when}.", "The list was not read, or the phone sent none.",
                      lambda case: listed(held(field)(case)))

    return [
        codes("stored", "stored"),
        codes("pending", "pending"),
        codes("permanent", "permanent"),
        Column(f"{moment}_freeze_frame_code", "text", f"The trouble code of the freeze frame {when}. Its values are in readings.csv.", "No freeze frame was read, or its code was left out.",
               lambda case: (held("freeze_frame")(case) or {}).get("code")),
        Column(f"{moment}_outside_c", "number", f"The outside temperature {when}.", "The car did not report it.", held("outside_c"), "°C"),
        Column(f"{moment}_pressure_kpa", "number", f"The air pressure {when}.", "The car did not report it.", held("pressure_kpa"), "kPa"),
    ]


REPAIRS = [
    Column("case_id", "text", "The random id of the case. It joins the two files.", "Never blank.", lambda case: case["case_id"]),
    Column("first_sent_at", "time", "When the server first got the case, in UTC.", "Never blank.", lambda case: case["first_sent_at"]),
    Column("last_sent_at", "time", "When the server last got the case, in UTC.", "Never blank.", lambda case: case["last_sent_at"]),
    Column("platform", "text", "The kind of phone that the row comes from: android or ios.", "Never blank.", lambda case: case["platform"]),
    Column("app_version", "text", "The version of the app that the row comes from.", "Never blank.", lambda case: case["app_version"]),
    Column("guess_version", "text", "The version of Otto that made the guesses.", "The app that made the guesses was too old to say, or the case does not allow check_guesses.", lambda case: case["guess_version"]),
    Column("first_sent_under", "whole number", "The number of the privacy policy's wording when the case was first sent. README.md lists the wordings.", "Sent before the first wording.",
           lambda case: case["permission"]["first_sent_under"]),
    Column("last_sent_under", "whole number", "The number of the wording when the case was last sent.", "Sent before the first wording.", lambda case: case["permission"]["last_sent_under"]),
    Column("allowed_uses", "uses joined with a space", "What the case may be used for.", "Never blank.", lambda case: listed(case["permission"]["allows"])),
    Column("year", "whole number", "The car's model year.", NOT_KNOWN, lambda case: case["car"]["year"]),
    Column("make", "text", "The car's make, in capitals, with one spelling for each make.", NOT_KNOWN, lambda case: case["car"]["make"]),
    Column("model", "text", "The car's model, as its owner or the car named it.", NOT_KNOWN, lambda case: case["car"]["model"]),
    Column("model_key", "text", "The model with only its letters and digits, in capitals. Group by this one.", NOT_KNOWN, lambda case: case["car"]["model_key"]),
    Column("engine_liters", "number", "The size of the engine.", NOT_KNOWN, lambda case: case["car"]["engine_liters"], "L"),
    Column("fuel", "text", "The car's fuel, such as Gasoline.", NOT_KNOWN, lambda case: case["car"]["fuel"]),
    Column("gearbox", "text", "The kind of gearbox, such as Manual.", NOT_SENT, lambda case: case["car"]["gearbox"]),
    Column("speeds", "whole number", "How many gears the gearbox has.", NOT_SENT, lambda case: case["car"]["speeds"]),
    Column("miles", "whole number", "The miles on the car at the diagnosis, in steps of 5,000.", NOT_SENT, lambda case: case["car"]["miles"], "mi"),
    Column("codes", CODES, "The trouble codes of the diagnosis.", "Never blank.", lambda case: listed(case["codes"])),
    Column("symptom", "text", "The problem of a case with no code, such as leak.", "The case has a trouble code, or had one that was left out.", lambda case: case["symptom"]),
    *[guess(number) for number in range(1, MOST_GUESSES + 1)],
    Column("repair", "text", "The kind of repair that was done.", NO_REPAIR, lambda case: case["repair"]),
    Column("result", "text", "open: no repair yet. fixed: repaired, and not proven yet. confirmed: the repair worked. failed: the problem came back.", "Never blank.", lambda case: case["result"]),
    Column("proof", "text", "What showed the result: scan or driver.", "Nothing has shown it yet.", lambda case: case["proof"]),
    Column("grade", "text", "How well the result is proven: gold, silver, bronze, or set_aside. README.md says what each means.", "There is nothing to grade yet.", lambda case: case["grade"]),
    Column("days_to_result", "whole number", "The whole days from the repair to the result.", NO_RESULT, lambda case: case["days_to_result"], "days"),
    Column("cost_cents", "whole number", "What the repair cost, in hundredths of the owner's own currency. The case does not name the currency.", "The owner did not say, or the phone sent no evidence.",
           lambda case: case["cost_cents"]),
    Column("codes_back", CODES, "The trouble codes that came back after the repair.", "The phone sent no evidence.", lambda case: listed(case["codes_back"])),
    *of_moment("before", "around the diagnosis"),
    *of_moment("after", "after the repair"),
    Column("codes_dropped", "whole number", "How many codes were left out of the whole case, because they are not trouble codes.", "Never blank.", lambda case: case["codes_dropped"]),
]

READINGS = [
    Column("case_id", "text", "The case that the reading belongs to, as in repairs.csv.", "Never blank.", lambda row: row["case_id"]),
    Column("moment", "text", "before: around the diagnosis. after: after the repair.", "Never blank.", lambda row: row["moment"]),
    Column("source", "text", "freeze_frame: one value that the car saved when the code was set. drive: a summary of one drive.", "Never blank.", lambda row: row["source"]),
    Column("reading", "text", "The app's name for the reading, such as CoolantTemperature.", "Never blank.", lambda row: row["reading"]),
    Column("unit", "text", "The unit of value, low, middle, and high.", "This export does not know the reading.", lambda row: row["unit"]),
    Column("value", "number", "The value in the freeze frame.", "The row is a drive.", lambda row: row.get("value"), "as in unit"),
    Column("low", "number", "The lowest value of the drive.", "The row is a freeze frame.", lambda row: row.get("low"), "as in unit"),
    Column("middle", "number", "The median of the drive.", "The row is a freeze frame.", lambda row: row.get("middle"), "as in unit"),
    Column("high", "number", "The highest value of the drive.", "The row is a freeze frame.", lambda row: row.get("high"), "as in unit"),
    Column("samples", "whole number", "How many values the drive's summary comes from.", "The row is a freeze frame.", lambda row: row.get("samples")),
]

FILES = {"repairs.csv": REPAIRS, "readings.csv": READINGS}

FIELDS = [
    Column("file", "text", "The file that holds the column.", "Never blank.", lambda row: row[0]),
    Column("name", "text", "The column's name.", "Never blank.", lambda row: row[1].name),
    Column("type", "text", "What a cell holds.", "Never blank.", lambda row: row[1].type),
    Column("unit", "text", "The unit of the number.", "It has no unit.", lambda row: row[1].unit or None),
    Column("meaning", "text", "What the column means.", "Never blank.", lambda row: row[1].meaning),
    Column("blank", "text", "What a blank cell means.", "Never blank.", lambda row: row[1].blank),
]


def reading_rows(cases: list[dict], units: dict[str, str]) -> Iterator[dict]:
    for case in cases:
        for moment in ("before", "after"):
            held = case[moment]
            if held is None:
                continue
            frame = held["freeze_frame"]["values"] if held["freeze_frame"] else {}
            drive = held["readings"] or {}
            found = [("freeze_frame", name, {"value": frame[name]}) for name in sorted(frame)] + [("drive", name, drive[name]) for name in sorted(drive)]
            for source, name, numbers in found:
                yield {"case_id": case["case_id"], "moment": moment, "source": source, "reading": name, "unit": units.get(name), **numbers}


def field_rows() -> list[tuple[str, Column]]:
    return [(file, column) for file, columns in FILES.items() for column in columns]


def cell(value: object) -> object:
    if isinstance(value, str) and value.startswith(FORMULA_STARTS):
        return f"'{value}"
    return value


def csv_bytes(columns: list[Column], rows: list) -> bytes:
    text = io.StringIO()
    writer = csv.writer(text)
    writer.writerow([column.name for column in columns])
    writer.writerows([cell(column.value(row)) for column in columns] for row in rows)
    return text.getvalue().encode("utf-8-sig")
