import re
from dataclasses import dataclass

from code_files import kotlin_file, swift_file

INCLUDE = re.compile(r'"(:[\w:]+)"')
PROJECT_DEPENDENCY = re.compile(r"\b(api|implementation|export)\(project\(\"(:[\w:]+)\"\)\)")
FRAMEWORK = re.compile(r'baseName\s*=\s*"(\w+)"')
SWIFT_APP = "iosApp"
SWIFT_SOURCES = "iosApp/Otto/"
SOURCE_SET = re.compile(r"^(?:shared/[\w-]+|androidApp)/src/(\w+)/.+\.kt$")


@dataclass(frozen=True)
class Module:
	id: str
	path: str
	gradle: str
	framework: str
	dependencies: tuple


def module_id(gradle_path):
	return gradle_path.rsplit(":", 1)[-1]


def gradle_modules(read):
	settings = read("settings.gradle.kts")
	modules = []
	for gradle in INCLUDE.findall(settings):
		path = gradle.strip(":").replace(":", "/")
		build = read(f"{path}/build.gradle.kts")
		dependencies = tuple(sorted({(kind, module_id(target)) for kind, target in PROJECT_DEPENDENCY.findall(build)}))
		framework = FRAMEWORK.search(build)
		modules.append(Module(module_id(gradle), path, gradle, framework.group(1) if framework else None, dependencies))
	return modules


def all_modules(read):
	modules = gradle_modules(read)
	framework = next(m for m in modules if m.framework)
	modules.append(Module(SWIFT_APP, SWIFT_APP, None, None, (("framework", framework.id),)))
	return modules


def module_of_path(modules, path):
	for module in modules:
		if path.startswith(module.path + "/"):
			return module
	return None


def code_files(files, modules, read):
	out = []
	for path in files:
		if path.endswith(".kt"):
			found = SOURCE_SET.match(path)
			module = module_of_path(modules, path)
			if found and module:
				out.append(kotlin_file(path, module.id, found.group(1), read(path)))
		elif path.endswith(".swift") and path.startswith(SWIFT_SOURCES):
			out.append(swift_file(path, SWIFT_APP, read(path)))
	return out


def reach(modules, start):
	by_id = {m.id: m for m in modules}
	direct = {target for _, target in by_id[start].dependencies}
	seen, queue = set(direct), list(direct)
	while queue:
		for kind, target in by_id[queue.pop()].dependencies:
			if kind in ("api", "export") and target not in seen:
				seen.add(target)
				queue.append(target)
	return sorted(seen)


def source_sets(files, module_id_):
	sets = {}
	for file in files:
		if file.module == module_id_:
			stats = sets.setdefault(file.source_set, {"files": 0, "lines": 0})
			stats["files"] += 1
			stats["lines"] += file.lines
	return dict(sorted(sets.items()))


def module_rows(modules, files):
	return [
		{
			"id": m.id,
			"path": m.path,
			"gradle": m.gradle,
			"framework": m.framework,
			"sourceSets": source_sets(files, m.id),
		}
		for m in modules
	]
