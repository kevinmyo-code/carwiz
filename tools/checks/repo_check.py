#!/usr/bin/env python3
"""Check the repository for things that must never be pushed, and for broken agent config.

Run it before you push. CI runs the same command.

	python tools/checks/repo_check.py

It checks tracked files only (`git ls-files`):
1. No secret file is tracked, such as `local.properties` or a keystore.
2. No tracked text file holds a key, a private key block, or a path into a user's home folder.
3. Every JSON file under `.claude/`, and `.mcp.json`, parses.
4. Every `tools/...` or `scripts/...` path named in a hook command exists.
5. Every `mcp__<server>__` tool named in `.claude/` has that server in `.mcp.json`.
6. Every skill folder has a `SKILL.md` whose `name` matches the folder.
7. Every relative link in the skills and in `docs/` points at a file that exists.
8. No source file is longer than the hard cap in `.claude/rules/code-structure.md`.
9. Shared common code imports no Android or vendor SDK, and each shared module imports only the modules it may use.
10. Every Gemini model that the app's Gemini adapters name is on the backend relay's allowlist.
11. Kotlin and Ruby source carries no comment, except one that starts with the kept-comment marker.
12. No Kotlin or Ruby class, object, interface, module, or file name uses a catch-all word such as `Manager`.

Exit code 0 means every check passed. Exit code 1 lists each failure as `path:line: message`.
"""

import json
import re
import subprocess
import sys
from pathlib import Path

from source_lexer import Unterminated, lex

ROOT = Path(__file__).resolve().parents[2]

SECRET_FILES = re.compile(
	r"(^|/)(local\.properties|\.env(\..+)?|google-services\.json|GoogleService-Info\.plist|"
	r"settings\.local\.json|mcp\.env|.+\.(jks|keystore|pem|p12|mobileprovision))$"
)
ALLOWED_SECRET_NAMES = {".env.example"}

CONTENT_RULES = [
	(re.compile(r"AIza[0-9A-Za-z_\-]{35}"), "Google API key"),
	(re.compile(r"\bsk-[A-Za-z0-9_\-]{20,}"), "API secret key"),
	(re.compile(r"\bgh[pousr]_[A-Za-z0-9]{36,}"), "GitHub token"),
	(re.compile(r"\bgithub_pat_[A-Za-z0-9_]{40,}"), "GitHub token"),
	(re.compile(r"\bAKIA[0-9A-Z]{16}\b"), "AWS access key id"),
	(re.compile(r"\bxox[abprs]-[A-Za-z0-9\-]{10,}"), "Slack token"),
	(re.compile(r"-----BEGIN [A-Z ]*PRIVATE KEY-----"), "private key block"),
	(re.compile(r"\beyJ[A-Za-z0-9_\-]{20,}\.eyJ[A-Za-z0-9_\-]{20,}\.[A-Za-z0-9_\-]{10,}"), "JWT"),
	(re.compile(r"(?i)\b[a-z]:[\\/]+users[\\/]+(?!you\b|name\b|<)[a-z0-9._\-]+[\\/]"), "Windows home path"),
	(re.compile(r"(?<![\w.])/(?:home|Users)/(?!you\b|name\b|<|runner\b)[a-z0-9._\-]+/"), "home path"),
]

TEXT_SUFFIXES = {
	".md", ".py", ".sh", ".json", ".yml", ".yaml", ".kt", ".kts", ".swift", ".toml", ".xml",
	".txt", ".properties", ".gradle", ".ps1", ".bat", ".cmd", ".csv", ".rb", ".ru", ".erb", "",
}
VENDORED = (".claude/skills/",)
LINK = re.compile(r"\]\(([^)\s]+)\)")
HOOK_PATH = re.compile(r"\b((?:tools|scripts)/[\w./\-]+\.\w+)")
MCP_TOOL = re.compile(r"\bmcp__([A-Za-z0-9\-]+)__")

HARD_CAP_LINES = 800
SOURCE_SUFFIXES = {".kt", ".kts", ".swift", ".py", ".rb"}
VENDORED_SOURCE = (".claude/",)

