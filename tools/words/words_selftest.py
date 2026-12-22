"""Self-test for the shared words: strings.xml in, Swift out, and the finder of hand copies.

	python tools/words/words_selftest.py
"""

import sys
import tempfile
from pathlib import Path

import hand_copies
from android_strings import read_words
from source_literals import Hole, read_literals
from swift_words import output_for, render

STRINGS = """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="ottos_take">Otto\\'s take</string>
    <string name="sound_and_noise">Sound &amp; noise</string>
    <string name="take_confirm">Check the %2$s fix cleared %1$s.</string>
    <string name="engine_liters">%1$.1f L</string>
    <string name="odometer_reading">%1$,d %2$s</string>
    <string name="default">Default</string>
    <plurals name="health_codes">
        <item quantity="one">%1$d active code</item>
        <item quantity="other">%1$d active codes</item>
    </plurals>
    <plurals name="take_unexplained">
        <item quantity="one">%1$s is on.</item>
        <item quantity="other">%1$s are on.</item>
    </plurals>
</resources>
"""

SWIFT = """enum Shown {
    static let take = "Otto's take"
    static let kinds = ["Default": 1]
    static func confirm(_ codes: String, _ fix: String) -> String { "Check the \\(fix) fix cleared \\(codes)." }
    static func codes(_ n: Int) -> String { n == 1 ? "1 active code" : "\\(n) active codes" }
    static let other = "\\(a ? "Default" : "x")"
}
"""

EXPECTED_SWIFT = [
	'    static let ottosTake = "Otto\'s take"',
	'    static let soundAndNoise = "Sound & noise"',
	'    static func takeConfirm(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "Check the \\(a2) fix cleared \\(a1)." }',
	'    static func engineLiters(_ a1: Double) -> String { "\\(String(format: "%.1f", a1)) L" }',
	'    static func odometerReading(_ a1: some BinaryInteger, _ a2: some CustomStringConvertible) -> String { "\\(a1.formatted()) \\(a2)" }',
	'    static let `default` = "Default"',
	'    static func healthCodes(_ count: some BinaryInteger) -> String { count == 1 ? "\\(count) active code" : "\\(count) active codes" }',
	'    static func takeUnexplained(_ count: some BinaryInteger, _ a1: some CustomStringConvertible) -> String { count == 1 ? "\\(a1) is on." : "\\(a1) are on." }',
]


def main():
	failures = []

	def check(name, ok):
		if not ok:
			failures.append(name)

	with tempfile.TemporaryDirectory() as folder:
		strings = Path(folder) / "strings.xml"
		strings.write_text(STRINGS, encoding="utf-8")
		words = read_words(strings)

		lines = render(words).splitlines()
		for expected in EXPECTED_SWIFT:
			check(f"writes {expected.split('(')[0].split('=')[0].strip()}", expected in lines)

		feature = Path(folder) / "strings_health_history.xml"
		check("names a feature's file after its strings file", output_for(feature).name == "WordsHealthHistory.swift")
		check("the main file declares the enum", "enum Words {" in lines)
		check("a feature's file extends the enum", "extension Words {" in render(words, feature).splitlines())

		literals = read_literals(SWIFT, swift=True)
		check("reads a nested literal inside an interpolation", any(l.pieces == ("Default",) for l in literals))
		check("reads an interpolation as a hole", any(Hole("fix") in l.pieces for l in literals))

		forms = hand_copies.index_forms(words)
		found = [l for l in literals if forms.get(hand_copies.shape(l.pieces))]
		texts = sorted(hand_copies.shown(l.pieces) for l in found)
		check("finds a plain copy, a format copy, and both plural forms", {"Otto's take", "Check the \\(fix) fix cleared \\(codes).", "1 active code", "\\(n) active codes"} <= set(texts))
		keys = [l for l in found if hand_copies.is_key(SWIFT, l)]
		check("a dictionary key is not a copy", [hand_copies.shown(l.pieces) for l in keys] == ["Default"])

		for bad, name in (("<string name=\"x\">50%% off</string>", "a %% escape"), ("<string name=\"x\"><b>Bold</b></string>", "markup"), ("<string name=\"x\">two  spaces</string>", "a run of spaces")):
			strings.write_text(f"<resources>{bad}</resources>", encoding="utf-8")
			try:
				read_words(strings)
				check(f"{name} stops the script", False)
			except ValueError:
				pass

	for name in failures:
		print(f"FAIL: {name}")
	print("words selftest: " + ("ok" if not failures else f"{len(failures)} failed"))
	return 1 if failures else 0


if __name__ == "__main__":
	sys.exit(main())
