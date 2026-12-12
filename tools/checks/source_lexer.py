import re
from dataclasses import dataclass


@dataclass(frozen=True)
class Quote:
	close: str
	escapes: bool = True
	interpolates: bool = False
	opener: str = ""


@dataclass(frozen=True)
class Comment:
	start: int
	text: str


@dataclass(frozen=True)
class Lexed:
	comments: list
	code: str


class Unterminated(ValueError):
	def __init__(self, start):
		super().__init__(start)
		self.start = start


KOTLIN_QUOTES = (
	('"""', Quote('"""', escapes=False, interpolates=True)),
	('"', Quote('"', interpolates=True)),
	("'", Quote("'")),
	("`", Quote("`", escapes=False)),
)
RUBY_QUOTES = (
	('"', Quote('"', interpolates=True)),
	("'", Quote("'")),
	("`", Quote("`", interpolates=True)),
)
PAIRED = {"(": ")", "[": "]", "{": "}", "<": ">"}
RUBY_PERCENT = re.compile(r"%[qQwWiIrsx]?([^\w\s])")
RUBY_HEREDOC = re.compile(r"<<[~-]?([\"'`]?)([A-Z_][A-Z0-9_]*)\1")
RUBY_LITERAL_FOLLOWS = set("(,=[{|&!;:~?+-*<>\n")
RUBY_BLOCK_END = re.compile(r"^=end\b.*$", re.MULTILINE)


class Lexer:
	def __init__(self, text, language):
		self.text = text
		self.ruby = language == "ruby"
		self.quotes = RUBY_QUOTES if self.ruby else KOTLIN_QUOTES
		self.interpolation = "#{" if self.ruby else "${"
		self.comments = []
		self.spans = []
		self.heredocs = []

	def lex(self):
		self.code(0, nested=False)
		chars = list(self.text)
		for start, end in self.spans:
			for index in range(start, end):
				if chars[index] != "\n":
					chars[index] = " "
		return Lexed(self.comments, "".join(chars))

	def code(self, i, nested):
		text, depth = self.text, 0
		while i < len(text):
			if text[i] == "\n" and self.heredocs:
				i = self.heredoc_bodies(i)
				continue
			end = self.comment_end(i)
			if end is not None:
				self.comments.append(Comment(i, text[i:end]))
				self.spans.append((i, end))
				i = end
				continue
			opened = self.quote_at(i)
			if opened:
				length, quote = opened
				end = self.string(i + length, quote, i)
				self.spans.append((i, end))
				i = end
				continue
			heredoc = RUBY_HEREDOC.match(text, i) if self.ruby else None
			if heredoc:
				self.heredocs.append(heredoc.group(2))
				i = heredoc.end()
				continue
			if text[i] == "{":
				depth += 1
			elif text[i] == "}":
				if nested and depth == 0:
					return i + 1
				depth -= 1
			i += 1
		if nested:
			raise Unterminated(i)
		return i

	def string(self, i, quote, start):
		text, depth = self.text, 0
		while i < len(text):
			if quote.escapes and text[i] == "\\":
				i += 2
				continue
			if quote.interpolates and text.startswith(self.interpolation, i):
				i = self.code(i + 2, nested=True)
				continue
			if quote.opener and text.startswith(quote.opener, i):
				depth += 1
			elif text.startswith(quote.close, i):
				if depth == 0:
					end = i + len(quote.close)
					while quote.close == '"""' and text.startswith('"', end):
						end += 1
					return end
				depth -= 1
			i += 1
		raise Unterminated(start)

	def comment_end(self, i):
		text = self.text
		if self.ruby:
			if text.startswith("=begin", i) and (i == 0 or text[i - 1] == "\n"):
				found = RUBY_BLOCK_END.search(text, i)
				if not found:
					raise Unterminated(i)
				return found.end()
			return self.line_end(i) if text[i] == "#" else None
		if text.startswith("//", i):
			return self.line_end(i)
		if text.startswith("/*", i):
			return self.block_end(i)
		return None

	def line_end(self, i):
		end = self.text.find("\n", i)
		return len(self.text) if end < 0 else end

	def block_end(self, start):
		text, i, depth = self.text, start + 2, 1
		while i < len(text):
			if text.startswith("/*", i):
				depth, i = depth + 1, i + 2
			elif text.startswith("*/", i):
				depth, i = depth - 1, i + 2
				if depth == 0:
					return i
			else:
				i += 1
		raise Unterminated(start)

	def quote_at(self, i):
		for opener, quote in self.quotes:
			if self.text.startswith(opener, i):
				return len(opener), quote
		if not self.ruby or not self.literal_may_start(i):
			return None
		if self.text[i] == "/":
			return 1, Quote("/", interpolates=True)
		percent = RUBY_PERCENT.match(self.text, i)
		if percent:
			delimiter = percent.group(1)
			closer = PAIRED.get(delimiter, delimiter)
			opener = delimiter if delimiter in PAIRED else ""
			return percent.end() - i, Quote(closer, opener=opener)
		return None

	def literal_may_start(self, i):
		before = self.text[:i].rstrip(" \t")
		return not before or before[-1] in RUBY_LITERAL_FOLLOWS

	def heredoc_bodies(self, i):
		for name in self.heredocs:
			found = re.compile(rf"^[ \t]*{name}[ \t]*$", re.MULTILINE).search(self.text, i + 1)
			if not found:
				raise Unterminated(i)
			self.spans.append((i + 1, found.end()))
			i = found.end()
		self.heredocs = []
		return i


def lex(text, language):
	return Lexer(text, language).lex()
