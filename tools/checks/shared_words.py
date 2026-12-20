import sys
from pathlib import Path

STRINGS = "androidApp/src/main/res/values/strings.xml"
WORDS_TOOLS = Path(__file__).resolve().parents[1] / "words"
NOT_WORDS = "tools/words/not_words.tsv"


def check_shared_words(files, fail):
	if STRINGS not in files:
		return
	sys.path.insert(0, str(WORDS_TOOLS))
	from android_strings import ROOT, read_words
	from hand_copies import find_copies
	from swift_words import OUTPUT, render

	try:
		words = read_words()
	except ValueError as error:
		fail(STRINGS, 0, f"{error}. Give it a rule in tools/words/android_strings.py.")
		return
	if OUTPUT.read_text(encoding="utf-8") != render(words):
		fail(OUTPUT.relative_to(ROOT).as_posix(), 0, "differs from strings.xml. Run `python tools/words/swift_words.py`.")
	try:
		copies = list(find_copies(words))
	except ValueError as error:
		fail(NOT_WORDS, 0, str(error))
		return
	for path, line, _literal, matches in copies:
		names = ", ".join(sorted({f"`{word.name}`" for word, _, _ in matches}))
		fail(path, line, f"copies the strings.xml word {names}. Read it from `Words`, or list the place in {NOT_WORDS} and say why it is not a word.")
