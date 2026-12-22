#!/usr/bin/env python3
"""Write the iPhone app's icon and wordmark images from the brand SVGs in docs/design/brand.

	python tools/brand/make_ios_assets.py

Each image is a one-page vector PDF in an image set of iosApp/Otto/Assets.xcassets, marked as a
template so SwiftUI tints it, as Android tints its vector drawables. The names match the Android
drawables that tools/brand/make_drawables.py writes from the same SVGs.

The brand SVGs hold paths filled even-odd, drawn with absolute M, L, H, V, A and Z commands, and
every arc is circular and unrotated. Anything else stops the script. PARTS cuts one icon into
images that the app draws on top of each other, so that each part can move on its own. Safe to rerun.
"""

import json
import math
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
BRAND = ROOT / "docs/design/brand"
CATALOG = ROOT / "iosApp/Otto/Assets.xcassets"
SVG = "{http://www.w3.org/2000/svg}"
TOKEN = re.compile(r"[MLHVAZ]|-?(?:\d+\.?\d*|\.\d+)")

ART = {
	"mark/notification-24.svg": "ic_otto_dial",
	"wordmark.svg": "otto_wordmark",
}
ICONS = ["app", "back", "car", "chat", "check", "close", "delete", "down", "engine", "gauge", "hang-up", "history", "garage", "link", "mute", "next", "photo", "plus", "send", "settings", "speaker", "thumbs-down", "thumbs-up"]
PARTS = {
	"icons/link.svg": {"ic_link_box": range(0, 5), "ic_link_inner_arc": range(5, 6), "ic_link_outer_arc": range(6, 7)},
}


def number(value):
	text = f"{value:.4f}".rstrip("0").rstrip(".")
	return "0" if text in ("", "-0") else text


def arc_curves(start, rx, ry, rotation, large, sweep, end):
	if rx != ry or rotation != 0:
		sys.exit("every brand arc is circular and unrotated")
	(x1, y1), (x2, y2), r = start, end, rx
	mx, my = (x1 - x2) / 2, (y1 - y2) / 2
	r = max(r, math.hypot(mx, my))
	root = math.sqrt(max(0.0, (r * r - mx * mx - my * my) / (mx * mx + my * my)))
	if large == sweep:
		root = -root
	cx, cy = root * my + (x1 + x2) / 2, -root * mx + (y1 + y2) / 2
	begin = math.atan2(y1 - cy, x1 - cx)
	turn = math.atan2(y2 - cy, x2 - cx) - begin
	if sweep and turn < 0:
		turn += 2 * math.pi
	if not sweep and turn > 0:
		turn -= 2 * math.pi
	pieces = max(1, math.ceil(abs(turn) / (math.pi / 2) - 1e-9))
	step = turn / pieces
	handle = 4 / 3 * math.tan(step / 4) * r
	curves = []
	for piece in range(pieces):
		a, b = begin + piece * step, begin + (piece + 1) * step
		p0 = (cx + r * math.cos(a), cy + r * math.sin(a))
		p3 = (cx + r * math.cos(b), cy + r * math.sin(b))
		p1 = (p0[0] - handle * math.sin(a), p0[1] + handle * math.cos(a))
		p2 = (p3[0] + handle * math.sin(b), p3[1] - handle * math.cos(b))
		curves.append((p1, p2, p3))
	curves[-1] = (curves[-1][0], curves[-1][1], end)
	return curves


def path_ops(data):
	tokens = TOKEN.findall(data)
	ops, here, index = [], (0.0, 0.0), 0

	def take(count):
		nonlocal index
		values = [float(value) for value in tokens[index:index + count]]
		index += count
		return values

	command = None
	while index < len(tokens):
		if tokens[index].isalpha():
			command = tokens[index]
			index += 1
		if command == "Z":
			ops.append("h")
			command = None
			continue
		if command == "M":
			here = tuple(take(2))
			ops.append(f"{number(here[0])} {number(here[1])} m")
			command = "L"
		elif command in ("L", "H", "V"):
			if command == "L":
				here = tuple(take(2))
			elif command == "H":
				here = (take(1)[0], here[1])
			else:
				here = (here[0], take(1)[0])
			ops.append(f"{number(here[0])} {number(here[1])} l")
		elif command == "A":
			rx, ry, rotation, large, sweep, x, y = take(7)
			for p1, p2, p3 in arc_curves(here, rx, ry, rotation, int(large), int(sweep), (x, y)):
				ops.append(" ".join(number(value) for value in (*p1, *p2, *p3)) + " c")
			here = (x, y)
		else:
			sys.exit(f"unsupported path command {command!r}")
	return ops


def shapes(data):
	return [shape + "Z" for shape in data.split("Z") if shape]


def page_ops(svg_path, part=None):
	root = ET.parse(svg_path).getroot()
	_, _, width, height = (float(value) for value in root.get("viewBox").split())
	ops = [f"1 0 0 -1 0 {number(height)} cm", "0 g"]
	for element in root:
		if element.tag != SVG + "path" or element.get("fill-rule") != "evenodd":
			sys.exit(f"{svg_path.name}: every brand shape is a path filled even-odd")
		data = element.get("d")
		if part is not None:
			data = "".join(shapes(data)[index] for index in part)
		ops += path_ops(data) + ["f*"]
	return width, height, "\n".join(ops) + "\n"


def pdf_bytes(width, height, content):
	stream = content.encode("ascii")
	objects = [
		b"<< /Type /Catalog /Pages 2 0 R >>",
		b"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
		f"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 {number(width)} {number(height)}] "
		"/Resources << >> /Contents 4 0 R >>".encode("ascii"),
		f"<< /Length {len(stream)} >>\nstream\n".encode("ascii") + stream + b"endstream",
	]
	out = bytearray(b"%PDF-1.4\n")
	offsets = []
	for index, body in enumerate(objects, start=1):
		offsets.append(len(out))
		out += f"{index} 0 obj\n".encode("ascii") + body + b"\nendobj\n"
	table = len(out)
	out += f"xref\n0 {len(objects) + 1}\n0000000000 65535 f \n".encode("ascii")
	out += b"".join(f"{offset:010d} 00000 n \n".encode("ascii") for offset in offsets)
	out += f"trailer\n<< /Size {len(objects) + 1} /Root 1 0 R >>\nstartxref\n{table}\n%%EOF\n".encode("ascii")
	return bytes(out)


def contents_json(name):
	return json.dumps({
		"images": [{"filename": f"{name}.pdf", "idiom": "universal"}],
		"info": {"author": "xcode", "version": 1},
		"properties": {"preserves-vector-representation": True, "template-rendering-intent": "template"},
	}, indent=2) + "\n"


def sources():
	art = {BRAND / name: image for name, image in ART.items()}
	icons = {BRAND / "icons" / f"{name}.svg": "ic_" + name.replace("-", "_") for name in ICONS}
	return {**art, **icons}


def write(name, svg_path, part=None):
	folder = CATALOG / f"{name}.imageset"
	folder.mkdir(parents=True, exist_ok=True)
	(folder / f"{name}.pdf").write_bytes(pdf_bytes(*page_ops(svg_path, part)))
	(folder / "Contents.json").write_text(contents_json(name), encoding="utf-8", newline="\n")
	print("wrote", folder.relative_to(ROOT).as_posix())


def main():
	for svg_path, name in sources().items():
		write(name, svg_path)
	for source, parts in PARTS.items():
		for name, part in parts.items():
			write(name, BRAND / source, part)


if __name__ == "__main__":
	main()
