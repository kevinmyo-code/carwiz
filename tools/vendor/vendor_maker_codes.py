#!/usr/bin/env python3
"""Write shared/obd/dtc/maker-codes.csv from a dtc-database checkout.

	python -I tools/vendor/vendor_maker_codes.py <dtc-database-dir>

<dtc-database-dir> is a clone of https://github.com/Wal33D/dtc-database. Name its
commit in THIRD_PARTY_NOTICES.md. The script only reads the clone's text files.
Each family name must match an entry of MakerFamily in shared/obd. Safe to rerun.
"""

import csv
import io
import re
import shutil
import sys
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DTC = ROOT / "shared/obd/dtc"
ROW = re.compile(r"([PCBU][0-9A-F]{4}) - (.+)")
MAKER_RANGES = ("P1", "P30", "P31", "P32", "P33", "B1", "B2", "C1", "C2", "U1", "U2")
NOT_A_MAKE = {"other", "p", "b", "c", "u"}
FAMILIES = {
	"Ford": ["ford", "lincoln", "mercury"],
	"Chrysler": ["chrysler", "dodge", "jeep", "plymouth"],
	"Gm": ["gm", "chevy", "buick", "cadillac", "gmc", "oldsmobile", "pontiac", "saturn"],
	"Geo": ["geo"],
	"Honda": ["honda", "acura"],
	"Nissan": ["nissan", "infiniti"],
	"Toyota": ["toyota", "lexus"],
	"Volkswagen": ["volkswagen", "audi"],
	"Bmw": ["bmw"],
	"Jaguar": ["jaguar"],
	"Kia": ["kia"],
	"Mazda": ["mazda"],
	"Mercedes": ["mercedes"],
	"Mitsubishi": ["mitsubishi"],
	"Subaru": ["subaru"],
	"Suzuki": ["suzuki"],
}


def check_every_file_is_placed(source):
	stems = {path.name.removesuffix("_codes.txt") for path in source.glob("*_codes.txt")}
	placed = {stem for stems in FAMILIES.values() for stem in stems}
	if stems - placed - NOT_A_MAKE or placed - stems:
		sys.exit(f"files not in a family: {sorted(stems - placed - NOT_A_MAKE)}; families naming no file: {sorted(placed - stems)}")


def read_titles(path, skipped):
	for line in path.read_text(encoding="utf-8").splitlines():
		if not line.strip():
			continue
		row = ROW.fullmatch(line.strip())
		if not row:
			skipped.append(f"{path.name}: {line.strip()}")
			continue
		code, title = row.group(1), " ".join(row.group(2).split())
		if code.startswith(MAKER_RANGES):
			yield code, title


def family_titles(source, stems, skipped):
	titles = {}
	for stem in stems:
		for code, title in read_titles(source / f"{stem}_codes.txt", skipped):
			if title not in titles.setdefault(code, []):
				titles[code].append(title)
	return titles


def main():
	if len(sys.argv) != 2:
		sys.exit(__doc__)
	clone = Path(sys.argv[1])
	source = clone / "data/source-data"
	check_every_file_is_placed(source)
	skipped, rows, counts, joined = [], [], Counter(), 0
	for family, stems in FAMILIES.items():
		for code, titles in family_titles(source, stems, skipped).items():
			rows.append((family, code, " / ".join(titles)))
			counts[family] += 1
			joined += len(titles) > 1
	out = io.StringIO()
	csv.writer(out, lineterminator="\n").writerows(sorted(rows))
	(DTC / "maker-codes.csv").write_text(out.getvalue(), encoding="utf-8")
	shutil.copyfile(clone / "LICENSE", DTC / "LICENSE-dtc-database.txt")
	for family, count in sorted(counts.items()):
		print(f"{family}: {count}")
	print(f"{len(rows)} codes, {joined} with more than one title")
	for line in skipped:
		print(f"skipped, not a code row: {line}")


if __name__ == "__main__":
	main()
