#!/usr/bin/env python3
"""List each Swift or shared/ios Kotlin string literal that copies a word from Android's strings.xml.

	python tools/words/hand_copies.py

A literal copies a word when its text equals one form of the word, with each interpolation standing
in a format slot. A plural's `one` form also matches with `1` written in its count slot. Each line
gives the place, the literal, and every word it equals, so a copy in Swift can read the word from
`Words` instead. Exit code 0 means no copies are left.

A literal that equals a word but is not shown is not a copy: a dictionary key, an enum raw value
or `case` pattern, the fixed data in a `*Shots.swift` screenshot file, and each place that
not_words.tsv lists by its path and a snippet of source around the literal.
"""

import csv
import re
import sys

from android_strings import ROOT, Slot, read_all_words, strings_files
from source_literals import read_literals
from swift_words import output_for

SOURCES = (("iosApp/Otto", ".swift", True), ("shared/ios/src", ".kt", False))
NOT_WORDS = ROOT / "tools/words/not_words.tsv"
FIXTURES = "Shots.swift"
CASE_BEFORE = re.compile(r"\bcase\s*(?:\w+\s*=\s*)?$")


def word_forms(words):
	for word in words:
		for quantity, pieces in word.forms.items():
			yield word, quantity, pieces
			if quantity == "one" and any(isinstance(p, Slot) and p.conversion == "d" for p in pieces):
				yield word, "one with 1", merged(tuple("1" if isinstance(p, Slot) and p.conversion == "d" else p for p in pieces))


def merged(pieces):
	out = []
	for piece in pieces:
		if isinstance(piece, str) and out and isinstance(out[-1], str):
			out[-1] += piece
		else:
			out.append(piece)
	return tuple(out)


def shape(pieces):
	return tuple(piece if isinstance(piece, str) else None for piece in pieces)


def has_words(pieces):
	return any(isinstance(piece, str) and any(c.isalpha() for c in piece) for piece in pieces)


def index_forms(words):
	forms = {}
	for word, quantity, pieces in word_forms(words):
		if has_words(pieces):
			forms.setdefault(shape(pieces), []).append((word, quantity, pieces))
	return forms


def source_files():
	generated = {output_for(strings) for strings in strings_files()}
	for folder, suffix, swift in SOURCES:
		for path in sorted((ROOT / folder).rglob(f"*{suffix}")):
			if path not in generated and not path.name.endswith(FIXTURES):
				yield path, swift


def read_not_words():
	listed = {}
	with NOT_WORDS.open(encoding="utf-8", newline="") as rows:
		for path, snippet, _why in csv.reader(rows, delimiter="\t"):
			listed.setdefault(path, []).append(snippet)
	return listed


def listed_spans(text, snippets):
	for snippet in snippets:
		starts = [m.start() for m in re.finditer(re.escape(snippet), text)]
		if not starts:
			raise ValueError(f"not_words.tsv lists `{snippet}`, which the file no longer holds")
		yield from ((start, start + len(snippet)) for start in starts)


def is_key(text, literal):
	before = text[: literal.start].rstrip()
	if CASE_BEFORE.search(before):
		return True
	return text[literal.end :].lstrip(" ").startswith(":") and not before.endswith("?")


def find_copies(words):
	forms, not_words = index_forms(words), read_not_words()
	for path, swift in source_files():
		relative = path.relative_to(ROOT).as_posix()
		text = path.read_text(encoding="utf-8")
		spans = list(listed_spans(text, not_words.get(relative, ())))
		for literal in read_literals(text, swift):
			matches = forms.get(shape(literal.pieces))
			if not matches or is_key(text, literal):
				continue
			if any(start <= literal.start and literal.end <= end for start, end in spans):
				continue
			yield relative, text.count("\n", 0, literal.start) + 1, literal, matches


def shown(pieces):
	return "".join(piece if isinstance(piece, str) else f"\\({piece.source})" for piece in pieces)


def main():
	copies = list(find_copies(read_all_words()))
	for path, line, literal, matches in copies:
		names = ", ".join(word.name + (f" [{quantity}]" if quantity else "") for word, quantity, _ in matches)
		print(f"{path}:{line}\t{shown(literal.pieces)!r}\t{names}")
	print(f"hand_copies: {len(copies)} literal(s) copy a strings.xml word", file=sys.stderr)
	return 1 if copies else 0


if __name__ == "__main__":
	sys.exit(main())
