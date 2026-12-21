"""Check that no audio recording or device log is tracked, because the repository is public."""

import re

RECORDING = re.compile(
	r"\.(wav|mp3|m4a|aac|ogg|oga|opus|flac|amr|3gp|pcm|webm|log|hprof)$"
	r"|(^|/)(logcat|bugreport|tombstone)([._-][^/]*)?\.(txt|zip|gz)$",
	re.IGNORECASE,
)
RECORDINGS_ALLOWED = {
	"androidApp/src/main/assets/fixed_clips/": "Otto's own lines in his Cartesia voice, rendered by `tools/fixed_clips/render_fixed_clips.py`.",
	"androidApp/src/test/resources/turn/": "Smart Turn test goldens, ported from LEGION in #72. Synthetic, made by LEGION's tools/turn/make_turn_golden.py from sine harmonics and noise. No recorded voice.",
	"site/sound/": "The website's sample call. Otto in his Cartesia voice, and the driver re-voiced in a Cartesia voice. No person's voice.",
}


def check_recordings(files, fail):
	advice = (
		"is an audio recording or a device log, and the repository is public. Untrack it, "
		"or list a folder of synthetic clips in RECORDINGS_ALLOWED with where they come from."
	)
	for path in files:
		if RECORDING.search(path) and not path.startswith(tuple(RECORDINGS_ALLOWED)):
			fail(path, 0, advice)
