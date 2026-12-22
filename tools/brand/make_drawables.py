#!/usr/bin/env python3
"""Write the Android vector drawables for Otto's Operator brand from the SVGs in docs/design/brand.

	python tools/brand/make_drawables.py

Each SVG holds paths filled even-odd, a plain rect, or a group with a translate and a scale.
That is all the brand art uses, so anything else stops the script. Safe to rerun.
"""

import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
BRAND = ROOT / "docs/design/brand"
DRAWABLE = ROOT / "androidApp/src/main/res/drawable"
SVG = "{http://www.w3.org/2000/svg}"
TRANSFORM = re.compile(r"translate\(([-\d.]+) ([-\d.]+)\) scale\(([-\d.]+)\)")

ART = {
	"mark/adaptive-foreground.svg": "ic_launcher_foreground",
	"mark/adaptive-background.svg": "ic_launcher_background",
	"mark/adaptive-monochrome.svg": "ic_launcher_monochrome",
	"mark/notification-24.svg": "ic_otto_dial",
	"wordmark.svg": "otto_wordmark",
}
ICONS = [
	"app", "back", "car", "chat", "check", "close", "delete", "down", "engine", "gauge", "hang-up", "history", "link", "mute", "next", "photo",
	"garage", "plus", "scan", "send", "settings", "speaker", "thumbs-down", "thumbs-up",
]


def colour(value):
	if not re.fullmatch(r"#[0-9A-Fa-f]{6}", value or ""):
		sys.exit(f"unsupported fill {value!r}")
	return "#FF" + value[1:].upper()


def path_xml(element, indent):
	if element.tag == SVG + "rect":
		w, h = element.get("width"), element.get("height")
		data, fill_type = f"M0 0H{w}V{h}H0Z", "nonZero"
	elif element.tag == SVG + "path":
		if element.get("fill-rule") != "evenodd":
			sys.exit("every brand path is filled even-odd")
		data, fill_type = element.get("d"), "evenOdd"
	else:
		sys.exit(f"unsupported element {element.tag}")
	pad = " " * indent
	return (f'{pad}<path\n{pad}    android:fillColor="{colour(element.get("fill"))}"\n'
			f'{pad}    android:fillType="{fill_type}"\n{pad}    android:pathData="{data}" />\n')


def group_xml(group):
	match = TRANSFORM.fullmatch(group.get("transform", ""))
	if not match:
		sys.exit(f"unsupported transform {group.get('transform')!r}")
	x, y, scale = match.groups()
	inner = "".join(path_xml(child, 8) for child in group)
	return (f'    <group\n        android:translateX="{x}"\n        android:translateY="{y}"\n'
			f'        android:scaleX="{scale}"\n        android:scaleY="{scale}">\n{inner}    </group>\n')


def vector_xml(svg_path):
	root = ET.parse(svg_path).getroot()
	_, _, width, height = root.get("viewBox").split()
	body = "".join(group_xml(child) if child.tag == SVG + "g" else path_xml(child, 4) for child in root)
	return ('<?xml version="1.0" encoding="utf-8"?>\n'
			'<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
			f'    android:width="{width}dp"\n    android:height="{height}dp"\n'
			f'    android:viewportWidth="{width}"\n    android:viewportHeight="{height}">\n{body}</vector>\n')


def sources():
	art = {BRAND / name: resource for name, resource in ART.items()}
	icons = {BRAND / "icons" / f"{name}.svg": "ic_" + name.replace("-", "_") for name in ICONS}
	return {**art, **icons}


def main():
	for svg_path, resource in sources().items():
		out = DRAWABLE / f"{resource}.xml"
		out.write_text(vector_xml(svg_path), encoding="utf-8", newline="\n")
		print("wrote", out.relative_to(ROOT).as_posix())


if __name__ == "__main__":
	main()
