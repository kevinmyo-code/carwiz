#!/usr/bin/env python3
"""Run `tools/checks/repo_check.py` on a scratch repository and compare the failures it lists.

	python tools/checks/repo_check_selftest.py

The scratch repository holds files on both sides of each rule.
The Ruby cases need `ruby` on PATH, as `repo_check.py` does.
Each case is (path, text or bytes, the failure locations that `repo_check.py` must list for it).
The MISSING files are tracked, then deleted before the check runs.
A second scratch repository runs the check with no `ruby` on PATH.
"""

import os
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

CHECKS = Path(__file__).resolve().parent
SIM_COVERAGE = CHECKS.parents[1] / "tools" / "sims" / "coverage.py"
SCRIPTS = (
	"repo_check.py", "source_reading.py", "kotlin_lexer.py", "third_person.py", "ruby_source.rb",
	"agent_models.py", "recordings.py", "master_base.py", "paid_runners.py", "shared_words.py", "claude_costs.py",
	"vendor_names.py",
)

OBD = "shared/obd/src/commonMain/kotlin/app/otto/obd"
MODEL = "shared/model/src/commonMain/kotlin/app/otto/model"
BEDROCK = "shared/bedrock/src/commonMain/kotlin/app/otto/bedrock"
VOICE = "shared/voice/src/commonMain/kotlin/app/otto/voice"

