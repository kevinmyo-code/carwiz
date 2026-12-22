"""The unit of each engine reading, from the app's own table of readings.

A phone sends a reading under its LivePid name, in the unit of the car's standard, whatever units the owner picked.
"""

from __future__ import annotations

import re
from pathlib import Path

LIVE_PID = Path(__file__).resolve().parents[2] / "shared/obd/src/commonMain/kotlin/app/otto/obd/LivePid.kt"
ENTRY = re.compile(r"^    (\w+)\(0x[0-9A-F]{2}, .*\bLiveUnit\.(\w+), ", re.MULTILINE)
UNITS = {
    "Percent": "%",
    "FuelTrim": "%",
    "Temperature": "°C",
    "Rpm": "rpm",
    "Speed": "km/h",
    "Distance": "km",
    "DegreesBeforeTopDeadCenter": "° before top dead center",
    "GramsPerSecond": "g/s",
    "Volts": "V",
    "Lambda": "lambda",
}


def reading_units(table: Path = LIVE_PID) -> dict[str, str]:
    return {name: UNITS[unit] for name, unit in ENTRY.findall(table.read_text(encoding="utf-8"))}
