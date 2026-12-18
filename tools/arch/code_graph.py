from collections import defaultdict
from dataclasses import dataclass

from code_files import WORD
from repo_check import SHARED_MAY_IMPORT
from repo_modules import reach

OWN_CODE = "app.otto."
USED_BY_SHOWN = 5
ROW_KINDS_SKIPPED = ("typealias",)
GENERATED = {"app.otto.R": "androidApp", "app.otto.BuildConfig": "androidApp"}


@dataclass(frozen=True)
class Row:
	module: str
	name: str
	kind: str
	file: object
	line: int
	names: tuple
	implements: tuple
	words: frozenset


class Symbols:
	def __init__(self, files, modules):
		self.by_fq = dict(GENERATED)
		self.packages = defaultdict(set)
		for file in sorted(files, key=lambda f: (f.test, f.path)):
			if file.language != "kotlin":
				continue
			self.packages[file.package].add(file.module)
			for name in [d.name for d in file.declarations] + list(file.functions):
				self.by_fq.setdefault(f"{file.package}.{name}", file.module)
		framework = next(m for m in modules if m.framework)
		self.framework = framework.framework
		self.swift_target = framework.id
		self.swift_sees = {framework.id, *reach(modules, framework.id)}

	def resolve(self, name):
		if name.endswith(".*"):
			owners = self.packages.get(name[:-2])
			if owners:
				return sorted(owners)[0]
			name = name[:-2]
		parts = name.split(".")
		for size in range(len(parts), 1, -1):
			owner = self.by_fq.get(".".join(parts[:size]))
			if owner:
				return owner
		return None

	def sees(self, reader, owner, name):
		if reader.language == "swift":
			if owner.language == "swift":
				return True
			return owner.module in self.swift_sees and any(i == self.framework for i, _ in reader.imports)
		if owner.language != "kotlin":
			return False
		if reader.package == owner.package:
			return True
		full = f"{owner.package}.{name}"
		return any(i == full or i == f"{owner.package}.*" or i.startswith(full + ".") for i, _ in reader.imports)


def own_imports(file, symbols):
	if file.language == "swift":
		return [(name, line, symbols.swift_target) for name, line in file.imports if name == symbols.framework]
	return [(name, line, symbols.resolve(name)) for name, line in file.imports if name.startswith(OWN_CODE)]


def span_words(file, declaration):
	later = [d.start for d in file.declarations if d.start > declaration.start]
	return frozenset(WORD.findall(file.code[declaration.start : min(later, default=len(file.code))]))


def file_rows(file):
	public = [d for d in file.declarations if not d.hidden and d.kind not in ROW_KINDS_SKIPPED]
	if public:
		return [Row(file.module, d.name, d.kind, file, d.line, (d.name,), d.supertypes, span_words(file, d)) for d in public]
	if file.functions:
		return [Row(file.module, file.stem, "file", file, 1, file.functions, (), file.words)]
	return []


def preferred(row):
	return (row.module, row.name, "common" not in row.file.source_set, row.file.path, row.line)


def all_rows(files):
	rows, seen = [], set()
	for row in sorted((row for file in files if not file.test for row in file_rows(file)), key=preferred):
		if (row.module, row.name) not in seen:
			seen.add((row.module, row.name))
			rows.append(row)
	return rows


def primary_name(file, rows_by_file):
	rows = rows_by_file.get(file.path)
	return rows[0].name if rows else file.stem


def rows_by_word(rows):
	by_word = defaultdict(list)
	for row in rows:
		for name in row.names:
			by_word[name].append(row)
	return by_word


def uses_count(row, by_word, symbols):
	used = set()
	for word in row.words & by_word.keys():
		for other in by_word[word]:
			if other is not row and other.module == row.module and (other.file is row.file or symbols.sees(row.file, other.file, word)):
				used.add(id(other))
	return len(used)


def references(rows, files, symbols):
	by_word = rows_by_word(rows)
	readers = defaultdict(set)
	for file in files:
		for word in file.words & by_word.keys():
			for row in by_word[word]:
				if row.file.path != file.path and symbols.sees(file, row.file, word):
					readers[id(row)].add(file)
	return readers