KEPT_COMMENT_MARKER = "CONSTRAINT:"
SOURCE_LANGUAGES = {".kt": "kotlin", ".kts": "kotlin", ".rb": "ruby"}
GENERATED_SOURCE = ("backend/db/schema.rb",)
COMMENT_OPENER = re.compile(r"^(//+|/\*+|#|=begin)[ \t]*")
KEPT_COMMENT = re.compile(rf"{re.escape(KEPT_COMMENT_MARKER)}[ \t]*\S")
RUBY_MAGIC_COMMENT = re.compile(
	r"#[ \t]*(?:frozen_string_literal|encoding|coding|warn_indent|shareable_constant_value):[ \t]*[\w\-]+[ \t]*$"
)

NAMED_SUFFIXES = {".kt", ".rb"}
CATCH_ALL_WORDS = {"manager", "helper", "util", "utils", "session"}
NAME_WORD = re.compile(r"[A-Z]+(?![a-z])|[A-Z]?[a-z0-9]+")
DECLARATION = {
	"kotlin": re.compile(r"(?<![.:])\b(?:class|object|interface)\s+([A-Za-z_]\w*)"),
	"ruby": re.compile(r"(?<![.:])\b(?:class|module)\s+([A-Z][\w:]*)"),
}
CATCH_ALL_NAMES_ALLOWED = {
	"OnnxSession": "Builds an ONNX Runtime `OrtSession`, the vendor's own term.",
	"test_helper": "Rails tests load their setup with `require \"test_helper\"`.",
	"AdapterSession": "Predates the check, and shared/garage uses it. Kevin rules on a rename across modules.",
	"SessionStart": "The result of opening an AdapterSession. It renames with AdapterSession.",
	"AdapterSessionTest": "Tests AdapterSession. It renames with AdapterSession.",
	"SessionLogTest": "Predates the check. It tests the shared/obd debug log, and Kevin rules on its name.",
}

SHARED_SOURCE = re.compile(r"^shared/([\w\-]+)/src/(\w+)/.+\.kt$")
IMPORT = re.compile(r"^\s*import\s+([\w.]+)")
PLATFORM_IMPORTS = ("android.", "androidx.", "com.google.", "com.cartesia.", "com.openai.", "com.anthropic.")
GEMINI_ADAPTERS = "androidApp/src/main/kotlin/app/otto/voice/gemini/"
RELAY_ALLOWLIST = "backend/app/gemini/gemini_allowlist.rb"
MODEL_CONSTANT = re.compile(r'\bconst val MODEL = "([^"]+)"')
SHARED_MAY_IMPORT = {
	"model": ("model",),
	"obd": ("obd", "model"),
	"garage": ("garage", "obd", "model"),
	"voice": ("voice", "model"),
}


def tracked_files():
	out = subprocess.run(
		["git", "ls-files", "-z"], cwd=ROOT, capture_output=True, check=True
	).stdout.decode("utf-8")
	return [p for p in out.split("\0") if p]


def read(path):
	try:
		return (ROOT / path).read_text(encoding="utf-8")
	except (UnicodeDecodeError, OSError):
		return None


def check_secret_files(files, fail):
	for path in files:
		name = path.rsplit("/", 1)[-1]
		if name not in ALLOWED_SECRET_NAMES and SECRET_FILES.search(path):
			fail(path, 0, "secret or machine-local file is tracked")


def check_content(files, fail):
	for path in files:
		if Path(path).suffix.lower() not in TEXT_SUFFIXES or path.startswith(VENDORED):
			continue
		if path == "tools/checks/repo_check.py":
			continue
		text = read(path)
		if text is None:
			continue
		for number, line in enumerate(text.splitlines(), 1):
			for pattern, label in CONTENT_RULES:
				if pattern.search(line):
					fail(path, number, f"{label} in a tracked file")


def check_json(files, fail):
	for path in files:
		if path == ".mcp.json" or (path.startswith(".claude/") and path.endswith(".json")):
			text = read(path)
			try:
				json.loads(text or "")
			except ValueError as error:
				fail(path, 0, f"JSON does not parse: {error}")


