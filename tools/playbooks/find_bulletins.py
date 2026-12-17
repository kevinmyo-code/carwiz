"""List NHTSA manufacturer communications that name trouble codes, for one make and model.

    python tools/playbooks/find_bulletins.py --make FORD --model F-150 --codes P0420,P0430
    python tools/playbooks/find_bulletins.py --make HONDA --model "CR-V|ACCORD" --codes P0171 --from-year 2002

It downloads the yearly MFR_COMMS_RECEIVED files from static.nhtsa.gov into a cache folder outside the
repository, then prints each matching communication once: its NHTSA id, models and years, codes, and summary.
Read the bulletin itself before writing a variant from it:
https://static.nhtsa.gov/odi/tsbs/<year>/MC-<NHTSA id>-0001.pdf, where the year is often the year NHTSA got it.
"""

from __future__ import annotations

import argparse
import csv
import io
import re
import sys
import urllib.request
import zipfile
from pathlib import Path

SOURCE = "https://static.nhtsa.gov/odi/ffdd/tsbs/MFR_COMMS_RECEIVED_{}.zip"
SPANS = ["1995-1999", "2000-2004", "2005-2009", "2010-2014", "2015-2019", "2020-2024", "2025-2026"]
CACHE = Path.home() / ".cache" / "otto-nhtsa"
CODE = re.compile(r"\b[PBCU][0-9A-F]{4}\b", re.IGNORECASE)
TIMEOUT_S = 120


def rows(span):
    CACHE.mkdir(parents=True, exist_ok=True)
    archive = CACHE / f"{span}.zip"
    if not archive.exists():
        with urllib.request.urlopen(SOURCE.format(span), timeout=TIMEOUT_S) as answer:
            archive.write_bytes(answer.read())
    with zipfile.ZipFile(archive) as files:
        for name in files.namelist():
            with files.open(name) as raw:
                reader = csv.reader(io.TextIOWrapper(raw, encoding="latin-1", newline=""))
                next(reader)
                yield from (row for row in reader if len(row) >= 5)


def matches(args):
    model = re.compile(args.model, re.IGNORECASE)
    wanted = {code.strip().upper() for code in args.codes.split(",")}
    found = {}
    for span in SPANS:
        for nhtsa_id, make, model_text, years, summary in (row[:5] for row in rows(span)):
            if make.strip().upper() != args.make.upper() or not model.search(model_text):
                continue
            named = {code.upper() for code in CODE.findall(summary)}
            if not named & wanted or not any(int(year) >= args.from_year for year in re.findall(r"\d{4}", years)):
                continue
            entry = found.setdefault(nhtsa_id, {"cars": set(), "codes": sorted(named), "summary": " ".join(summary.split())})
            entry["cars"].add(f"{model_text.strip()} {years}")
    return found


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--make", required=True)
    parser.add_argument("--model", required=True, help="a regular expression over the model text")
    parser.add_argument("--codes", required=True, help="comma separated, such as P0171,P0174")
    parser.add_argument("--from-year", type=int, default=1996)
    args = parser.parse_args()
    for nhtsa_id, entry in sorted(matches(args).items()):
        print(f"{nhtsa_id}  {'; '.join(sorted(entry['cars']))}  {', '.join(entry['codes'])}")
        print(f"    {entry['summary'][:600]}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
