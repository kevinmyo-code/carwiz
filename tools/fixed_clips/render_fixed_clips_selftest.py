"""Self-test for render_fixed_clips.py: no network, no key, a temporary folder.

    python tools/fixed_clips/render_fixed_clips_selftest.py
"""

from __future__ import annotations

import contextlib
import io
import json
import math
import shutil
import struct
import sys
import tempfile
from pathlib import Path

import clip_audio
import gemini_speech
import render_fixed_clips as render

FAKE_KEY = "fake-key-for-the-self-test"
RATE = 24_000


def tone(ms: int, silence_ms: int = 300) -> bytes:
    quiet = [0] * (RATE * silence_ms // 1000)
    loud = [int(8000 * math.sin(2 * math.pi * 440 * i / RATE)) for i in range(RATE * ms // 1000)]
    s = quiet + loud + quiet
    return struct.pack(f"<{len(s)}h", *s)


class Voice:
    def __init__(self, ms_by_try=None):
        self.calls = []
        self.styles = []
        self.ms_by_try = ms_by_try or {}

    def __call__(self, key, request, words, style):
        self.calls.append((key, words))
        self.styles.append((words, style))
        tries = sum(1 for _, w in self.calls if w == words)
        return tone(self.ms_by_try.get((words, tries), 60 * len(words))), {"candidatesTokenCount": 30, "promptTokenCount": 8}


def workspace() -> tuple[Path, Path, Path]:
    root = Path(tempfile.mkdtemp())
    folder = root / "fixed_clips"
    folder.mkdir()
    shutil.copy(render.CLIPS / "lines.json", folder / "lines.json")
    props = root / "local.properties"
    props.write_text(f"sdk.dir=/opt/android-sdk\nGEMINI_API_KEY={FAKE_KEY}\n", encoding="utf-8")
    return folder, props, root


def run(argv, folder, voice, styles_file=render.STYLES, approved=True) -> tuple[int, str]:
    out = io.StringIO()
    with contextlib.redirect_stdout(out), contextlib.redirect_stderr(out):
        try:
            code = render.main(argv + (["--confirm-spend"] if approved else []), folder=folder, speak=voice, styles_file=styles_file)
        except SystemExit as e:
            code = e.code
    return code, out.getvalue()


def manifest(folder: Path) -> dict:
    return json.loads((folder / "manifest.json").read_text(encoding="utf-8"))


def check_plan_follows_lines_json(fail):
    lines = json.loads((render.CLIPS / "lines.json").read_text(encoding="utf-8"))
    clips = render.plan(lines, styles())
    want = sum(lines["takes"][row["kind"]] for row in lines["lines"])
    if len(clips) != want:
        fail(f"plan has {len(clips)} clips, lines.json asks for {want}")
    if clips[0]["id"] != "pickup_hi_this_is_otto_0":
        fail(f"first id is {clips[0]['id']}")


def check_body_is_the_phones(fail):
    request = gemini_speech.load_request(render.REQUEST)
    body = gemini_speech.body(request, "Otto here.", "calm")
    part = body["contents"][0]["parts"][0]
    if part["text"] != "Otto here." or part["speechMetadata"]["style"] != "calm" or "{s" in json.dumps(body):
        fail(f"body does not carry the words and the style: {body}")
    if gemini_speech.voice(request) != body["generationConfig"]["speechConfig"]["voiceConfig"]["voice"]:
        fail("voice is not the body's")


def check_audio_refusals(fail):
    for event, name in [({"error": {"status": "PERMISSION_DENIED"}}, "error"), ({"promptFeedback": {"blockReason": "SAFETY"}}, "block")]:
        try:
            gemini_speech.audio_of(event, RATE)
            fail(f"{name} event gave audio")
        except gemini_speech.SpeechRefused:
            pass
    other = {"candidates": [{"content": {"parts": [{"inlineData": {"mimeType": "audio/L16;rate=16000", "data": "AAAA"}}]}}]}
    try:
        gemini_speech.audio_of(other, RATE)
        fail("16 kHz audio was taken")
    except ValueError:
        pass


def check_trim_and_wav(fail):
    pcm = clip_audio.trim(tone(500), RATE)
    took = clip_audio.ms(pcm, RATE)
    if not 500 <= took <= 500 + 2 * clip_audio.PAD_MS + 1:
        fail(f"trimmed tone lasts {took} ms")
    if clip_audio.wav_pcm(clip_audio.wav(pcm, RATE)) != pcm:
        fail("WAV round trip changed the samples")
    if clip_audio.trim(bytes(4800), RATE) != b"":
        fail("silence was not trimmed to nothing")


def check_key_is_read_and_never_printed(fail):
    folder, props, _ = workspace()
    voice = Voice()
    code, out = run(["--dry-run", "--properties", str(props)], folder, voice)
    if code != 0 or voice.calls or list(folder.glob("*.wav")) or (folder / "manifest.json").exists():
        fail(f"dry run made a request or wrote a file (exit {code})")
    if FAKE_KEY in out:
        fail("dry run printed the key")
    if out.index("estimate $") > out.index("key read"):
        fail("the estimate printed after the key was read")
    code, out = run(["--dry-run", "--properties", str(props.parent / "missing.properties")], folder, voice)
    if code != 2 or "no key" not in out:
        fail(f"a missing local.properties gave exit {code}")


def check_cap_stops_before_any_request(fail):
    folder, props, _ = workspace()
    voice = Voice()
    code, out = run(["--cap-usd", "0.00001", "--properties", str(props)], folder, voice)
    if code != 2 or voice.calls or "over the cap" not in out:
        fail(f"the cap did not stop the run first (exit {code}, {len(voice.calls)} requests)")


def check_no_request_without_the_spend_flag(fail):
    folder, props, _ = workspace()
    voice = Voice()
    code, out = run(["--properties", str(props)], folder, voice, approved=False)
    if code != 2 or voice.calls or "--confirm-spend" not in out:
        fail(f"a render without --confirm-spend was not refused first (exit {code}, {len(voice.calls)} requests)")
    code, out = run(["--dry-run", "--properties", str(props)], folder, voice, approved=False)
    if code != 0 or voice.calls:
        fail(f"a dry run asked for --confirm-spend (exit {code})")


def check_render_writes_clips_and_manifest(fail):
    folder, props, _ = workspace()
    voice = Voice({("Mm.", 1): 2000})
    code, out = run(["--properties", str(props)], folder, voice)
    clips = render.plan(json.loads((folder / "lines.json").read_text(encoding="utf-8")), styles())
    m = manifest(folder)
    if code != 0 or len(m["clips"]) != len(clips):
        fail(f"render exit {code}, manifest lists {len(m['clips'])} of {len(clips)}: {out}")
    if FAKE_KEY in out or any(key != FAKE_KEY for key, _ in voice.calls):
        fail("the key leaked or was not passed")
    if sum(1 for _, w in voice.calls if w == "Mm.") != sum(1 for c in clips if c["words"] == "Mm.") + 1:
        fail("a filler over its gate was not rendered again")
    request = gemini_speech.load_request(render.REQUEST)
    if (m["model"], m["voice"], m["rate"]) != (request["model"], gemini_speech.voice(request), RATE):
        fail(f"manifest voice is {m['model']} {m['voice']} {m['rate']}")
    first = m["clips"][0]
    if not 60 * len(first["words"]) <= first["ms"] <= 60 * len(first["words"]) + 2 * clip_audio.PAD_MS or len(first["sha256"]) != 64:
        fail(f"first manifest entry is {first}")
    voice.calls.clear()
    code, out = run(["--properties", str(props)], folder, voice)
    if code != 0 or voice.calls:
        fail(f"a second run rendered {len(voice.calls)} clips again")
    (folder / "stray.wav").write_bytes(b"x")
    run(["--manifest-only"], folder, voice)
    if (folder / "stray.wav").exists():
        fail("a WAV no line names was kept")


def check_a_failed_clip_fails_the_run(fail):
    folder, props, _ = workspace()
    voice = Voice({("Mm.", t): 5000 for t in range(1, 20)})
    code, out = run(["--properties", str(props)], folder, voice)
    if code != 1 or "filler_mm_0" not in out.splitlines()[-1]:
        fail(f"a clip that never fits gave exit {code}")


def styles() -> dict:
    return json.loads(render.STYLES.read_text(encoding="utf-8"))


def check_each_clip_is_rendered_in_its_kinds_style(fail):
    folder, props, _ = workspace()
    voice = Voice()
    run(["--properties", str(props)], folder, voice)
    lines = json.loads((folder / "lines.json").read_text(encoding="utf-8"))
    kind_of = {row["words"]: row["kind"] for row in lines["lines"]}
    wrong = [(w, s) for w, s in voice.styles if s != styles()[lines["tones"][kind_of[w]]]]
    if wrong or not voice.styles:
        fail(f"clips asked for another style than their kind's tone: {wrong}")
    unrecorded = [c["id"] for c in manifest(folder)["clips"] if c.get("style") != styles()[lines["tones"][c["kind"]]]]
    if unrecorded:
        fail(f"the manifest does not record the style of {unrecorded}")


def check_a_style_change_marks_only_its_clips_stale(fail):
    folder, props, root = workspace()
    voice = Voice()
    run(["--properties", str(props)], folder, voice)
    voice.calls.clear()
    code, out = run(["--properties", str(props)], folder, voice)
    if code != 0 or voice.calls:
        fail(f"an unchanged style rendered {len(voice.calls)} clips again")
    changed = root / "tone-styles.json"
    changed.write_text(json.dumps({**styles(), "Sorry": "softer"}), encoding="utf-8")
    run(["--manifest-only"], folder, voice, styles_file=changed)
    if any(c.get("style") == "softer" for c in manifest(folder)["clips"]):
        fail("--manifest-only recorded a style the clips on disk were not rendered in")
    code, out = run(["--properties", str(props)], folder, voice, styles_file=changed)
    lines = json.loads((folder / "lines.json").read_text(encoding="utf-8"))
    sorry = sorted({row["words"] for row in lines["lines"] if lines["tones"][row["kind"]] == "Sorry"})
    if code != 0 or sorted(w for _, w in voice.calls) != sorry or "stale" not in out:
        fail(f"a Sorry style change rendered {sorted(w for _, w in voice.calls)}, not {sorry} (exit {code})")
    m = manifest(folder)
    m["clips"] = [{k: v for k, v in c.items() if k != "style"} for c in m["clips"]]
    (folder / "manifest.json").write_text(json.dumps(m), encoding="utf-8")
    voice.calls.clear()
    run(["--properties", str(props)], folder, voice, styles_file=changed)
    if len(voice.calls) != len(m["clips"]):
        fail(f"clips rendered with no style: {len(voice.calls)} of {len(m['clips'])} rendered again")


def main() -> int:
    failures = []
    checks = [check_plan_follows_lines_json, check_body_is_the_phones, check_audio_refusals, check_trim_and_wav,
              check_key_is_read_and_never_printed, check_cap_stops_before_any_request, check_no_request_without_the_spend_flag,
              check_render_writes_clips_and_manifest, check_a_failed_clip_fails_the_run,
              check_each_clip_is_rendered_in_its_kinds_style, check_a_style_change_marks_only_its_clips_stale]
    for check in checks:
        check(lambda message, name=check.__name__: failures.append(f"{name}: {message}"))
    for failure in failures:
        print(f"FAIL: {failure}")
    print(f"render_fixed_clips self-test: {len(checks)} checks, {len(failures)} failed")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