CASES = [
	("site/index.html", "<p>Hi</p>\n<p>His voice comes from Cartesia.</p>\n", {"site/index.html:2"}),
	("site/README.md", "Otto speaks in his Cartesia voice.\n", set()),
	("docs/play/whats-new/2026-12-24-looks.txt", "Deeper looks come from Claude.\n", {"docs/play/whats-new/2026-12-24-looks.txt:1"}),
	("docs/play/store-listing.md", "Kevin approved the Anthropic line.\n\n> Words go to an AI service.\n", set()),
	("docs/app-store/store-listing.md", "> Words go to Anthropic.\n", {"docs/app-store/store-listing.md:1"}),
	("tools/bench/unasked.py", 'KEY = "GEMINI_API_KEY"\nif __name__ == "__main__":\n    run()\n', {"tools/bench/unasked.py"}),
	("tools/bench/asked.py", 'KEY = "GEMINI_API_KEY"\nspend_approval.require(ap, args)\nif __name__ == "__main__":\n    run()\n', set()),
	("tools/bench/unasked_selftest.py", 'KEY = "GEMINI_API_KEY"\nif __name__ == "__main__":\n    run()\n', set()),
	("tools/bench/unasked_bedrock.py", 'KEY = "AWS_BEARER_TOKEN_BEDROCK"\nif __name__ == "__main__":\n    run()\n', {"tools/bench/unasked_bedrock.py"}),
	("tools/bench/unasked_gradle.py", 'FLAG = "-Potto.confirmSpend"\nif __name__ == "__main__":\n    run()\n', {"tools/bench/unasked_gradle.py"}),
	(
		"infra/uncounted.yaml",
		"- arn:aws:bedrock:*::foundation-model/anthropic.claude-haiku-4-5-20251001-v1:0\n"
		"- arn:aws:bedrock:*::foundation-model/anthropic.claude-opus-5-5\n"
		"- Amazon Bedrock\n"
		"- Claude Opus 5.5 (Amazon Bedrock Edition)\n",
		{"infra/uncounted.yaml:1"},
	),
	(
		"infra/counted.yaml",
		"- arn:aws:bedrock:*::foundation-model/anthropic.claude-haiku-4-5-20251001-v1:0\n"
		"- arn:aws:bedrock:*::foundation-model/anthropic.claude-sonnet-5\n"
		"- Claude Haiku 4.5 (Amazon Bedrock Edition)\n"
		"- Claude Sonnet 5 (Amazon Bedrock Edition)\n",
		set(),
	),
	(f"{OBD}/OverCap.kt", "\n" * 801, {f"{OBD}/OverCap.kt"}),
	(f"{MODEL}/AtCap.kt", "\n" * 800, set()),
	("tools/OverCap.py", "\n" * 900, {"tools/OverCap.py"}),
	("backend/app/models/over_cap.rb", "\n" * 801, {"backend/app/models/over_cap.rb"}),
	("backend/config/leak.rb", "\nKEY = \"AKIA" + "A" * 16 + "\"\n", {"backend/config/leak.rb:2"}),
	(".claude/agents/vendored.py", "\n" * 900, set()),
	("shared/obd/dtc/codes.csv", "\n" * 900, set()),
	(f"{MODEL}/Leak.kt", "package app.otto.model\nimport app.otto.obd.Car\n", {f"{MODEL}/Leak.kt:2"}),
	(f"{MODEL}/App.kt", "import app.otto.MainActivity\n", {f"{MODEL}/App.kt:1"}),
	(
		f"{OBD}/Platform.kt",
		"import android.bluetooth.BluetoothGatt\n"
		"import androidx.core.content.ContextCompat\n"
		"import com.google.genai.Client\n"
		"import app.otto.model.Vin\n"
		"import kotlinx.coroutines.flow.Flow\n",
		{f"{OBD}/Platform.kt:1", f"{OBD}/Platform.kt:2", f"{OBD}/Platform.kt:3"},
	),
	("shared/obd/src/androidMain/kotlin/app/otto/obd/Gatt.kt", "import android.bluetooth.BluetoothGatt\n", set()),
	(
		"shared/voice/src/commonMain/kotlin/app/otto/voice/Tools.kt",
		"import app.otto.model.Vin\nimport app.otto.voice.Turn\nimport app.otto.obd.Car\n",
		{"shared/voice/src/commonMain/kotlin/app/otto/voice/Tools.kt:3"},
	),
	(
		"shared/voice/src/commonMain/kotlin/app/otto/voice/Vendor.kt",
		"package app.otto.voice\nimport app.otto.bedrock.ConverseRequest\n",
		{"shared/voice/src/commonMain/kotlin/app/otto/voice/Vendor.kt:2"},
	),
	(
		"shared/ios/src/iosMain/kotlin/app/otto/ios/Phone.kt",
		"package app.otto.ios\nimport app.otto.cartesia.CartesiaSockets\nimport app.otto.voice.AudioMode\nimport app.otto.bedrock.ConverseRequest\n",
		{"shared/ios/src/iosMain/kotlin/app/otto/ios/Phone.kt:4"},
	),
	(
		"shared/cartools/src/commonMain/kotlin/app/otto/cartools/Glue.kt",
		"package app.otto.cartools\nimport app.otto.garage.Garage\nimport app.otto.obd.DtcCode\nimport app.otto.voice.CarTools\nimport app.otto.bedrock.ConverseRequest\n",
		{"shared/cartools/src/commonMain/kotlin/app/otto/cartools/Glue.kt:5"},
	),
	(
		"shared/ios/src/iosMain/kotlin/app/otto/ios/Car.kt",
		"package app.otto.ios\nimport app.otto.cartools.GarageCarTools\nimport app.otto.garage.CarWatch\nimport app.otto.obd.ByteLink\n",
		set(),
	),
	(
		"shared/anthropic/src/commonMain/kotlin/app/otto/anthropic/Ask.kt",
		"package app.otto.anthropic\nimport app.otto.model.Units\nimport app.otto.voice.ModelLink\nimport app.otto.bedrock.ConverseRequest\n",
		{"shared/anthropic/src/commonMain/kotlin/app/otto/anthropic/Ask.kt:4"},
	),
	(
		"shared/graph/src/commonMain/kotlin/app/otto/graph/Vendors.kt",
		"package app.otto.graph\nimport app.otto.anthropic.AnthropicLanguageModel\nimport app.otto.bedrock.BedrockLanguageModel\n",
		set(),
	),
	("shared/bedrock/src/commonTest/kotlin/app/otto/bedrock/AskTest.kt", "package app.otto.bedrock\nimport app.otto.voicetest.askedAbout\n", set()),
	(f"{BEDROCK}/Ask.kt", "package app.otto.bedrock\nimport app.otto.voicetest.askedAbout\n", {f"{BEDROCK}/Ask.kt:2"}),
	("shared/voice/src/commonMain/kotlin/app/otto/voice/demo/Demo.kt", "package app.otto.voice.demo\n", set()),
	(f"{BEDROCK}/Misplaced.kt", "package app.otto.voice.bedrock\n", {f"{BEDROCK}/Misplaced.kt:1"}),
	(
		f"{OBD}/Commented.kt",
		"package app.otto.obd\n"
		"// a line comment\n"
		"val x = 1 // a trailing comment\n"
		"/* a block /* nested */ comment */\n"
		"/** KDoc */\n"
		"// CONSTRAINT:\n",
		{f"{OBD}/Commented.kt:{line}" for line in (2, 3, 4, 5, 6)},
	),
	(
		f"{OBD}/Strings.kt",
		"package app.otto.obd\n"
		'val url = "https://example.com/a/*b*/"\n'
		"val quote = '\"'\n"
		'val after = "// still a string"\n'
		'val raw = """// raw ${"/* nested */"} text""""\n'
		'val template = "${mapOf("//" to 1)["//"]}"\n'
		"fun `reads a // b`() = Unit\n"
		"// CONSTRAINT: the ELM327 echoes each command before its reply.\n",
		set(),
	),
	(
		f"{OBD}/Unreasoned.kt",
		"/* CONSTRAINT: */\n/** CONSTRAINT: */\n// CONSTRAINT: //\nval x = 1 // CONSTRAINT: `ByteLink` echoes each command.\n",
		{f"{OBD}/Unreasoned.kt:{line}" for line in (1, 2, 3)},
	),
	(f"{OBD}/Unterminated.kt", 'val open = "never closed\n', {f"{OBD}/Unterminated.kt:1"}),
	("scripts/build.main.kts", '#!/usr/bin/env kotlin\nprintln("ok")\n', set()),
	(
		"backend/app/models/commented.rb",
		"x = 1\n"
		"# a line comment\n"
		"y = 2 # a trailing comment\n"
		"=begin\n"
		"a block comment\n"
		"=end\n"
		"# frozen_string_literal: true\n",
		{f"backend/app/models/commented.rb:{line}" for line in (2, 3, 4, 7)},
	),
	(
		"backend/app/models/strings.rb",
		"#!/usr/bin/env ruby\n"
		"# encoding: utf-8\n"
		"# frozen_string_literal: true\n"
		'URL = "https://example.com/#fragment"\n'
		'NAME = "#{URL} # not a comment"\n'
		"PLAIN = '# not a comment'\n"
		"WORDS = %w[# not a comment]\n"
		'BODY = %({"vin": "#{NAME}"})\n'
		"PATTERN = %r{\\A/v1/#\\z}\n"
		"MATCH = /#{NAME}#/\n"
		"TEXT = <<~EOS\n"
		"  # not a comment\n"
		"EOS\n"
		'get "up" => "rails/health#show"\n'
		"# CONSTRAINT: Puma reads this file before the app boots.\n",
		set(),
	),
	(
		"backend/app/models/literals.rb",
		"x.split /#/\n"
		"if /#/ =~ x then 1 end\n"
		"y = 1 unless /#/ =~ x\n"
		"if a then 1\n"
		"elsif /#/.match?(x) then 2\n"
		"end\n"
		"a and /#/ =~ x\n"
		"z = (not /#/ =~ x)\n"
		"def first(x) = (return /#/)\n"
		"case x\n"
		"when /\\A#\\d/ then 1\n"
		'when /"/ then 1\n'
		"end\n"
		"w = (y rescue /#/)\n"
		"puts %w[a #b]\n"
		"q = <<~sql\n"
		"  # not a comment\n"
		"sql\n"
		"arr = []\n"
		"FOO = 1\n"
		"arr <<FOO\n"
		"b = 1\n"
		"Bar = 2\n"
		"b <<Bar\n"
		"v = a / b # a comment after a division\n",
		{"backend/app/models/literals.rb:25"},
	),
	(
		"backend/app/models/placement.rb",
		"x = 1 # frozen_string_literal: true\n"
		"#!/usr/bin/env ruby\n"
		"# CONSTRAINT:\n"
		"=begin CONSTRAINT: Puma reads this block.\n"
		"=end\n"
		"# encoding: utf-8\n"
		"# TODO: refactor\n"
		"x = 2 # shareable_constant_value: literal\n",
		{f"backend/app/models/placement.rb:{line}" for line in (1, 2, 3, 6, 7, 8)},
	),
	(
		"backend/app/models/unreasoned.rb",
		"# CONSTRAINT: #\nX = 1 # CONSTRAINT: \"Puma\" reads this file first.\n",
		{"backend/app/models/unreasoned.rb:1"},
	),
	("backend/app/models/chain.rb", "X = " + " + ".join(["1"] * 20000) + "\n", {"backend/app/models/chain.rb"}),
	("backend/app/models/invalid_value.rb", "# frozen_string_literal: maybe\nX = 1\n", {"backend/app/models/invalid_value.rb:1"}),
	("backend/app/models/emacs_frozen.rb", "# -*- frozen_string_literal: true -*-\nX = 1\n", set()),
	("backend/app/models/emacs_coding.rb", "# -*- coding: utf-8 -*-\n# Warn-Indent: true\nX = 1\n", set()),
	("backend/app/models/spaced_encoding.rb", "# encoding : utf-8\nX = 1\n", set()),
	("backend/app/models/binary_encoding.rb", "# encoding: binary\nX = 1\n", set()),
	("backend/app/models/shebang_encoding.rb", "#!/usr/bin/env ruby\n# coding: utf-8\nX = 1\n", set()),
	("backend/app/models/coding_equals.rb", "# coding=utf-8\nX = 1\n", {"backend/app/models/coding_equals.rb:1"}),
	("backend/app/models/shareable.rb", "X = 1\n# shareable_constant_value: literal\nY = []\n", set()),
	("backend/app/models/spaced_shebang.rb", " #!/usr/bin/env ruby\nX = 1\n", {"backend/app/models/spaced_shebang.rb:1"}),
	("backend/app/models/latin1.rb", b"X = 1\n# caf\xe9\n", {"backend/app/models/latin1.rb:2"}),
	(f"{MODEL}/Latin1.kt", b"val x = 1\n// caf\xe9\n", {f"{MODEL}/Latin1.kt"}),
	("backend/app/models/unparseable.rb", "x = 1\ndef (\n", {"backend/app/models/unparseable.rb:2"}),
	("backend/app/models/unclosed.rb", 'x = 1\ny = "never closed\n', {"backend/app/models/unclosed.rb:2"}),
	("backend/db/schema.rb", "# This file is auto-generated.\nActiveRecord::Schema.define do\nend\n", set()),
	(".claude/agents/Vendored.kt", "// a vendored comment\n", set()),
	(f"{MODEL}/CarManager.kt", "package app.otto.model\nclass CarManager\n", {f"{MODEL}/CarManager.kt", f"{MODEL}/CarManager.kt:2"}),
	(
		f"{MODEL}/Text.kt",
		"object StringUtils\ninterface ScanHelper\nfun interface ParseUtil\n",
		{f"{MODEL}/Text.kt:1", f"{MODEL}/Text.kt:2", f"{MODEL}/Text.kt:3"},
	),
	(
		"backend/app/models/token_util.rb",
		"class Auth::RefreshHelper\nend\n",
		{"backend/app/models/token_util.rb", "backend/app/models/token_util.rb:1"},
	),
	(
		f"{MODEL}/Utilization.kt",
		'class Utilization\nval label = "class FooManager"\nval type = OrtSession::class\nsessionUtil.load()\n',
		set(),
	),
	("androidApp/src/main/kotlin/app/otto/voice/onnx/OnnxSession.kt", "fun onnxSession() = Unit\n", set()),
	("backend/test/test_helper.rb", 'require "rails/test_help"\n', set()),
	("backend/app/models/test_helper.rb", "X = 1\n", {"backend/app/models/test_helper.rb"}),
	(f"{MODEL}/OnnxSession.kt", "class Onnx\n", {f"{MODEL}/OnnxSession.kt"}),
	(
		f"{MODEL}/Quoted.kt",
		"class `SessionX`\nfun `a class SessionY test`() = Unit\nval s = \"class SessionZ\"\n",
		{f"{MODEL}/Quoted.kt:1"},
	),
	(
		"backend/app/models/sessionless.rb",
		"class Sessionless\n  class << self\n  end\nend\nself.class\nSessionHelper.call\nmodule Managerial\nend\n",
		set(),
	),
	(
		f"{MODEL}/Plurals.kt",
		"class Sessions\nobject Managers\ninterface Helpers\nclass Managerial\n",
		{f"{MODEL}/Plurals.kt:{line}" for line in (1, 2, 3)},
	),
	(
		f"{MODEL}/Numbered.kt",
		"class Session2\nobject Util2\ninterface Manager1\nclass Helper3\nclass Http2Client\n",
		{f"{MODEL}/Numbered.kt:{line}" for line in (1, 2, 3, 4)},
	),
	(f"{MODEL}/Session2.kt", "class Two\n", {f"{MODEL}/Session2.kt"}),
	("backend/app/models/numbered.rb", "class Session2\nend\n", {"backend/app/models/numbered.rb:1"}),
	(
		"backend/app/controllers/sessions_controller.rb",
		"class SessionsController\nend\nmodule Helpers\nend\nclass Managers\nend\n",
		{"backend/app/controllers/sessions_controller.rb"}
		| {f"backend/app/controllers/sessions_controller.rb:{line}" for line in (1, 3, 5)},
	),
	(
		f"{VOICE}/SpokenLine.kt",
		"package app.otto.voice\n"
		'const val LINE = "Otto can check that for you."\n'
		'const val FINE = "I can check that for you."\n'
		'val asked = "Ask Otto about ${car}."\n'
		'val raw = """Otto reads the car."""\n'
		'val named = "see ${OttoBrief.LINE} and OttoTool"\n'
		"val quote = 'O'\n"
		"fun `Otto speaks`() = Unit\n",
		{f"{VOICE}/SpokenLine.kt:{line}" for line in (2, 4, 5)},
	),
	(
		f"{VOICE}/LiveReport.kt",
		"package app.otto.voice\n"
		"fun stateLine(state: Int): String = when (state) {\n"
		'    0 -> "Live data is still starting."\n'
		'    1 -> "Otto cannot read live data from this car."\n'
		'    else -> "Live data is on."\n'
		"}\n",
		{f"{VOICE}/LiveReport.kt:4"},
	),
	(
		f"{VOICE}/BriefSections.kt",
		"package app.otto.voice\n"
		'const val WHO = "You are Otto, a mechanic the user calls."\n'
		'const val TWICE = "You are Otto, and Otto knows cars."\n',
		{f"{VOICE}/BriefSections.kt:3"},
	),
	(f"{VOICE}/SpokenGreetings.kt", 'val lines = listOf("Hey, this is Otto.", "Otto here.", "Hey, it\'s Otto.")\n', set()),
	(f"{VOICE}/demo/Greeting.kt", 'val hi = "Hi, this is Otto."\n', {f"{VOICE}/demo/Greeting.kt:1"}),
	("shared/voice/src/commonTest/kotlin/app/otto/voice/LineTest.kt", 'val line = "Otto can check that."\n', set()),
	("androidApp/src/main/kotlin/app/otto/ui/Words.kt", 'val title = "Otto"\n', set()),
	(
		".claude/rules/pstack-models.md",
		"# Never fable.\n"
		"feature, refactoring: opus high\n"
		"arena runners: opus high, fable high, inherit-parent\n"
		"swarm workers: Haiku high\n"
		"review: sonnet high, auto\n",
		{".claude/rules/pstack-models.md:3", ".claude/rules/pstack-models.md:4"},
	),
	("docs/call.WAV", b"RIFF", {"docs/call.WAV"}),
	("androidApp/src/test/resources/voice/kevin.m4a", b"ftyp", {"androidApp/src/test/resources/voice/kevin.m4a"}),
	("tools/logcat-2026-12-14.txt", "I/otto: started\n", {"tools/logcat-2026-12-14.txt"}),
	("tools/device.log", "otto started\n", {"tools/device.log"}),
	("androidApp/src/main/assets/fixed_clips/filler_mm_0.wav", b"RIFF", set()),
	("androidApp/src/main/kotlin/app/otto/ui/LogcatReader.kt", "class LogcatReader\n", set()),
	("tools/sims/coverage.py", SIM_COVERAGE.read_text(encoding="utf-8"), set()),
	("tools/sims/features.json", '{"features": {"read_codes": "", "photos": "", "feedback": ""}}', {"tools/sims/features.json"}),
	("tools/sims/journeys/one.json", '{"turns": [{"expect": {"covers": ["read_codes"]}}, {"expect": {"covers": ["photos", "wizardry"]}}]}', set()),
]
SIM_COVERAGE_FAILURES = {
	"tools/sims/features.json: feature feedback has no journey",
	"tools/sims/features.json: journey one covers wizardry, which tools/sims/features.json lacks",
}