def class_rows(rows, files, symbols):
	readers = references(rows, files, symbols)
	by_word = rows_by_word(rows)
	rows_by_file = defaultdict(list)
	for row in rows:
		rows_by_file[row.file.path].append(row)
	out = defaultdict(list)
	for row in rows:
		users = readers[id(row)]
		main = [u for u in users if not u.test]
		entry = {
			"name": row.name,
			"kind": row.kind,
			"file": row.file.path,
			"line": row.line,
			"fileLines": row.file.lines,
			"in": len(main),
			"inAll": len(users),
			"inCross": sum(1 for u in main if u.module != row.module),
			"out": uses_count(row, by_word, symbols),
			"usedBy": sorted({primary_name(u, rows_by_file) for u in main})[:USED_BY_SHOWN],
		}
		if row.kind == "file":
			entry["functions"] = list(row.names)
		if row.implements:
			entry["implements"] = list(row.implements)
		out[row.module].append(entry)
	return {module: sorted(entries, key=lambda e: (e["name"], e["file"])) for module, entries in sorted(out.items())}


def may_import(module_id):
	if module_id in SHARED_MAY_IMPORT:
		return sorted(set(SHARED_MAY_IMPORT[module_id]) - {module_id})
	return None


def allowed_targets(modules, module_id):
	listed = may_import(module_id)
	return set(listed) if listed is not None else set(reach(modules, module_id))


def gradle_kind(module, target):
	kinds = sorted({kind for kind, to in module.dependencies if to == target and kind != "export"})
	return kinds[0] if kinds else None


def same_package_refs(file, symbols, files_by_module, target):
	names = set()
	for owner in files_by_module[target]:
		if owner.package != file.package or owner.test or owner.language != "kotlin":
			continue
		for name in [d.name for d in owner.declarations if not d.hidden] + list(owner.functions):
			if name in file.words:
				names.add(name)
	return len(names)


def import_counts(files, symbols):
	counts = defaultdict(lambda: {"importLines": 0, "testImportLines": 0, "files": set()})
	unresolved = []
	for file in files:
		for name, line, target in own_imports(file, symbols):
			if target is None:
				unresolved.append(f"{file.path}:{line} {name}")
			elif target != file.module:
				count = counts[(file.module, target)]
				count["testImportLines" if file.test else "importLines"] += 1
				if not file.test:
					count["files"].add(file.path)
	return counts, sorted(unresolved)


def module_edges(modules, files, symbols):
	counts, unresolved = import_counts(files, symbols)
	files_by_module = defaultdict(list)
	for file in files:
		files_by_module[file.module].append(file)
	edges = []
	for module in modules:
		allowed = allowed_targets(modules, module.id)
		for target in modules:
			if target.id == module.id:
				continue
			count = counts.get((module.id, target.id), {"importLines": 0, "testImportLines": 0, "files": set()})
			same = sum(same_package_refs(f, symbols, files_by_module, target.id) for f in files_by_module[module.id] if not f.test and f.language == "kotlin")
			if count["importLines"] + same == 0:
				continue
			edges.append({
				"from": module.id,
				"to": target.id,
				"importLines": count["importLines"],
				"testImportLines": count["testImportLines"],
				"importingFiles": len(count["files"]),
				"samePackageRefs": same,
				"gradle": gradle_kind(module, target.id),
				"allowed": target.id in allowed,
			})
	return edges, unresolved


def violations(modules, files, symbols):
	found = []
	for file in files:
		if file.test:
			continue
		allowed = allowed_targets(modules, file.module)
		for name, line, target in own_imports(file, symbols):
			if target and target != file.module and target not in allowed:
				rule = "SHARED_MAY_IMPORT in tools/checks/repo_check.py" if file.module in SHARED_MAY_IMPORT else "the module's Gradle dependencies"
				found.append({"kind": "import", "from": file.module, "to": target, "import": name, "file": file.path, "line": line, "rule": rule})
	return sorted(found, key=lambda v: (v["file"], v["line"]))


def rules(modules):
	return {
		"file": ".claude/rules/code-structure.md",
		"repoCheck": "tools/checks/repo_check.py",
		"modules": [
			{"module": m.id, "repoCheckMay": may_import(m.id), "gradleReach": reach(modules, m.id)}
			for m in sorted(modules, key=lambda m: m.id)
		],
	}
