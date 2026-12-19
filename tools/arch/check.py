import json
import re
import sys

from build_page import NOTES, TEMPLATE
from extract import build

TICKED = re.compile(r"`([^`]+)`")
TYPE_NAME = re.compile(r"^([A-Z][A-Za-z0-9]*[a-z][A-Za-z0-9]*)(?:[.(].*)?$")
MODULE_PATH = re.compile(r"^(?:shared/[\w-]+|androidApp|iosApp)$")
PAGE_KEYS = re.compile(r"const (FIXED|ALIAS) = \{([^}]*)\}")
NOTE_PARTS = ("what", "why", "talks")


def page_routes(template):
	routes = set()
	for _, body in PAGE_KEYS.findall(template):
		routes.update(re.findall(r"(\w+):", body))
	return routes


def prose(node):
	if isinstance(node, str):
		yield node
	elif isinstance(node, dict):
		for value in node.values():
			yield from prose(value)
	elif isinstance(node, list):
		for value in node:
			yield from prose(value)


def known_types(arch):
	names = {row["name"] for rows in arch["classes"].values() for row in rows}
	names |= {port["name"] for port in arch["ports"]}
	names |= {c["name"] for c in arch["backend"]["classes"]}
	return names


def stale_keys(section, notes, known, what):
	return [f"notes {section}: `{key}` names {what} the code lacks" for key in sorted(set(notes.get(section, {})) - known)]


def missing_notes(section, notes, wanted, parts=None):
	found = []
	for key in sorted(wanted):
		note = notes.get(section, {}).get(key)
		if not note:
			found.append(f"notes {section}: `{key}` has no note. Write one in tools/arch/notes.json")
		elif parts and not all(note.get(part) for part in parts):
			empty = ", ".join(part for part in parts if not note.get(part))
			found.append(f"notes {section}: `{key}` has no {empty}. Write it in tools/arch/notes.json")
	return found


def box_problems(notes, arch, routes):
	found = []
	system = {box["id"] for box in notes["system"]["boxes"]}
	parts = {box["id"] for box in notes["containers"]["boxes"]}
	containers = {c["id"] for c in arch["containers"]}
	found += [f"notes containers: box `{b}` is not a container the code has" for b in sorted(parts - containers)]
	found += [f"notes containers: container `{c}` has no box" for c in sorted(containers - parts)]
	outside = set(notes["containers"].get("outside", []))
	found += [f"notes containers: outside box `{b}` is not a system box" for b in sorted(outside - system)]
	for view, boxes in (("system", system), ("containers", parts | outside)):
		for arrow in notes[view]["arrows"]:
			for end in (arrow["from"], arrow["to"]):
				if end not in boxes:
					found.append(f"notes {view}: an arrow names box `{end}`, which the view lacks")
	links = routes | {m["id"] for m in arch["modules"]}
	for view in ("system", "containers"):
		for box in notes[view]["boxes"]:
			if box.get("link") and box["link"] not in links:
				found.append(f"notes {view}: box `{box['id']}` links to `{box['link']}`, which the page cannot show")
	return found


def named_problems(notes, arch):
	types = known_types(arch)
	paths = {m["path"] for m in arch["modules"]}
	found = set()
	for text in prose(notes):
		for ticked in TICKED.findall(text):
			name = TYPE_NAME.match(ticked)
			if name and name.group(1) not in types:
				found.add(f"notes: `{ticked}` names a class or port the code lacks")
			elif MODULE_PATH.match(ticked) and ticked not in paths:
				found.add(f"notes: `{ticked}` names a module the code lacks")
	return sorted(found)


def problems(arch, notes, routes):
	modules = {m["id"] for m in arch["modules"]}
	ports = {p["name"] for p in arch["ports"]}
	classes = {f"{module}.{row['name']}" for module, rows in arch["classes"].items() for row in rows}
	return [
		*stale_keys("modules", notes, modules, "a module"),
		*missing_notes("modules", notes, modules, NOTE_PARTS),
		*stale_keys("ports", notes, ports, "a port"),
		*missing_notes("ports", notes, ports),
		*stale_keys("classes", notes, classes, "a class"),
		*stale_keys("backend", notes, {c["name"] for c in arch["backend"]["classes"]}, "a backend class"),
		*stale_keys("tables", notes, {t["name"] for t in arch["backend"]["tables"]}, "a table"),
		*box_problems(notes, arch, routes),
		*named_problems(notes, arch),
	]


def main():
	notes = json.loads(NOTES.read_text(encoding="utf-8"))
	found = problems(build(), notes, page_routes(TEMPLATE.read_text(encoding="utf-8")))
	for line in found:
		print(f"  {line}")
	print(f"arch check: {len(found)} problem(s)" if found else "arch check: ok, the notes match the code")
	return 1 if found else 0


if __name__ == "__main__":
	sys.exit(main())