MISSING = ("backend/app/models/gone.rb", f"{MODEL}/Gone.kt")
WITHOUT_RUBY = [("backend/app/models/plain.rb", "X = 1\n", {"tools/checks/ruby_source.rb"})]
PULL_REQUEST_REFS = ("GITHUB_BASE_REF", "GITHUB_HEAD_REF")
INTO_MASTER = [
	("claude/7-fix", {"master"}),
	("dev", set()),
]


def write_case(root, path, text):
	target = root / path
	target.parent.mkdir(parents=True, exist_ok=True)
	if isinstance(text, bytes):
		target.write_bytes(text)
	else:
		target.write_text(text, encoding="utf-8")


def run_check(root, cases, missing=(), env=None):
	for path, text, _ in cases:
		write_case(root, path, text)
	for path in missing:
		write_case(root, path, "X = 1\n")
	checks = root / "tools" / "checks"
	checks.mkdir(parents=True, exist_ok=True)
	for script in SCRIPTS:
		shutil.copy(CHECKS / script, checks / script)
	subprocess.run(["git", "init", "-q"], cwd=root, check=True)
	subprocess.run(["git", "add", "."], cwd=root, check=True)
	for path in missing:
		(root / path).unlink()
	return subprocess.run(
		[sys.executable, str(checks / "repo_check.py")], cwd=root, capture_output=True, text=True, env=env
	)


