"""Read Android's strings files into the words and format slots that the app shows.

The rules follow aapt2: XML entities decode, and a backslash escapes the next character. A string
with edge spaces, a run of spaces, or a bare double quote stops the script, because aapt2 folds or
drops those. A format slot is
`%N$s`, `%N$d`, `%N$,d`, `%N$.1f`, or a bare `%s` or `%d`. Any other markup stops the script,
so a new kind of string gets a rule here before it reaches Swift.
"""

import re
import xml.etree.ElementTree as ET
from dataclasses import dataclass
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
VALUES = ROOT / "androidApp/src/main/res/values"
STRINGS = VALUES / "strings.xml"
ESCAPES = {"n": "\n", "t": "\t", "'": "'", '"': '"', "\\": "\\", "@": "@", "?": "?"}
SLOT = re.compile(r"%(?:(\d+)\$)?(,d|\.1f|[sd])")
QUANTITIES = ("one", "other")


@dataclass(frozen=True)
class Slot:
	index: int
	conversion: str


@dataclass(frozen=True)
class Word:
	name: str
	forms: dict

	@property
	def plural(self):
		return set(self.forms) == set(QUANTITIES)

	def slots(self):
		found = {}
		for pieces in self.forms.values():
			for piece in pieces:
				if isinstance(piece, Slot):
					found.setdefault(piece.index, piece)
		return [found[index] for index in sorted(found)]


def unescape(raw, name):
	if raw != raw.strip() or re.search(r"\s\s|(?<!\\)\"", raw):
		raise ValueError(f"{name}: edge spaces, runs of spaces, and bare quotes have no rule yet")
	out, i = [], 0
	while i < len(raw):
		if raw[i] != "\\":
			out.append(raw[i])
			i += 1
		elif raw[i + 1] == "u":
			out.append(chr(int(raw[i + 2 : i + 6], 16)))
			i += 6
		else:
			out.append(ESCAPES[raw[i + 1]])
			i += 2
	return "".join(out)


def pieces(text, name):
	parts, at, bare = [], 0, 0
	for found in SLOT.finditer(text):
		parts.append(text[at : found.start()])
		index = found.group(1)
		if index is None:
			bare += 1
		parts.append(Slot(int(index) if index else bare, found.group(2)))
		at = found.end()
	parts.append(text[at:])
	if any(isinstance(part, str) and "%" in part for part in parts):
		raise ValueError(f"{name}: a `%` that is not a format slot has no rule yet")
	return tuple(part for part in parts if part != "")


def element_text(element, name):
	if len(element):
		raise ValueError(f"{name}: markup inside a string has no rule yet")
	return pieces(unescape(element.text or "", name), name)


def strings_files():
	return [STRINGS, *sorted(VALUES.glob("strings_*.xml"))]


def read_all_words():
	return [word for path in strings_files() for word in read_words(path)]


def read_words(path):
	words = []
	for element in ET.parse(path).getroot():
		name = element.get("name")
		if element.tag == "string":
			words.append(Word(name, {"": element_text(element, name)}))
		elif element.tag == "plurals":
			forms = {item.get("quantity"): element_text(item, name) for item in element}
			if set(forms) != set(QUANTITIES):
				raise ValueError(f"{name}: plurals need exactly `one` and `other`")
			words.append(Word(name, forms))
		else:
			raise ValueError(f"{name}: <{element.tag}> has no rule yet")
	return words
