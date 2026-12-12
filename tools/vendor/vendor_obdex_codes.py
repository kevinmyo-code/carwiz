#!/usr/bin/env python3
"""Write shared/obd/dtc/sae-generic-codes.csv from an obdex checkout.

	python tools/vendor/vendor_obdex_codes.py <obdex-dir>

<obdex-dir> is a clone of https://github.com/foerbsnavi/OBDex. Name its commit in
THIRD_PARTY_NOTICES.md. Needs PyYAML. Safe to rerun.
"""

import csv
import io
import re
import shutil
import sys
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parents[2]
DTC = ROOT / "shared/obd/dtc"
CODE = re.compile(r"[PCBU][0-3][0-9A-F]{3}")


def load_titles(obdex):
	titles = {}
	for path in sorted((obdex / "data/generic").glob("*.yaml")):
		for entry in yaml.load(path.read_text(encoding="utf-8"), Loader=getattr(yaml, "CSafeLoader", yaml.SafeLoader)):
			code, title = entry["code"], " ".join(entry["title"]["en"].split())
			if not CODE.fullmatch(code) or not title or code in titles:
				sys.exit(f"{path.name}: bad or repeated row {code!r}: {title!r}")
			titles[code] = title
	return titles


def main():
	if len(sys.argv) != 2:
		sys.exit(__doc__)
	obdex = Path(sys.argv[1])
	titles = load_titles(obdex)
	out = io.StringIO()
	csv.writer(out, lineterminator="\n").writerows(sorted(titles.items()))
	(DTC / "sae-generic-codes.csv").write_text(out.getvalue(), encoding="utf-8")
	shutil.copyfile(obdex / "LICENSE-DATA", DTC / "LICENSE-obdex-data.txt")
	print(f"{len(titles)} codes")


if __name__ == "__main__":
	main()