def hook_commands(node):
	if isinstance(node, dict):
		for key, value in node.items():
			if key == "command" and isinstance(value, str):
				yield value
			else:
				yield from hook_commands(value)
	elif isinstance(node, list):
		for item in node:
			yield from hook_commands(item)


def check_hook_paths(fail):
	path = ".claude/settings.json"
	text = read(path)
	if text is None:
		return
	try:
		settings = json.loads(text)
	except ValueError:
		return
	for command in hook_commands(settings.get("hooks", {})):
		for target in sorted(set(HOOK_PATH.findall(command))):
			if not (ROOT / target).is_file():
				fail(path, 0, f"hook names `{target}`, which does not exist")


def check_mcp_tools(files, fail):
	servers = set()
	text = read(".mcp.json") if ".mcp.json" in files else None
	if text:
		try:
			servers = set(json.loads(text).get("mcpServers", {}))
		except ValueError:
			pass
	for path in files:
		if not path.startswith(".claude/") or path.startswith(VENDORED):
			continue
		body = read(path)
		if body is None:
			continue
		for number, line in enumerate(body.splitlines(), 1):
			for server in MCP_TOOL.findall(line):
				if server not in servers:
					fail(path, number, f"names MCP server `{server}`, which `.mcp.json` does not define")


def check_skills(files, fail):
	folders = sorted({p.split("/")[2] for p in files if p.startswith(".claude/skills/") and p.count("/") >= 3})
	for folder in folders:
		if folder == "LICENSES":
			continue
		path = f".claude/skills/{folder}/SKILL.md"
		text = read(path) if path in files else None
		if text is None:
			fail(f".claude/skills/{folder}", 0, "skill folder has no SKILL.md")
			continue
		match = re.search(r"^name:\s*[\"']?([^\"'\n]+?)[\"']?\s*$", text, re.MULTILINE)
		if not match:
			fail(path, 0, "SKILL.md has no `name` in its frontmatter")
		elif match.group(1) != folder:
			fail(path, 0, f"frontmatter name `{match.group(1)}` does not match the folder")


def check_links(files, fail):
	tracked = set(files)
	for path in files:
		if not path.endswith(".md"):
			continue
		if not (path.startswith((".claude/", "docs/")) or "/" not in path):
			continue
		text = read(path)
		if text is None:
			continue
		in_code = False
		for number, line in enumerate(text.splitlines(), 1):
			if line.lstrip().startswith("```"):
				in_code = not in_code
			if in_code:
				continue
			for target in LINK.findall(re.sub(r"`[^`]*`", "", line)):
				if re.match(r"^[a-z][a-z0-9+.\-]*:", target) or target.startswith(("#", "<", "/")):
					continue
				relative = target.split("#", 1)[0].split("?", 1)[0]
				if not relative:
					continue
				resolved = (Path(path).parent / relative).as_posix()
				parts = []
				for part in resolved.split("/"):
					if part == "..":
						if parts:
							parts.pop()
					elif part not in (".", ""):
						parts.append(part)
				joined = "/".join(parts)
				is_dir = any(p.startswith(joined.rstrip("/") + "/") for p in tracked)
				if joined not in tracked and not is_dir:
					fail(path, number, f"link target `{target}` does not exist")


def check_source_size(files, fail):
	for path in files:
		if Path(path).suffix not in SOURCE_SUFFIXES or path.startswith(VENDORED_SOURCE):
			continue
		text = read(path)
		if text is None:
			continue
		lines = len(text.splitlines())
		if lines > HARD_CAP_LINES:
			fail(path, 0, f"{lines} lines, over the hard cap of {HARD_CAP_LINES}. Split it by job.")


