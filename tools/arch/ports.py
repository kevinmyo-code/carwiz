import re

from code_files import KOTLIN_TYPE, SWIFT_TYPE, depth_map, line_of, supertypes_after

PORT_KINDS = ("interface", "fun interface")
NOT_ADAPTERS = ("interface", "protocol")
MEMBER = re.compile(r"^\s*(?:(?:override|suspend|public|abstract)\s+)*(fun|val|var)\s+(?:<[^>\n]*>\s*)?(?:[\w.<>?]+\.)?(\w+)", re.M)
ANONYMOUS_OBJECT = re.compile(r"\bobject\s*:\s*([\w.]+)")
EXAMPLES_SHOWN = 3


def body_of(code, start):
	opening = code.find("{", start)
	next_line = code.find("\n\n", start)
	if opening < 0 or (0 <= next_line < opening):
		return ""
	depth = 0
	for i in range(opening, len(code)):
		depth += code[i] == "{"
		depth -= code[i] == "}"
		if depth == 0:
			return code[opening + 1 : i]
	return ""


def members(code, start):
	body = body_of(code, start)
	depths = depth_map(body)
	names = [f"{m.group(2)}()" if m.group(1) == "fun" else m.group(2) for m in MEMBER.finditer(body) if depths[m.start(2)] == 0]
	return list(dict.fromkeys(names))


def port_declarations(files):
	for file in files:
		if file.test or file.language != "kotlin" or not file.path.startswith("shared/"):
			continue
		for d in file.declarations:
			if d.kind in PORT_KINDS and d.visibility == "public":
				yield file, d


def owner_at(file, offset):
	before = [d.name for d in file.declarations if d.start <= offset]
	return before[-1] if before else file.stem


def named_implementers(file):
	pattern = SWIFT_TYPE if file.language == "swift" else KOTLIN_TYPE
	for match in pattern.finditer(file.code):
		keyword = match.group(2)
		if keyword in NOT_ADAPTERS:
			continue
		for name in supertypes_after(file.code, match.end(3)):
			yield name, match.group(3), keyword, line_of(file.code, match.start(3))


def anonymous_implementers(file, lambda_ports):
	if file.language != "kotlin":
		return
	for match in ANONYMOUS_OBJECT.finditer(file.code):
		yield match.group(1).split(".")[-1], f"object in {owner_at(file, match.start())}", "anonymous object", line_of(file.code, match.start())
	for port in lambda_ports:
		for match in re.finditer(rf"(?<![\w.]){port}\s*\{{", file.code):
			before = file.code[: match.start()].rstrip()
			if before.endswith((":", ",")) or re.search(r"\b(interface|class|object)$", before):
				continue
			yield port, f"lambda in {owner_at(file, match.start())}", "lambda", line_of(file.code, match.start())


def implementers(files, ports, symbols):
	lambda_ports = sorted(name for name, (_, d) in ports.items() if d.kind == "fun interface")
	found = {name: [] for name in ports}
	for file in files:
		for port, name, kind, line in [*named_implementers(file), *anonymous_implementers(file, lambda_ports)]:
			if port not in ports:
				continue
			owner_file, _ = ports[port]
			if (file.path, name) == (owner_file.path, port) or not symbols.sees(file, owner_file, port):
				continue
			found[port].append({"name": name, "kind": kind, "module": file.module, "file": file.path, "line": line, "set": file.source_set, "test": file.test})
	return found


def doubles(found):
	tests = sorted((d for d in found if d["test"]), key=lambda d: (d["file"], d["line"]))
	return {
		"count": len(tests),
		"examples": [d["name"] for d in tests[:EXAMPLES_SHOWN]],
		"modules": sorted({d["module"] for d in tests}),
		"sets": sorted({d["set"] for d in tests}),
	}


def ports(files, symbols):
	declared = {}
	for file, d in port_declarations(files):
		declared.setdefault(d.name, (file, d))
	found = implementers(files, declared, symbols)
	rows = []
	for name, (file, d) in declared.items():
		adapters = sorted(
			({k: v for k, v in a.items() if k != "test"} for a in found[name] if not a["test"]),
			key=lambda a: (a["module"], a["file"], a["line"], a["name"]),
		)
		rows.append({
			"name": name,
			"module": file.module,
			"file": file.path,
			"line": d.line,
			"funInterface": d.kind == "fun interface",
			"methods": members(file.code, d.start),
			"adapters": adapters,
			"testDoubles": doubles(found[name]),
		})
	return sorted(rows, key=lambda p: (p["module"], p["name"]))
