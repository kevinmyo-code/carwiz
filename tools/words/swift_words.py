#!/usr/bin/env python3
"""Write the iPhone app's words from Android's strings files, so both apps show the same words.

	python tools/words/swift_words.py          write the files
	python tools/words/swift_words.py --check  exit 1 when a file differs from its strings file

`strings.xml` becomes `iosApp/Otto/Words.swift`. A feature with many words keeps them in a file of
its own: `strings_health_history.xml` becomes `iosApp/Otto/WordsHealthHistory.swift`, which adds to
the same `Words` enum. That keeps each file under the line cap.

Each string becomes a static member of the `Words` enum, named in lower camel case: `garage_title` is
`Words.garageTitle`. A string with format slots becomes a function that takes one argument per
slot, in slot order. A plural takes its count as the argument in its one integer slot, or as a
first argument when it has none, and picks `one` for a count of 1, as Android does in English.
Safe to rerun.
"""

import sys

from android_strings import ROOT, STRINGS, Slot, read_words, strings_files

OUTPUT_FOLDER = ROOT / "iosApp/Otto"
SWIFT_KEYWORDS = {
	"as", "break", "case", "catch", "class", "continue", "default", "defer", "do", "else", "enum",
	"extension", "fallthrough", "false", "for", "func", "guard", "if", "import", "in", "init", "inout",
	"internal", "is", "let", "nil", "operator", "private", "protocol", "public", "repeat", "return",
	"self", "static", "struct", "subscript", "super", "switch", "throw", "throws", "true", "try",
	"typealias", "var", "where", "while",
}
PARAMETER_TYPES = {"s": "some CustomStringConvertible", "d": "some BinaryInteger", ",d": "some BinaryInteger", ".1f": "Double"}
COUNT = "count"


def swift_name(name):
	first, *rest = name.split("_")
	joined = first + "".join(part[:1].upper() + part[1:] for part in rest)
	return f"`{joined}`" if joined in SWIFT_KEYWORDS else joined


def escaped(text):
	return text.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n").replace("\t", "\\t")


def argument(slot, count_slot):
	return COUNT if slot == count_slot else f"a{slot.index}"


def shown(slot, count_slot):
	name = argument(slot, count_slot)
	if slot.conversion == ",d":
		return f"\\({name}.formatted())"
	if slot.conversion == ".1f":
		return f'\\(String(format: "%.1f", {name}))'
	return f"\\({name})"


def literal(pieces, count_slot):
	return '"' + "".join(escaped(p) if isinstance(p, str) else shown(p, count_slot) for p in pieces) + '"'


def count_slot(word):
	integers = [slot for slot in word.slots() if slot.conversion == "d"]
	return integers[0] if word.plural and len(integers) == 1 else None


def parameters(word, counted):
	listed = [f"_ {argument(slot, counted)}: {PARAMETER_TYPES[slot.conversion]}" for slot in word.slots()]
	if word.plural and counted is None:
		listed.insert(0, f"_ {COUNT}: some BinaryInteger")
	return ", ".join(listed)


def member(word):
	name = swift_name(word.name)
	counted = count_slot(word)
	if word.plural:
		body = f"{COUNT} == 1 ? {literal(word.forms['one'], counted)} : {literal(word.forms['other'], counted)}"
	else:
		body = literal(word.forms[""], counted)
	if not word.slots() and not word.plural:
		return f"    static let {name} = {body}"
	return f"    static func {name}({parameters(word, counted)}) -> String {{ {body} }}"


def output_for(strings):
	parts = strings.stem.split("_")[1:]
	return OUTPUT_FOLDER / f"Words{''.join(part.capitalize() for part in parts)}.swift"


def render(words, strings=STRINGS):
	header = (
		f"// CONSTRAINT: tools/words/swift_words.py writes this file from androidApp/src/main/res/values/{strings.name},\n"
		f"// and repo_check fails when they differ. Change a word in {strings.name}, then rerun the script.\n"
	)
	members = "\n".join(member(word) for word in words)
	opener = "enum Words" if strings.name == STRINGS.name else "extension Words"
	return f"{header}\n{opener} {{\n{members}\n}}\n"


def outputs():
	return {output_for(strings): render(read_words(strings), strings) for strings in strings_files()}


def stale(rendered):
	return [path for path, text in rendered.items() if not path.exists() or path.read_text(encoding="utf-8") != text]


def main():
	rendered = outputs()
	if sys.argv[1:] == ["--check"]:
		differing = stale(rendered)
		for path in differing:
			print(f"{path.relative_to(ROOT)} differs from its strings file. Run python tools/words/swift_words.py.")
		return 1 if differing else 0
	for path, text in rendered.items():
		path.write_text(text, encoding="utf-8")
	return 0


if __name__ == "__main__":
	sys.exit(main())