def check_shared_imports(files, fail):
	for path in files:
		source = SHARED_SOURCE.match(path)
		if not source:
			continue
		module, source_set = source.groups()
		allowed = SHARED_MAY_IMPORT.get(module, (module, "model"))
		text = read(path)
		if text is None:
			continue
		for number, line in enumerate(text.splitlines(), 1):
			found = IMPORT.match(line)
			if not found:
				continue
			name = found.group(1)
			if source_set.startswith("common") and name.startswith(PLATFORM_IMPORTS):
				fail(path, number, f"imports `{name}`. Shared common code takes no Android or vendor SDK import.")
			elif name.startswith("app.otto.") and name.split(".")[2] not in allowed:
				fail(path, number, f"imports `{name}`. shared/{module} may import only {', '.join(allowed)}.")


def check_relayed_models(files, fail):
	allowlist = read(RELAY_ALLOWLIST) if RELAY_ALLOWLIST in files else None
	if allowlist is None:
		return
	for path in files:
		if not (path.startswith(GEMINI_ADAPTERS) and path.endswith(".kt")):
			continue
		for number, line in enumerate((read(path) or "").splitlines(), 1):
			found = MODEL_CONSTANT.search(line)
			if found and f'"{found.group(1)}"' not in allowlist:
				fail(path, number, f"names Gemini model `{found.group(1)}`, which {RELAY_ALLOWLIST} does not relay.")


def lexed_source(files, fail):
	for path in files:
		if Path(path).suffix not in SOURCE_LANGUAGES or path.startswith(VENDORED_SOURCE):
			continue
		text = read(path)
		if text is None:
			continue
		try:
			yield path, text, lex(text, SOURCE_LANGUAGES[Path(path).suffix])
		except Unterminated as error:
			fail(path, text.count("\n", 0, error.start) + 1, "unterminated string or comment. The source checks cannot read past it.")


def comment_is_kept(comment, lexed):
	if comment.start == 0 and comment.text.startswith("#!"):
		return True
	if RUBY_MAGIC_COMMENT.match(comment.text) and not lexed.code[: comment.start].strip():
		return True
	return bool(KEPT_COMMENT.match(COMMENT_OPENER.sub("", comment.text, count=1)))


def check_comments(sources, fail):
	for path, text, lexed in sources:
		if path.startswith(GENERATED_SOURCE):
			continue
		for comment in lexed.comments:
			if not comment_is_kept(comment, lexed):
				fail(
					path,
					text.count("\n", 0, comment.start) + 1,
					f"comment. Delete it, or start it with `{KEPT_COMMENT_MARKER}` and the constraint the code cannot express.",
				)


def catch_all(name):
	words = {word.lower() for word in NAME_WORD.findall(name)}
	return name not in CATCH_ALL_NAMES_ALLOWED and bool(words & CATCH_ALL_WORDS)


def check_catch_all_names(sources, fail):
	advice = "Name it for its one job, or list a vendor's own term in CATCH_ALL_NAMES_ALLOWED."
	for path, text, lexed in sources:
		suffix = Path(path).suffix
		if suffix not in NAMED_SUFFIXES:
			continue
		if catch_all(Path(path).stem):
			fail(path, 0, f"file name uses a catch-all word. {advice}")
		for found in DECLARATION[SOURCE_LANGUAGES[suffix]].finditer(lexed.code):
			for name in found.group(1).split("::"):
				if catch_all(name):
					fail(path, text.count("\n", 0, found.start()) + 1, f"`{name}` uses a catch-all word. {advice}")


def main():
	files = tracked_files()
	failures = []

	def fail(path, line, message):
		failures.append(f"{path}:{line}: {message}" if line else f"{path}: {message}")

	check_secret_files(files, fail)
	check_content(files, fail)
	check_json(files, fail)
	check_hook_paths(fail)
	check_mcp_tools(files, fail)
	check_skills(files, fail)
	check_links(files, fail)
	check_source_size(files, fail)
	check_shared_imports(files, fail)
	check_relayed_models(files, fail)
	sources = list(lexed_source(files, fail))
	check_comments(sources, fail)
	check_catch_all_names(sources, fail)

	if failures:
		print(f"repo_check: {len(failures)} failure(s) in {len(files)} tracked files")
		for line in failures:
			print("  " + line)
		return 1
	print(f"repo_check: ok, {len(files)} tracked files")
	return 0


if __name__ == "__main__":
	sys.exit(main())
