import re
from collections import defaultdict
from pathlib import PurePosixPath

ROUTES = "backend/config/routes.rb"
SCHEMA = "backend/db/schema.rb"
GEMFILE = "backend/Gemfile"
APP = "backend/app/"
LIB = "backend/lib/"
TESTS = "backend/test/"
ROUTE = re.compile(r'^\s*(get|post|put|patch|delete)\s+"([^"]+)"\s*=>\s*"([\w/]+)#(\w+)"', re.M)
MOUNT = re.compile(r'^\s*mount\s+([\w:]+)\s*=>\s*"([^"]+)"', re.M)
TABLE = re.compile(r'^\s*create_table\s+"(\w+)"')
COLUMN = re.compile(r'^\s*t\.(\w+)\s+"(\w+)"')
UNIQUE_INDEX = re.compile(r'^\s*t\.index\s+\[([^\]]*)\].*\bunique:\s*true')
FOREIGN_KEY = re.compile(r'^\s*add_foreign_key\s+"(\w+)",\s*"(\w+)"', re.M)
GEM = re.compile(r'^gem\s+"([\w-]+)"', re.M)
RUBY_TYPE = re.compile(r"^(class|module)\s+([A-Z][\w:]*)(?:\s*<\s*([\w:]+))?", re.M)
TABLE_NAME = re.compile(r'self\.table_name\s*=\s*"(\w+)"')
CONSTANT = re.compile(r"\b[A-Z]\w*(?:::[A-Z]\w*)*")
PATH_PARAM = re.compile(r":\w+")
RECORD_BASE = "ApplicationRecord"
INTERNAL = "tablesNamed"
SNAKE_WORD = re.compile(r"\b[a-z][a-z_]*\b")


def underscore(name):
	return re.sub(r"(?<=[a-z0-9])(?=[A-Z])", "_", name.split("::")[-1]).lower()


def plural(word):
	if word.endswith("y") and not word.endswith(("ay", "ey", "oy", "uy")):
		return word[:-1] + "ies"
	if word.endswith(("s", "x", "ch", "sh")):
		return word + "es"
	return word + "s"


def tables(read):
	rows, current = [], None
	for line in read(SCHEMA).splitlines():
		opened = TABLE.match(line)
		if opened:
			current = {"name": opened.group(1), "columns": [], "uniqueIndexes": []}
			rows.append(current)
			continue
		if current is None:
			continue
		column = COLUMN.match(line)
		unique = UNIQUE_INDEX.match(line)
		if column and column.group(1) != "index":
			current["columns"].append({"name": column.group(2), "type": column.group(1)})
		elif unique:
			current["uniqueIndexes"].append(re.findall(r'"(\w+)"', unique.group(1)))
		elif line.strip() == "end":
			current = None
	return sorted(rows, key=lambda t: t["name"])


def area_of(path):
	if path.startswith(LIB):
		return "lib"
	return PurePosixPath(path[len(APP):]).parts[0]


def ruby_types(files, read, table_names):
	found = []
	for path in files:
		if not (path.startswith((APP, LIB)) and path.endswith(".rb")):
			continue
		text = read(path)
		for match in RUBY_TYPE.finditer(text):
			name, base = match.group(2), match.group(3)
			named_table = TABLE_NAME.search(text)
			table = named_table.group(1) if named_table else plural(underscore(name))
			found.append({
				"name": name,
				"kind": match.group(1),
				"area": area_of(path),
				"file": path,
				"line": text.count("\n", 0, match.start()) + 1,
				"lines": len(text.splitlines()),
				"super": base,
				"table": table if base == RECORD_BASE and table in table_names else None,
				"words": set(CONSTANT.findall(text)),
				INTERNAL: set(SNAKE_WORD.findall(text)) & table_names,
			})
	return found


def with_uses(types, files, read):
	names = {t["name"] for t in types}
	app_users, test_users = defaultdict(set), defaultdict(set)
	for t in types:
		for word in t["words"] & names:
			if word != t["name"]:
				app_users[word].add(t["file"])
	for path in files:
		if path.startswith(TESTS) and path.endswith(".rb"):
			for word in set(CONSTANT.findall(read(path))) & names:
				test_users[word].add(path)
	rows = []
	for t in types:
		row = {k: v for k, v in t.items() if k != "words"}
		row["uses"] = sorted((t["words"] & names) - {t["name"]})
		row["in"] = len(app_users[t["name"]] - {t["file"]})
		row["inTests"] = len(test_users[t["name"]])
		rows.append(row)
	return sorted(rows, key=lambda r: (r["area"], r["name"]))


def controller_class(controller):
	return "".join(part.capitalize() for part in controller.split("_")) + "Controller"


def touched_tables(handler, by_name):
	models = {by_name[u]["table"] for u in handler["uses"] if by_name[u]["table"]}
	return sorted(models | handler[INTERNAL])


def route_rows(read, types):
	by_name = {t["name"]: t for t in types}
	text = read(ROUTES)
	found = [(m.start(), m.group(1).upper(), "/" + m.group(2).lstrip("/"), m.group(3), m.group(4)) for m in ROUTE.finditer(text)]
	found += [(m.start(), "ANY", m.group(2), m.group(1), "") for m in MOUNT.finditer(text)]
	rows = []
	for _, verb, path, target, action in sorted(found):
		name = target if verb == "ANY" else (target if "/" in target else controller_class(target))
		handler = by_name.get(name)
		rows.append({
			"verb": verb,
			"path": path,
			"controller": name,
			"action": action,
			"file": handler["file"] if handler else None,
			"tables": touched_tables(handler, by_name) if handler else [],
		})
	return rows


def path_pattern(path):
	parts = [re.escape(part) for part in PATH_PARAM.split(path)]
	return re.compile(r"(?<![\w/])" + r"[^/\s\"']+".join(parts) + r"(?![\w-])")


def with_clients(routes, client_texts):
	for route in routes:
		pattern = path_pattern(route["path"])
		route["clients"] = [
			{"file": path, "module": module}
			for path, module, texts in client_texts
			if any(pattern.search(text) for text in texts)
		]
	return routes


def backend(files, read, client_texts):
	table_rows = tables(read)
	types = with_uses(ruby_types(files, read, {t["name"] for t in table_rows}), files, read)
	app_files = [p for p in files if p.startswith((APP, LIB)) and p.endswith(".rb")]
	return {
		"routes": with_clients(route_rows(read, types), client_texts),
		"tables": table_rows,
		"classes": [{k: v for k, v in t.items() if k != INTERNAL} for t in types],
		"foreignKeys": [{"from": a, "to": b} for a, b in sorted(set(FOREIGN_KEY.findall(read(SCHEMA))))],
		"gems": sorted(GEM.findall(read(GEMFILE))),
		"stats": {
			"appFiles": len(app_files),
			"appLines": sum(len(read(p).splitlines()) for p in app_files),
			"testFiles": sum(1 for p in files if p.startswith(TESTS) and p.endswith("_test.rb")),
		},
	}