def path_without_ruby(shim):
	kept = [folder for folder in os.environ["PATH"].split(os.pathsep) if not shutil.which("ruby", path=folder)]
	if shutil.which("git", path=os.pathsep.join(kept)) is None:
		shim.mkdir()
		os.symlink(shutil.which("git"), shim / "git")
		kept.insert(0, str(shim))
	return os.pathsep.join(kept)


def without_pull_request_refs():
	return {key: value for key, value in os.environ.items() if key not in PULL_REQUEST_REFS}


def into_master(scratch, head):
	env = {**without_pull_request_refs(), "GITHUB_BASE_REF": "master", "GITHUB_HEAD_REF": head}
	return run_check(scratch / f"into_master_{head.replace('/', '_')}", [("README.md", "# x\n", set())], env=env)


def mismatches(result, cases, missing=()):
	listed = [line.strip() for line in result.stdout.splitlines()[1:]]
	locations = {line.split(": ", 1)[0] for line in listed}
	expected = set(missing).union(*(found for _, _, found in cases))
	found = [f"exit code {result.returncode}, expected 1"] if result.returncode != 1 else []
	found += [f"`{location}` was not listed" for location in sorted(expected - locations)]
	found += [f"`{location}` was listed but should pass" for location in sorted(locations - expected)]
	return found, listed


