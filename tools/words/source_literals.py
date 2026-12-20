"""Find the string literals in Swift and Kotlin source, with each interpolation as a hole.

A literal is a tuple of pieces: plain text, with escapes decoded, and `Hole`s that hold the source
of an interpolated expression. Literals nested inside an interpolation are found too.
"""

import re
from dataclasses import dataclass

SWIFT_ESCAPES = {"n": "\n", "t": "\t", "r": "\r", "0": "\0", '"': '"', "'": "'", "\\": "\\"}
KOTLIN_ESCAPES = {"n": "\n", "t": "\t", "r": "\r", "b": "\b", '"': '"', "'": "'", "\\": "\\", "$": "$"}
KOTLIN_NAME = re.compile(r"[A-Za-z_]\w*")


@dataclass(frozen=True)
class Hole:
	source: str


@dataclass(frozen=True)
class Literal:
	start: int
	end: int
	pieces: tuple


class Reader:
	def __init__(self, text, swift):
		self.text = text
		self.swift = swift
		self.literals = []

	def code(self, i, close=None):
		text, depth = self.text, 0
		while i < len(text):
			if text.startswith("//", i):
				i = text.find("\n", i)
				i = len(text) if i < 0 else i
			elif text.startswith("/*", i):
				i = text.index("*/", i) + 2
			elif text[i] == '"':
				i = self.string(i)
			elif not self.swift and text[i] == "'":
				i = text.index("'", i + 2 if text[i + 1] == "\\" else i + 1) + 1
			elif close and text[i] == close and depth == 0:
				return i
			else:
				if text[i] in "({":
					depth += 1
				elif text[i] in ")}":
					depth -= 1
				i += 1
		if close:
			raise ValueError(f"unclosed interpolation at {i}")
		return i

	def string(self, start):
		text = self.text
		triple = text.startswith('"""', start)
		i = start + (3 if triple else 1)
		pieces, chunk = [], []
		while True:
			if triple and text.startswith('"""', i):
				end = i + 3
				break
			if not triple and text[i] == '"':
				end = i + 1
				break
			if not triple and text[i] == "\n":
				raise ValueError(f"newline in a string at {start}")
			hole = self.hole(i)
			if hole:
				pieces.append("".join(chunk))
				chunk = []
				pieces.append(Hole(text[hole[0] : hole[1]]))
				i = hole[2]
			elif text[i] == "\\" and not (triple and not self.swift):
				i = self.escape(i, chunk)
			else:
				chunk.append(text[i])
				i += 1
		pieces.append("".join(chunk))
		self.literals.append(Literal(start, end, tuple(p for p in pieces if p != "")))
		return end

	def hole(self, i):
		text = self.text
		if self.swift and text.startswith("\\(", i):
			close = self.code(i + 2, ")")
			return i + 2, close, close + 1
		if not self.swift and text.startswith("${", i):
			close = self.code(i + 2, "}")
			return i + 2, close, close + 1
		if not self.swift and text[i] == "$":
			name = KOTLIN_NAME.match(text, i + 1)
			if name:
				return name.start(), name.end(), name.end()
		return None

	def escape(self, i, chunk):
		text = self.text
		key = text[i + 1]
		if self.swift and text.startswith("\\u{", i):
			close = text.index("}", i)
			chunk.append(chr(int(text[i + 3 : close], 16)))
			return close + 1
		if not self.swift and key == "u":
			chunk.append(chr(int(text[i + 2 : i + 6], 16)))
			return i + 6
		chunk.append((SWIFT_ESCAPES if self.swift else KOTLIN_ESCAPES)[key])
		return i + 2


def read_literals(text, swift):
	reader = Reader(text, swift)
	reader.code(0)
	return sorted(reader.literals, key=lambda literal: literal.start)
