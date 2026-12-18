import copy
import sys

from check import page_routes, problems

ARCH = {
	"modules": [{"id": "voice", "path": "shared/voice"}, {"id": "androidApp", "path": "androidApp"}],
	"ports": [{"name": "Speaker", "module": "voice"}],
	"classes": {"voice": [{"name": "Speaker"}, {"name": "OttoCall"}], "androidApp": [{"name": "AudioTrackSpeaker"}]},
	"backend": {"classes": [{"name": "GeminiRelay"}], "tables": [{"name": "installs"}]},
	"containers": [{"id": "android"}, {"id": "shared"}],
}
NOTES = {
	"system": {
		"boxes": [{"id": "phone", "link": "containers"}, {"id": "dongle", "link": "voice"}],
		"arrows": [{"from": "phone", "to": "dongle"}],
	},
	"containers": {
		"outside": ["dongle"],
		"boxes": [{"id": "android", "link": "androidApp"}, {"id": "shared", "link": "modules"}],
		"arrows": [{"from": "android", "to": "shared"}, {"from": "android", "to": "dongle"}],
	},
	"modules": {
		"voice": {"what": "The call, `OttoCall`.", "why": "One job each.", "talks": "Through `Speaker`."},
		"androidApp": {"what": "The app.", "why": "It wires `shared/voice`.", "talks": "Everything."},
	},
	"ports": {"Speaker": "Plays audio."},
	"classes": {"androidApp.AudioTrackSpeaker": "The Android `Speaker`. It never reads `GEMINI_API_KEY`."},
	"backend": {"GeminiRelay": "The relay."},
	"tables": {"installs": "One row per install."},
}
TEMPLATE = "const FIXED = { system: systemView, containers: containersView, modules: modulesView };\nconst ALIAS = { android: 'androidApp' };"
ROUTES = page_routes(TEMPLATE)


def changed(edit):
	notes = copy.deepcopy(NOTES)
	edit(notes)
	return problems(ARCH, notes, ROUTES)


def names(found, word):
	return any(f"`{word}`" in line for line in found)


def remove_port_note(notes):
	del notes["ports"]["Speaker"]


CASES = [
	("matching notes pass", problems(ARCH, NOTES, ROUTES), []),
	("the page routes come from the template", ROUTES, {"system", "containers", "modules", "android"}),
	("a note on a gone class fails", names(changed(lambda n: n["classes"].update({"voice.BleLink": "Gone."})), "voice.BleLink"), True),
	("a note on a gone port fails", names(changed(lambda n: n["ports"].update({"OldPort": "Gone."})), "OldPort"), True),
	("a port with no note fails", names(changed(remove_port_note), "Speaker"), True),
	("a module with no why fails", names(changed(lambda n: n["modules"]["voice"].update({"why": ""})), "voice"), True),
	("a note on a gone module fails", names(changed(lambda n: n["modules"].update({"gemini": {}})), "gemini"), True),
	("a note on a gone table fails", names(changed(lambda n: n["tables"].update({"turn_records": "Gone."})), "turn_records"), True),
	("a note on a gone backend class fails", names(changed(lambda n: n["backend"].update({"TurnRecord": "Gone."})), "TurnRecord"), True),
	("a box for a gone container fails", names(changed(lambda n: n["containers"]["boxes"].append({"id": "watch"})), "watch"), True),
	("a container with no box fails", names(changed(lambda n: n["containers"]["boxes"].pop()), "shared"), True),
	("an arrow to a missing box fails", names(changed(lambda n: n["system"]["arrows"].append({"from": "phone", "to": "gemini"})), "gemini"), True),
	("a link the page cannot show fails", names(changed(lambda n: n["system"]["boxes"].append({"id": "ci", "link": "trace"})), "trace"), True),
	("a ticked class the code lacks fails", names(changed(lambda n: n["ports"].update({"Speaker": "Wraps `NoAdapterCarTools`."})), "NoAdapterCarTools"), True),
	("a ticked module the code lacks fails", names(changed(lambda n: n["ports"].update({"Speaker": "Lives in `shared/cartools`."})), "shared/cartools"), True),
]


def main():
	failures = [name for name, got, want in CASES if got != want]
	for name in failures:
		print(f"FAIL: {name}")
	print(f"arch check self-test: {len(CASES) - len(failures)} passed, {len(failures)} failed")
	return 1 if failures else 0


if __name__ == "__main__":
	sys.exit(main())
