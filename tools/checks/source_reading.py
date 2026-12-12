import json
import re
import shutil
import subprocess
from dataclasses import dataclass
from pathlib import Path

from kotlin_lexer import Unterminated, lex

RUBY_READER = Path(__file__).resolve().with_name("ruby_source.rb")
RUBY_READER_PATH = "tools/checks/ruby_source.rb"
KOTLIN_SUFFIXES = (".kt", ".kts")
RUBY_SUFFIX = ".rb"
KOTLIN_DECLARATION = re.compile(r"(?<![.:])\b(?:class|object|interface)\s+(`|[A-Za-z_]\w*)")


@dataclass(frozen=True)
class SourceComment:
	line: int
	text: str
	after_code: bool


@dataclass(frozen=True)
class DeclaredName:
	line: int
	name: str


@dataclass(frozen=True)
class Source:
	path: str
	comments: tuple
	names: tuple


def line_of(text, offset):
	return text.count("\n", 0, offset) + 1


def kotlin_name(text, found):
	if found.group(1) != "`":
		return found.group(1)
	return text[found.end() : text.index("`", found.end())]


def kotlin_source(path, text):
	lexed = lex(text)
	comments = tuple(
		SourceComment(line_of(text, comment.start), comment.text, bool(lexed.code[: comment.start].strip()))
		for comment in lexed.comments
	)
	names = tuple(
		DeclaredName(line_of(text, found.start()), kotlin_name(text, found))
		for found in KOTLIN_DECLARATION.finditer(lexed.code)
	)
	return Source(path, comments, names)


def kotlin_sources(root, paths, fail):
	for path in paths:
		try:
			text = (root / path).read_text(encoding="utf-8")
		except (UnicodeDecodeError, OSError) as error:
			fail(path, 0, f"cannot be read as UTF-8 text: {error}")
			continue
		try:
			yield kotlin_source(path, text)
		except Unterminated as error:
			fail(path, line_of(text, error.start), "unterminated string or comment. The source checks cannot read past it.")


def ruby_source(record):
	return Source(
		record["path"],
		tuple(SourceComment(c["line"], c["text"], c["after_code"]) for c in record["comments"]),
		tuple(DeclaredName(n["line"], n["name"]) for n in record["names"]),
	)


def ruby_records(root, paths, fail):
	ruby = shutil.which("ruby")
	if ruby is None:
		fail(RUBY_READER_PATH, 0, "`ruby` is not on PATH. The comment and name checks read .rb files with Ruby's own parser.")
		return None
	result = subprocess.run(
		[ruby, str(RUBY_READER)], input="\n".join(paths).encode("utf-8"), cwd=root, capture_output=True
	)
	if result.returncode != 0:
		fail(RUBY_READER_PATH, 0, f"Ruby exited {result.returncode}: {result.stderr.decode('utf-8', 'replace').strip()}")
		return None
	records = (json.loads(line) for line in result.stdout.decode("utf-8").splitlines())
	return {record["path"]: record for record in records}


def ruby_sources(root, paths, fail):
	if not paths:
		return
	records = ruby_records(root, paths, fail)
	if records is None:
		return
	for path in paths:
		record = records.get(path)
		if record is None:
			fail(path, 0, "Ruby returned no reading for it.")
		elif "error" in record:
			fail(path, record["error_line"] or 0, f"Ruby cannot parse it: {record['error']}")
		else:
			yield ruby_source(record)


def read_sources(root, paths, fail):
	yield from kotlin_sources(root, [p for p in paths if p.endswith(KOTLIN_SUFFIXES)], fail)
	yield from ruby_sources(root, [p for p in paths if p.endswith(RUBY_SUFFIX)], fail)
