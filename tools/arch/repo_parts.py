import re

SOURCE_SUFFIXES = (".kt", ".swift", ".rb", ".py")
TEST_PATH = re.compile(r"/src/\w*[Tt]est\w*/|^backend/test/|_selftest\.py$")
WORKFLOWS = ".github/workflows/"
CODEMAGIC = "codemagic.yaml"
STEP_NAME = re.compile(r"^\s*-\s+name:\s*(.+?)\s*$", re.M)
TOP_KEY = re.compile(r"^(\w[\w-]*):\s*(.*)$")
INLINE_LIST = re.compile(r"^\[(.*)\]$")


def containers(modules):
	shared = [m.path for m in modules if m.path.startswith("shared/")]
	return [
		("android", "androidApp", ("androidApp/",), ("androidApp/build.gradle.kts", "androidApp/src/main/AndroidManifest.xml")),
		("iphone", "iosApp", ("iosApp/Otto/",), ("iosApp/project.yml", "shared/ios/build.gradle.kts", "codemagic.yaml", ".github/workflows/ios.yml")),
		("shared", "shared", ("shared/",), ("settings.gradle.kts", *[f"{p}/build.gradle.kts" for p in shared])),
		("backend", "backend", ("backend/app/", "backend/lib/", "backend/test/"), ("backend/Gemfile", "backend/config/routes.rb", "backend/Dockerfile")),
		("database", "backend/db", ("backend/db/",), ("backend/db/schema.rb", "backend/config/database.yml")),
		("tools", "tools", ("tools/",), ("tools/checks/repo_check.py", "tools/gates/run_gates.py")),
	]


def container_rows(files, modules):
	tracked = set(files)
	rows = []
	for container_id, path, prefixes, evidence in containers(modules):
		missing = [e for e in evidence if e not in tracked]
		if missing:
			raise SystemExit(f"extract: container `{container_id}` names evidence that is not tracked: {', '.join(missing)}")
		sources = [f for f in files if f.startswith(prefixes) and f.endswith(SOURCE_SUFFIXES)]
		tests = [f for f in sources if TEST_PATH.search(f)]
		row = {"id": container_id, "path": path, "sourceFiles": len(sources) - len(tests), "testFiles": len(tests), "evidence": list(evidence)}
		if container_id == "tools":
			row["folders"] = sorted({f.split("/")[1] for f in files if f.startswith("tools/") and f.count("/") >= 2})
		rows.append(row)
	return rows


def block_keys(lines, header, indent):
	keys, inside = [], False
	for line in lines:
		if not line.strip():
			continue
		depth = len(line) - len(line.lstrip(" "))
		if depth == indent - 2 and line.strip().startswith(header + ":"):
			inside = True
			continue
		if inside and depth < indent:
			break
		if inside and depth == indent:
			found = re.match(r"\s*([\w-]+):", line)
			if found:
				keys.append(found.group(1))
	return keys


def triggers(lines):
	for line in lines:
		found = TOP_KEY.match(line)
		if found and found.group(1) == "on":
			value = found.group(2).strip()
			inline = INLINE_LIST.match(value)
			if inline:
				return [part.strip() for part in inline.group(1).split(",")]
			if value:
				return [value]
			return block_keys(lines, "on", 2)
	return []


def top_value(lines, key):
	for line in lines:
		found = TOP_KEY.match(line)
		if found and found.group(1) == key:
			return found.group(2).strip().strip('"')
	return None


def workflow(path, text):
	lines = text.splitlines()
	return {
		"file": path,
		"name": top_value(lines, "name") or path,
		"triggers": triggers(lines),
		"jobs": block_keys(lines, "jobs", 2),
		"steps": STEP_NAME.findall(text),
	}


def list_after(lines, key):
	for i, line in enumerate(lines):
		if line.strip() != f"{key}:":
			continue
		indent = len(line) - len(line.lstrip())
		items = []
		for after in lines[i + 1 :]:
			if len(after) - len(after.lstrip()) <= indent or not after.strip().startswith("- "):
				break
			items.append(after.strip()[2:].strip())
		return items
	return []


def codemagic(text):
	lines = text.splitlines()
	return {
		"file": CODEMAGIC,
		"name": "codemagic",
		"triggers": list_after(lines, "events"),
		"jobs": block_keys(lines, "workflows", 2),
		"steps": STEP_NAME.findall(text),
	}


def pipelines(files, read):
	rows = [workflow(p, read(p)) for p in sorted(files) if p.startswith(WORKFLOWS) and p.endswith((".yml", ".yaml"))]
	if CODEMAGIC in files:
		rows.append(codemagic(read(CODEMAGIC)))
	return rows
