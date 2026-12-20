#!/usr/bin/env python3
"""Write iosApp/Otto/Words.swift from Android's strings.xml, so both apps show the same words.

	python tools/words/swift_words.py          write the file
	python tools/words/swift_words.py --check  exit 1 when the file differs from strings.xml

Each string becomes a static member of the `Words` enum, named in lower camel case: `garage_title` is
`Words.garageTitle`. A string with format slots becomes a function that takes one argument per
slot, in slot order. A plural takes its count as the argument in its one integer slot, or as a
first argument when it has none, and picks `one` for a count of 1, as Android does in English.
Safe to rerun.
"""

import sys

from android_strings import ROOT, Slot, read_words

OUTPUT = ROOT / "iosApp/Otto/Words.swift"
HEADER = (
	"// CONSTRAINT: tools/words/swift_words.py writes this file from androidApp/src/main/res/values/strings.xml,\n"
	"// and repo_check fails when they differ. Change a word in strings.xml, then rerun the script.\n"
)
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


def render(words):
	members = "\n".join(member(word) for word in words)
	return f"{HEADER}\nenum Words {{\n{members}\n}}\n"


def main():
	text = render(read_words())
	if sys.argv[1:] == ["--check"]:
		if OUTPUT.read_text(encoding="utf-8") != text:
			print(f"{OUTPUT.relative_to(ROOT)} differs from strings.xml. Run python tools/words/swift_words.py.")
			return 1
		return 0
	OUTPUT.write_text(text, encoding="utf-8")
	return 0


if __name__ == "__main__":
	sys.exit(main())
