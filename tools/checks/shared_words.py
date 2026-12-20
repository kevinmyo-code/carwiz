import sys
from pathlib import Path

STRINGS = "androidApp/src/main/res/values/strings.xml"
WORDS_TOOLS = Path(__file__).resolve().parents[1] / "words"


def check_shared_words(files, fail):
	if STRINGS not in files:
		return
	sys.path.insert(0, str(WORDS_TOOLS))
	from android_strings import ROOT, read_words
	from swift_words import OUTPUT, render

	try:
		words = read_words()
	except ValueError as error:
		fail(STRINGS, 0, f"{error}. Give it a rule in tools/words/android_strings.py.")
		return
	if OUTPUT.read_text(encoding="utf-8") != render(words):
		fail(OUTPUT.relative_to(ROOT).as_posix(), 0, "differs from strings.xml. Run `python tools/words/swift_words.py`.")
