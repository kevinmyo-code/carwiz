import argparse
import json
import sys
from pathlib import Path

from extract import ROOT, build

HERE = Path(__file__).resolve().parent
TEMPLATE = HERE / "page.html"
NOTES = HERE / "notes.json"
DEFAULT_OUT = ROOT / "build" / "arch" / "index.html"
SLOTS = {"__ARCH_DATA__": "arch", "__NOTES_DATA__": "notes"}


def embedded(data):
	return json.dumps(data, sort_keys=True, ensure_ascii=False).replace("</", "<\\/")


def page(arch, notes, template):
	blobs = {"arch": arch, "notes": notes}
	for slot, name in SLOTS.items():
		if template.count(slot) != 1:
			raise SystemExit(f"build_page: {TEMPLATE.name} must hold {slot} exactly once")
		template = template.replace(slot, embedded(blobs[name]))
	return template


def main():
	parser = argparse.ArgumentParser(description="Build the architecture page from the code and the notes.")
	parser.add_argument("out", nargs="?", type=Path, default=DEFAULT_OUT)
	args = parser.parse_args()
	notes = json.loads(NOTES.read_text(encoding="utf-8"))
	html = page(build(), notes, TEMPLATE.read_text(encoding="utf-8"))
	args.out.parent.mkdir(parents=True, exist_ok=True)
	args.out.write_text(html, encoding="utf-8")
	print(f"build_page: wrote {args.out}")
	return 0


if __name__ == "__main__":
	sys.exit(main())
