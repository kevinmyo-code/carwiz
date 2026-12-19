"""Check that no string Otto speaks or hands to the model names him in the third person.

The first-person rule is in `docs/product-brief.md`, "How Otto sounds". The scan reads every string literal
in `shared/voice/src/commonMain`, where Otto's spoken lines, his instructions, and his tool answers are built.
"""

import re

from kotlin_lexer import Unterminated, lex

SPOKEN_SOURCE = "shared/voice/src/commonMain/"
STRING_OPENERS = {'"', '"""'}
NAME_ALONE = re.compile(r"\bOtto\b")
VOICE = SPOKEN_SOURCE + "kotlin/app/otto/voice/"
GREETING = "A greeting introduces him by name, which the first-person rule allows."
THIRD_PERSON_ALLOWED = {
	VOICE + "BriefSections.kt": {
		"You are Otto,": "The instructions tell the model who it is. The model reads this line and never says it.",
	},
	VOICE + "SpokenGreetings.kt": {"this is Otto": GREETING, "Otto here": GREETING, "Otto speaking": GREETING, "I'm Otto": GREETING},
	VOICE + "ExpectedWords.kt": {"Otto": "Speech-to-text listens for his name when the user says it. He never says this word."},
}


def names_him(path, text):
	for phrase in THIRD_PERSON_ALLOWED.get(path, {}):
		text = text.replace(phrase, "")
	return bool(NAME_ALONE.search(text))


def third_person_lines(path, text):
	lines = set()
	for literal in lex(text).literals:
		if literal.opener in STRING_OPENERS and names_him(path, literal.text):
			lines.add(text.count("\n", 0, literal.start) + 1)
	return sorted(lines)


def check_third_person(root, files, fail):
	advice = "names Otto in the third person. Say I or me, or list a phrase that is not speech in THIRD_PERSON_ALLOWED."
	for path in files:
		if not (path.startswith(SPOKEN_SOURCE) and path.endswith(".kt")):
			continue
		try:
			text = (root / path).read_text(encoding="utf-8")
			found = third_person_lines(path, text)
		except (UnicodeDecodeError, OSError, Unterminated):
			continue
		for line in found:
			fail(path, line, advice)
