import re
import sys
from dataclasses import dataclass
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "checks"))

from kotlin_lexer import lex

KOTLIN_MODIFIERS = r"(?:(?:public|internal|private|protected|data|sealed|enum|value|abstract|open|annotation|inline|expect|actual|fun|inner|external)\s+)*"
KOTLIN_TYPE = re.compile(rf"^[ \t]*(?:@\w+(?:\([^)\n]*\))?\s+)*({KOTLIN_MODIFIERS})(class|interface|object|typealias)\s+([A-Za-z_]\w*)", re.M)
KOTLIN_FUN = re.compile(rf"^[ \t]*(@Composable\s+)?((?:@\w+\s+)*{KOTLIN_MODIFIERS}(?:suspend\s+|operator\s+|infix\s+|tailrec\s+)*)fun\s+(?:<[^>\n]*>\s*)?(?:[\w.<>?, *]+\.)?([A-Za-z_]\w*)\s*\(", re.M)
KOTLIN_VALUE = re.compile(rf"^[ \t]*({KOTLIN_MODIFIERS}(?:const\s+|lateinit\s+)*)(?:val|var)\s+(?:<[^>\n]*>\s*)?(?:[\w.<>?]+\.)?([A-Za-z_]\w*)", re.M)
KOTLIN_PACKAGE = re.compile(r"^\s*package\s+([\w.]+)", re.M)
KOTLIN_IMPORT = re.compile(r"^\s*import\s+([\w.]+(?:\.\*)?)(?:\s+as\s+\w+)?", re.M)
SWIFT_TYPE = re.compile(r"^((?:(?:public|private|fileprivate|internal|final|@MainActor|@Observable)\s+)*)(struct|enum|class|protocol|actor)\s+([A-Za-z_]\w*)", re.M)
SWIFT_IMPORT = re.compile(r"^\s*import\s+(\w+)", re.M)
WORD = re.compile(r"[A-Za-z_]\w*")
KEPT_MODIFIERS = ("data", "sealed", "enum", "value", "fun", "annotation")
VISIBILITIES = ("private", "internal", "fileprivate")
FILE_ONLY = ("private", "fileprivate")
CONSTRUCTOR_KEYWORD = re.compile(r"[ \t]*(?:@\w+\s*)*(?:(?:public|private|internal|protected)\s+)?constructor\s*")


@dataclass(frozen=True)
class Declaration:
	name: str
	kind: str
	line: int
	start: int
	visibility: str
	supertypes: tuple

	@property
	def hidden(self):
		return self.visibility in FILE_ONLY


@dataclass(frozen=True)
class CodeFile:
	path: str
	module: str
	source_set: str
	test: bool
	language: str
	package: str
	imports: tuple
	declarations: tuple
	functions: tuple
	words: frozenset
	code: str
	literals: tuple
	lines: int

	@property
	def stem(self):
		return Path(self.path).stem


def line_of(text, offset):
	return text.count("\n", 0, offset) + 1


def depth_map(code):
	depths, depth = [], 0
	for char in code:
		depths.append(depth)
		if char == "{":
			depth += 1
		elif char == "}":
			depth = max(0, depth - 1)
	return depths


def skip_balanced(code, i, opener, closer):
	if i >= len(code) or code[i] != opener:
		return i
	depth = 0
	while i < len(code):
		if code[i] == opener:
			depth += 1
		elif code[i] == closer:
			depth -= 1
			if depth == 0:
				return i + 1
		i += 1
	return i


def split_top(text):
	parts, depth, current = [], 0, ""
	for char in text:
		if char in "(<":
			depth += 1
		elif char in ")>":
			depth -= 1
		if char == "," and depth == 0:
			parts.append(current)
			current = ""
		else:
			current += char
	return parts + [current]


def simple_type(part):
	found = re.match(r"\s*([\w.]+)", part)
	return found.group(1).split(".")[-1] if found else None


def supertypes_after(code, i):
	i = skip_balanced(code, i, "<", ">")
	keyword = CONSTRUCTOR_KEYWORD.match(code, i)
	i = keyword.end() if keyword else i
	while i < len(code) and code[i] in " \t":
		i += 1
	i = skip_balanced(code, i, "(", ")")
	rest = code[i:]
	head = re.match(r"\s*:\s*", rest)
	if not head:
		return ()
	text, depth, j = "", 0, head.end()
	while j < len(rest):
		char = rest[j]
		depth += char in "(<"
		depth -= char in ")>"
		if depth == 0 and (char == "{" or (char == "\n" and not text.rstrip().endswith((",", ":")))):
			break
		text += char
		j += 1
	text = re.split(r"\bwhere\b", text)[0]
	return tuple(sorted({name for name in (simple_type(p) for p in split_top(text)) if name}))


def visibility(modifiers):
	return next((word for word in modifiers.split() if word in VISIBILITIES), "public")


def kotlin_kind(modifiers, keyword):
	words = [word for word in modifiers.split() if word in KEPT_MODIFIERS]
	return " ".join(words + [keyword])


def kotlin_declarations(code, depths):
	found = []
	for match in KOTLIN_TYPE.finditer(code):
		if depths[match.start(3)] != 0:
			continue
		modifiers = match.group(1)
		found.append(Declaration(
			match.group(3), kotlin_kind(modifiers, match.group(2)), line_of(code, match.start(3)), match.start(3),
			visibility(modifiers), supertypes_after(code, match.end(3)),
		))
	for match in KOTLIN_FUN.finditer(code):
		name = match.group(3)
		if match.group(1) and depths[match.start(3)] == 0 and name[0].isupper():
			found.append(Declaration(name, "composable", line_of(code, match.start(3)), match.start(3), visibility(match.group(2)), ()))
	return tuple(sorted(found, key=lambda d: d.start))


def kotlin_functions(code, depths):
	names = set()
	for pattern, name_group, modifier_group in ((KOTLIN_FUN, 3, 2), (KOTLIN_VALUE, 2, 1)):
		for match in pattern.finditer(code):
			if depths[match.start(name_group)] == 0 and "private" not in match.group(modifier_group).split():
				names.add(match.group(name_group))
	return tuple(sorted(names))


def lexed(text):
	result = lex(text)
	return result.code, tuple(literal.text for literal in result.literals)


def kotlin_file(path, module, source_set, text):
	code, literals = lexed(text)
	depths = depth_map(code)
	package = KOTLIN_PACKAGE.search(code)
	imports = tuple((m.group(1), line_of(code, m.start(1))) for m in KOTLIN_IMPORT.finditer(code))
	declarations = kotlin_declarations(code, depths)
	return CodeFile(
		path, module, source_set, "test" in source_set.lower(), "kotlin", package.group(1) if package else "",
		imports, declarations, kotlin_functions(code, depths), frozenset(WORD.findall(code)), code, literals,
		len(text.splitlines()),
	)


def swift_declarations(code, depths):
	found = []
	for match in SWIFT_TYPE.finditer(code):
		if depths[match.start(3)] != 0:
			continue
		found.append(Declaration(
			match.group(3), match.group(2), line_of(code, match.start(3)), match.start(3),
			visibility(match.group(1)), supertypes_after(code, match.end(3)),
		))
	return tuple(found)


def swift_file(path, module, text):
	code, literals = lexed(text)
	depths = depth_map(code)
	imports = tuple((m.group(1), line_of(code, m.start(1))) for m in SWIFT_IMPORT.finditer(code))
	return CodeFile(
		path, module, "main", False, "swift", "", imports, swift_declarations(code, depths), (),
		frozenset(WORD.findall(code)), code, literals, len(text.splitlines()),
	)
