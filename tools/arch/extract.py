import json
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "checks"))

from code_graph import Symbols, all_rows, class_rows, module_edges, rules, violations
from ports import ports
from rails_app import backend
from repo_check import ROOT, read, tracked_files
from repo_modules import all_modules, code_files, module_rows
from repo_parts import container_rows, pipelines

SCHEMA = 2
TOOL_CLIENTS = "tools/"


def text_of(path):
	text = read(path)
	if text is None:
		raise SystemExit(f"extract: cannot read {path} as UTF-8 text")
	return text


def commit():
	return subprocess.run(["git", "rev-parse", "--short=8", "HEAD"], cwd=ROOT, capture_output=True, text=True, check=True).stdout.strip()


def client_texts(files, code):
	texts = [(f.path, f.module, f.literals) for f in code if not f.test]
	texts += [(p, "tools", (text_of(p),)) for p in files if p.startswith(TOOL_CLIENTS) and p.endswith(".py") and "_selftest" not in p]
	return sorted(texts)


def build():
	files = tracked_files()
	modules = all_modules(text_of)
	code = code_files(files, modules, text_of)
	symbols = Symbols(code, modules)
	edges, unresolved = module_edges(modules, code, symbols)
	return {
		"meta": {
			"schema": SCHEMA,
			"commit": commit(),
			"kotlinFiles": sum(1 for f in code if f.language == "kotlin"),
			"swiftFiles": sum(1 for f in code if f.language == "swift"),
			"unresolvedImports": unresolved,
		},
		"containers": container_rows(files, modules),
		"modules": module_rows(modules, code),
		"edges": edges,
		"rules": rules(modules),
		"violations": violations(modules, code, symbols),
		"ports": ports(code, symbols),
		"classes": class_rows(all_rows(code), code, symbols),
		"backend": backend(files, text_of, client_texts(files, code)),
		"pipelines": pipelines(files, text_of),
	}


def main():
	json.dump(build(), sys.stdout, indent=1, sort_keys=True)
	print()
	return 0


if __name__ == "__main__":
	sys.exit(main())
