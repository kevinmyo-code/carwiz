from dataclasses import dataclass


@dataclass(frozen=True)
class Quote:
	close: str
	escapes: bool = True
	interpolates: bool = False


@dataclass(frozen=True)
class Comment:
	start: int
	text: str


@dataclass(frozen=True)
class Literal:
	start: int
	text: str
	opener: str


@dataclass(frozen=True)
class Lexed:
	comments: list
	code: str
	literals: list


class Unterminated(ValueError):
	def __init__(self, start):
		super().__init__(start)
		self.start = start


QUOTES = (
	('"""', Quote('"""', escapes=False, interpolates=True)),
	('"', Quote('"', interpolates=True)),
	("'", Quote("'")),
	("`", Quote("`", escapes=False)),
)
INTERPOLATION = "${"


class Lexer:
	def __init__(self, text):
		self.text = text
		self.comments = []
		self.literals = []
		self.spans = []

	def lex(self):
		self.code(0, nested=False)
		chars = list(self.text)
		for start, end in self.spans:
			for index in range(start, end):
				if chars[index] != "\n":
					chars[index] = " "
		return Lexed(self.comments, "".join(chars), self.literals)

	def code(self, i, nested):
		text, depth = self.text, 0
		while i < len(text):
			end = self.comment_end(i)
			if end is not None:
				self.comments.append(Comment(i, text[i:end]))
				self.spans.append((i, end))
				i = end
				continue
			opened = self.quote_at(i)
			if opened:
				opener, quote = opened
				start = i + len(opener)
				end = self.string(start, quote, i)
				self.spans.append((start, end - len(quote.close)))
				self.literals.append(Literal(start, text[start : end - len(quote.close)], opener))
				i = end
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
		text = self.text
		while i < len(text):
			if quote.escapes and text[i] == "\\":
				i += 2
				continue
			if quote.interpolates and text.startswith(INTERPOLATION, i):
				i = self.code(i + 2, nested=True)
				continue
			if text.startswith(quote.close, i):
				end = i + len(quote.close)
				while quote.close == '"""' and text.startswith('"', end):
					end += 1
				return end
			i += 1
		raise Unterminated(start)

	def comment_end(self, i):
		if self.text.startswith("//", i):
			end = self.text.find("\n", i)
			return len(self.text) if end < 0 else end
		if self.text.startswith("/*", i):
			return self.block_end(i)
		return None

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
		for opener, quote in QUOTES:
			if self.text.startswith(opener, i):
				return opener, quote
		return None


def lex(text):
	return Lexer(text).lex()