def main():
	with tempfile.TemporaryDirectory() as scratch:
		scratch = Path(scratch)
		result = run_check(scratch / "repo", CASES, MISSING, env=without_pull_request_refs())
		env = {**without_pull_request_refs(), "PATH": path_without_ruby(scratch / "shim")}
		without_ruby = run_check(scratch / "without_ruby", WITHOUT_RUBY, env=env)
		master_runs = [(head, expected, into_master(scratch, head)) for head, expected in INTO_MASTER]
	failures, listed = mismatches(result, CASES, MISSING)
	if not any(line.startswith(f"{OBD}/OverCap.kt: 801 lines") for line in listed):
		failures.append("the over-cap Kotlin file was not listed with its 801 lines")
	failures += [f"sim coverage did not list `{wanted}`" for wanted in sorted(SIM_COVERAGE_FAILURES) if not any(line.startswith(wanted) for line in listed)]
	failures += [f"without ruby: {line}" for line in mismatches(without_ruby, WITHOUT_RUBY)[0]]
	for head, expected, run in master_runs:
		listed_locations = {line.strip().split(": ", 1)[0] for line in run.stdout.splitlines()[1:]}
		if listed_locations != expected or run.returncode != (1 if expected else 0):
			failures.append(f"pull request from `{head}` into master: listed {sorted(listed_locations)}, expected {sorted(expected)}")
	if failures:
		print(f"repo_check_selftest: {len(failures)} failure(s)")
		for line in failures:
			print("  " + line)
		print(result.stdout + without_ruby.stdout)
		return 1
	print(f"repo_check_selftest: ok, {len(CASES) + len(MISSING) + len(WITHOUT_RUBY) + len(INTO_MASTER)} cases")
	return 0


if __name__ == "__main__":
	sys.exit(main())
