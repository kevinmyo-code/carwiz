"""Self-test for render_fixed_clips.py: no network, no key, a temporary folder.

    python tools/fixed_clips/render_fixed_clips_selftest.py
"""

from __future__ import annotations

import contextlib
import io
import json
import math
import re
import shutil
import struct
import sys
import tempfile
from pathlib import Path

import clip_audio
import render_fixed_clips as render
import sonic_speech

sys.path.insert(0, str(render.REPO / "iosApp" / "scripts"))
import check_bundled_clips

FAKE_KEY = "fake-cartesia-key-for-the-self-test"
RATE = 24_000


SO = {"kind": "QuestionAck", "words": "So,", "leads_into": "probably not."}
SO_SENTENCE = "So, probably not."
PAUSE = bytes(2 * RATE * 150 // 1000)


def tone(ms: int, silence_ms: int = 300, hz: int = 440) -> bytes:
    quiet = [0] * (RATE * silence_ms // 1000)
    loud = [int(8000 * math.sin(2 * math.pi * hz * i / RATE)) for i in range(RATE * ms // 1000)]
    s = quiet + loud + quiet
    return struct.pack(f"<{len(s)}h", *s)


class Voice:
    """A fake Sonic: a tone as long as the words, or as ms_by_try says for a line's nth try. Each line has its own pitch,
    because write_manifest knows a clip by its bytes. A sentence with leads_into pauses after its opening words, except on
    the tries in runs_on, which are one tone."""

    def __init__(self, ms_by_try=None, runs_on=()):
        self.calls = []
        self.runs_on = runs_on
        self.ms_by_try = ms_by_try or {}
        self.pitches = {}

    def __call__(self, key, version, request):
        self.calls.append((key, version, request))
        words = request["transcript"]
        tries = sum(1 for _, _, r in self.calls if r["transcript"] == words)
        hz = self.pitches.setdefault(words, 300 + 5 * len(self.pitches))
        if words in OPENINGS and tries not in self.runs_on:
            opening = OPENINGS[words]
            return tone(60 * len(opening), hz=hz) + PAUSE + tone(60 * (len(words) - len(opening)), hz=hz)
        return tone(self.ms_by_try.get((words, tries), 60 * len(words)), hz=hz)

    def words(self) -> list[str]:
        return [r["transcript"] for _, _, r in self.calls]


def opening_words() -> dict[str, str]:
    lines = json.loads((render.CLIPS / "lines.json").read_text(encoding="utf-8"))
    return {render.transcript(row): row["words"] for row in lines["lines"] if "leads_into" in row}


OPENINGS = opening_words()


def workspace() -> tuple[Path, Path]:
    root = Path(tempfile.mkdtemp())
    folder = root / "fixed_clips"
    folder.mkdir()
    shutil.copy(render.CLIPS / "lines.json", folder / "lines.json")
    props = root / "local.properties"
    props.write_text(f"sdk.dir=/opt/android-sdk\nCARTESIA_API_KEY={FAKE_KEY}\n", encoding="utf-8")
    return folder, props


def workspace_for_so_alone() -> tuple[Path, Path]:
    folder, props = workspace()
    lines = json.loads((folder / "lines.json").read_text(encoding="utf-8"))
    lines["lines"] = [SO]
    lines["takes"]["QuestionAck"] = 1
    (folder / "lines.json").write_text(json.dumps(lines), encoding="utf-8")
    return folder, props


def run(argv, folder, voice, approved=True, environ=None, sources=sonic_speech.CARTESIA) -> tuple[int, str]:
    def sonic(key):
        return render.sonic_voice(key, folder, sources, speak=voice, environ=environ or {}, encode=fake_m4a)
    out = io.StringIO()
    with contextlib.redirect_stdout(out), contextlib.redirect_stderr(out):
        try:
            code = render.main(argv + (["--confirm-spend"] if approved else []), clip_voice=sonic)
        except SystemExit as e:
            code = e.code
    return code, out.getvalue()


def manifest(folder: Path) -> dict:
    return json.loads((folder / "manifest.json").read_text(encoding="utf-8"))


def tones() -> dict:
    return sonic_speech.tone_settings(sonic_speech.CARTESIA / "SonicVoice.kt")


def styles() -> dict:
    return {t: sonic_speech.style(setting) for t, setting in tones().items()}


def check_plan_follows_lines_json(fail):
    lines = json.loads((render.CLIPS / "lines.json").read_text(encoding="utf-8"))
    clips = render.plan(lines, styles())
    want = sum(lines["takes"][row["kind"]] for row in lines["lines"])
    if len(clips) != want:
        fail(f"plan has {len(clips)} clips, lines.json asks for {want}")
    if clips[0]["id"] != "pickup_hey_it_s_otto_0":
        fail(f"first id is {clips[0]['id']}")


def fake_m4a(pcm: bytes, rate: int) -> bytes:
    return b"fake-m4a" + clip_audio.shave_priming(pcm, rate)


def check_trim(fail):
    pcm = clip_audio.trim(tone(500), RATE)
    took = clip_audio.ms(pcm, RATE)
    if not 500 <= took <= 500 + 2 * clip_audio.PAD_MS + 1:
        fail(f"trimmed tone lasts {took} ms")
    if clip_audio.trim(bytes(4800), RATE) != b"":
        fail("silence was not trimmed to nothing")


def check_priming_is_cut_from_the_silence_and_never_from_the_voice(fail):
    pcm = clip_audio.trim(tone(500), RATE)
    shaved = clip_audio.samples(clip_audio.shave_priming(pcm, RATE))
    if len(pcm) // 2 - len(shaved) != clip_audio.FFMPEG_AAC_PRIMING_SAMPLES:
        fail(f"a clip with a full lead-in lost {len(pcm) // 2 - len(shaved)} samples, not the priming")
    if shaved[0] != 0:
        fail("the shaved clip does not fade in")
    late_start = clip_audio.samples(clip_audio.shave_priming(clip_audio.trim(tone(500, silence_ms=20), RATE), RATE))
    first_loud = next(i for i, v in enumerate(late_start) if abs(v) > clip_audio.SILENCE_LEVEL)
    if first_loud < RATE * clip_audio.FADE_MS // 1000 - 1:
        fail(f"a clip with a short lead-in was cut into its voice: first loud sample at {first_loud}")
    try:
        clip_audio.shave_priming(bytes(4800), RATE)
        fail("a silent clip was encoded")
    except ValueError:
        pass


def check_the_encoder_is_asked_for_aac_and_a_bad_round_trip_fails(fail):
    command = clip_audio.aac_command("in.pcm", "out.m4a", RATE)
    if command[:2] != ["ffmpeg", "-v"] or ["-c:a", "aac"] != command[command.index("-c:a"):command.index("-c:a") + 2] or command[-1] != "out.m4a":
        fail(f"the encode command is {command}")
    if "+bitexact" not in command:
        fail("the encode is not bit-exact, so a re-encode would change every sha256")

    class Ran:
        def __init__(self, stdout=b""):
            self.stdout = stdout

    def short_decode(args, check, capture_output=False):
        if args[-1].endswith(".m4a"):
            Path(args[-1]).write_bytes(b"m4a")
        return Ran(bytes(10))
    try:
        clip_audio.m4a(clip_audio.trim(tone(500), RATE), RATE, run=short_decode)
        fail("an M4A that decodes to almost nothing was kept")
    except ValueError:
        pass


def check_key_is_read_and_never_printed(fail):
    folder, props = workspace()
    voice = Voice()
    code, out = run(["--dry-run", "--properties", str(props)], folder, voice)
    if code != 0 or voice.calls or list(folder.glob("*.m4a")) or (folder / "manifest.json").exists():
        fail(f"dry run made a request or wrote a file (exit {code})")
    if FAKE_KEY in out:
        fail("dry run printed the key")
    if out.index("estimate $") > out.index("key read"):
        fail("the estimate printed after the key was read")
    code, out = run(["--dry-run", "--properties", str(props.parent / "missing.properties")], folder, voice)
    if code != 2 or "no key" not in out:
        fail(f"a missing local.properties gave exit {code}")


def check_cap_stops_before_any_request(fail):
    folder, props = workspace()
    voice = Voice()
    code, out = run(["--cap-usd", "0.00001", "--properties", str(props)], folder, voice)
    if code != 2 or voice.calls or "over the cap" not in out:
        fail(f"the cap did not stop the run first (exit {code}, {len(voice.calls)} requests)")


def check_no_request_without_the_spend_flag(fail):
    folder, props = workspace()
    voice = Voice()
    code, out = run(["--properties", str(props)], folder, voice, approved=False)
    if code != 2 or voice.calls or "--confirm-spend" not in out:
        fail(f"a render without --confirm-spend was not refused first (exit {code}, {len(voice.calls)} requests)")
    code, out = run(["--dry-run", "--properties", str(props)], folder, voice, approved=False)
    if code != 0 or voice.calls:
        fail(f"a dry run asked for --confirm-spend (exit {code})")


def check_render_writes_clips_and_manifest(fail):
    folder, props = workspace()
    voice = Voice({("Mm.", 1): 2000})
    code, out = run(["--properties", str(props)], folder, voice)
    clips = render.plan(json.loads((folder / "lines.json").read_text(encoding="utf-8")), styles())
    m = manifest(folder)
    if code != 0 or len(m["clips"]) != len(clips):
        fail(f"render exit {code}, manifest lists {len(m['clips'])} of {len(clips)}: {out}")
    if FAKE_KEY in out or any(key != FAKE_KEY for key, _, _ in voice.calls):
        fail("the key leaked or was not passed")
    if voice.words().count("Mm.") != sum(1 for c in clips if c["words"] == "Mm.") + 1:
        fail("a quick sound over its gate was not rendered again")
    first = m["clips"][0]
    if not 60 * len(first["words"]) <= first["ms"] <= 60 * len(first["words"]) + 2 * clip_audio.PAD_MS or len(first["sha256"]) != 64:
        fail(f"first manifest entry is {first}")
    voice.calls.clear()
    code, out = run(["--properties", str(props)], folder, voice)
    if code != 0 or voice.calls:
        fail(f"a second run rendered {len(voice.calls)} clips again")
    (folder / "stray.m4a").write_bytes(b"x")
    run(["--manifest-only"], folder, voice)
    if (folder / "stray.m4a").exists():
        fail("a clip file no line names was kept")


def check_a_failed_clip_fails_the_run(fail):
    folder, props = workspace()
    voice = Voice({("Mm.", t): 5000 for t in range(1, 20)})
    code, out = run(["--properties", str(props)], folder, voice)
    if code != 1 or "ack_mm_0" not in out.splitlines()[-1]:
        fail(f"a clip that never fits gave exit {code}")


def check_an_opening_is_cut_at_its_pause(fail):
    first, rest = tone(300), tone(700, silence_ms=0)
    kept = clip_audio.opening(first + rest, RATE)
    took = clip_audio.ms(clip_audio.trim(kept, RATE), RATE) if kept else 0
    if not 300 <= took <= 300 + 2 * clip_audio.PAD_MS + 1:
        fail(f"a 300 ms opening was kept as {took} ms")
    stop = bytes(2 * RATE * 40 // 1000)
    for name, pcm in {"silence": bytes(48000), "one sound": tone(500), "a 40 ms stop": tone(300, silence_ms=0) + stop + rest,
                      "a pause near the end": tone(700, silence_ms=0) + PAUSE + tone(100, silence_ms=0)}.items():
        if clip_audio.opening(pcm, RATE) is not None:
            fail(f"{name} was read as a pause after an opening")


def check_a_word_that_leads_into_a_sentence_keeps_only_the_word(fail):
    folder, props = workspace_for_so_alone()
    voice = Voice()
    code, out = run(["--properties", str(props)], folder, voice)
    entry = manifest(folder)["clips"][0]
    if code != 0 or voice.words() != [SO_SENTENCE]:
        fail(f"exit {code}, the transcripts sent were {voice.words()}")
    if (entry["id"], entry["words"]) != ("question_ack_so_0", "So,"):
        fail(f"the clip is {entry['id']} with the words {entry['words']!r}")
    if set(entry) != {"id", "kind", "words", "take", "style", "file", "ms", "sha256"}:
        fail(f"the manifest entry has the fields {sorted(entry)}")
    if not 180 <= entry["ms"] <= 180 + 2 * clip_audio.PAD_MS + 1:
        fail(f"the clip lasts {entry['ms']} ms, not the 180 ms of its first word")
    before = {f.name: f.read_bytes() for f in folder.iterdir()}
    voice.calls.clear()
    for argv in (["--properties", str(props)], ["--manifest-only"]):
        code, out = run(argv, folder, voice)
        if code != 0 or voice.calls or before != {f.name: f.read_bytes() for f in folder.iterdir()}:
            fail(f"{argv[0]} changed a rendered clip (exit {code}, {len(voice.calls)} requests)")


def check_a_sentence_with_no_pause_is_tried_again(fail):
    folder, props = workspace_for_so_alone()
    voice = Voice(runs_on={1})
    code, out = run(["--properties", str(props)], folder, voice)
    if code != 0 or len(voice.calls) != 2 or 'try 1 has no pause after "So,"' not in out:
        fail(f"a sentence with no pause gave exit {code} after {len(voice.calls)} requests: {out}")
    folder, props = workspace_for_so_alone()
    voice = Voice(runs_on=range(1, 20))
    code, out = run(["--properties", str(props)], folder, voice)
    if code != 1 or len(voice.calls) != render.MAX_TRIES or "question_ack_so_0" not in out.splitlines()[-1] or list(folder.glob("*.m4a")):
        fail(f"a sentence that never pauses gave exit {code} after {len(voice.calls)} requests: {out}")


def check_the_cost_counts_the_whole_sentence(fail):
    folder, props = workspace_for_so_alone()
    each = sonic_speech.usd(SO_SENTENCE)
    code, out = run(["--properties", str(props)], folder, Voice(runs_on={1, 2}))
    if f"estimate ${each:.4f}, worst case with every retry ${render.MAX_TRIES * each:.4f}" not in out:
        fail(f"the estimate does not count the whole sentence: {out}")
    if f"spent about ${3 * each:.4f}" not in out:
        fail(f"three tries of the whole sentence were not counted: {out}")


def check_a_style_change_marks_only_its_clips_stale(fail):
    folder, props = workspace()
    voice = Voice()
    run(["--properties", str(props)], folder, voice)
    voice.calls.clear()
    code, out = run(["--properties", str(props)], folder, voice)
    if code != 0 or voice.calls:
        fail(f"an unchanged style rendered {len(voice.calls)} clips again")
    lines = json.loads((folder / "lines.json").read_text(encoding="utf-8"))
    m = manifest(folder)
    softer = sonic_speech.style({"speed": 0.9})
    for c in m["clips"]:
        if lines["tones"][c["kind"]] == "Sorry":
            c["style"] = softer
    (folder / "manifest.json").write_text(json.dumps(m), encoding="utf-8")
    code, out = run(["--properties", str(props)], folder, voice)
    sorry = sorted(row["words"] for row in lines["lines"] for _ in range(lines["takes"][row["kind"]]) if lines["tones"][row["kind"]] == "Sorry")
    if code != 0 or sorted(voice.words()) != sorry or "stale" not in out:
        fail(f"a Sorry style change rendered {sorted(voice.words())}, not {sorry} (exit {code})")
    m = manifest(folder)
    m["clips"] = [{k: v for k, v in c.items() if k != "style"} for c in m["clips"]]
    (folder / "manifest.json").write_text(json.dumps(m), encoding="utf-8")
    run(["--manifest-only"], folder, voice)
    if any(c.get("style") for c in manifest(folder)["clips"]):
        fail("--manifest-only recorded a style the clips on disk were not rendered in")
    voice.calls.clear()
    run(["--properties", str(props)], folder, voice)
    if len(voice.calls) != len(m["clips"]):
        fail(f"clips rendered with no style: {len(voice.calls)} of {len(m['clips'])} rendered again")


def check_sonic_settings_are_read_from_the_kotlin_table(fail):
    table = Path(tempfile.mkdtemp()) / "SonicVoice.kt"
    table.write_text(
        "private const val PACE = 1.25\n\nenum class SonicVoice(val tone: Tone, val emotion: String?, val speed: Double, val opensWith: String = \"\") {\n"
        "    Advisor(Tone.Advisor, null, PACE),\n    Sorry(Tone.Sorry, \"apologetic\", PACE),\n    Slower(Tone.Slower, null, 1.0),\n"
        "    Laughing(Tone.Laughing, \"happy\", PACE, \"[laughter] \"),\n    ;\n"
        "    companion object {\n        const val VOICE = \"voice-id\"\n    }\n}\n", encoding="utf-8")
    want = {"Advisor": {"speed": 1.25}, "Sorry": {"emotion": "apologetic", "speed": 1.25}, "Slower": {"speed": 1.0},
            "Laughing": {"emotion": "happy", "speed": 1.25}}
    if sonic_speech.tone_settings(table) != want or sonic_speech.constant(table, "VOICE") != "voice-id":
        fail(f"the table read as {sonic_speech.tone_settings(table)}")
    lines = json.loads((render.CLIPS / "lines.json").read_text(encoding="utf-8"))
    missing = set(lines["tones"].values()) - set(tones())
    if missing:
        fail(f"SonicVoice.kt has no setting for the tones {sorted(missing)}")
    known = {"Advisor", "Concerned", "Steady", "Relaxed", "Glad", "Laughing", "Guessing", "Sorry", "Slower"}
    if set(tones()) != known:
        fail(f"SonicVoice.kt read as the tones {sorted(tones())}")


def check_a_tone_row_that_cannot_be_read_fails(fail):
    table = Path(tempfile.mkdtemp()) / "SonicVoice.kt"
    for row in ("Glad(Tone.Glad, HAPPY, 1.0),", "Glad(\n        Tone.Glad, null, 1.0),", "Glad(Tone.Glad, null, 1.0, 2.0),"):
        table.write_text(f"enum class SonicVoice {{\n    Slower(Tone.Slower, null, 1.0),\n    {row}\n    ;\n}}\n", encoding="utf-8")
        try:
            fail(f"a row it cannot read was left out: {sonic_speech.tone_settings(table)}")
        except ValueError as unread:
            if "Glad" not in str(unread):
                fail(f"the failure does not name the tone: {unread}")


def check_the_environments_key_comes_first_and_is_never_printed(fail):
    folder, props = workspace()
    voice = Voice()
    missing = props.parent / "missing.properties"
    code, out = run(["--properties", str(missing)], folder, voice, environ={"CARTESIA_API_KEY": "from-the-env"})
    if code != 0 or {key for key, _, _ in voice.calls} != {"from-the-env"} or "from-the-env" in out:
        fail(f"the environment's key was not the one used, or it was printed (exit {code})")


def check_each_request_is_the_phones(fail):
    folder, props = workspace()
    voice = Voice()
    code, out = run(["--properties", str(props)], folder, voice)
    lines = json.loads((folder / "lines.json").read_text(encoding="utf-8"))
    m = manifest(folder)
    model = sonic_speech.constant(sonic_speech.CARTESIA / "SonicWire.kt", "MODEL")
    voice_id = sonic_speech.constant(sonic_speech.CARTESIA / "SonicVoice.kt", "VOICE")
    if code != 0 or (m["model"], m["voice"], m["rate"]) != (model, voice_id, RATE):
        fail(f"render exit {code}, manifest voice is {m['model']} {m['voice']} {m['rate']}")
    kind_of = {render.transcript(row): row["kind"] for row in lines["lines"]}
    for key, version, request in voice.calls:
        setting = tones()[lines["tones"][kind_of[request["transcript"]]]]
        want = {"model_id": model, "voice": {"id": voice_id}, "language": "en", "generation_config": setting,
                "output_format": {"container": "raw", "encoding": "pcm_s16le", "sample_rate": RATE}}
        got = {k: v for k, v in request.items() if k != "transcript"}
        if (key, version, got) != (FAKE_KEY, sonic_speech.constant(sonic_speech.CARTESIA / "CartesiaWire.kt", "VERSION"), want):
            fail(f"a request was {got}")
            break
    wrong = [c["id"] for c in m["clips"] if json.loads(c["style"]) != tones()[lines["tones"][c["kind"]]]]
    if wrong:
        fail(f"the manifest does not record the tone settings of {wrong}")


def slot(voice_id: str, pace: float = 1.1) -> Path:
    """The Kotlin sources with the Singaporean slot holding voice_id at that pace."""
    sources = Path(tempfile.mkdtemp())
    for name in ("SonicVoice.kt", "SonicWire.kt", "CartesiaWire.kt"):
        shutil.copy(sonic_speech.CARTESIA / name, sources / name)
    text = (sonic_speech.CARTESIA / "SonicSpeaker.kt").read_text(encoding="utf-8")
    text = re.sub(r'(SINGAPOREAN_VOICE = )"[^"]*"', rf'\1"{voice_id}"', text)
    (sources / "SonicSpeaker.kt").write_text(re.sub(r"(SINGAPOREAN_PACE = )[\d.]+", rf"\g<1>{pace}", text), encoding="utf-8")
    return sources


def check_an_empty_slot_is_refused_in_one_line(fail):
    folder, props = workspace()
    voice = Voice()
    for argv in (["--properties", str(props)], ["--dry-run", "--properties", str(props)], ["--manifest-only"]):
        code, out = run(["--voice", "singaporean", *argv], folder, voice, sources=slot(""))
        if code != 2 or voice.calls or len(out.splitlines()) != 1 or "SINGAPOREAN_VOICE" not in out:
            fail(f"an empty slot gave exit {code} and {out!r} for {argv}")
    if (folder / "singaporean").exists():
        fail("an empty slot made a folder")


def check_another_voice_renders_into_its_own_folder_at_its_own_pace(fail):
    folder, props = workspace()
    voice = Voice()
    run(["--properties", str(props)], folder, voice)
    standard = {f.name: f.read_bytes() for f in folder.iterdir() if f.is_file()}
    voice.calls.clear()
    code, out = run(["--voice", "singaporean", "--properties", str(props)], folder, voice, sources=slot("a-singaporean-id"))
    m = manifest(folder / "singaporean")
    if code != 0 or m["voice"] != "a-singaporean-id" or len(m["clips"]) != len(manifest(folder)["clips"]):
        fail(f"exit {code}, voice {m['voice']}, {len(m['clips'])} clips")
    if {(r["voice"]["id"], r["generation_config"]["speed"]) for _, _, r in voice.calls} != {("a-singaporean-id", 1.1)}:
        fail("a request was not in the slot's voice at its pace")
    if standard != {f.name: f.read_bytes() for f in folder.iterdir() if f.is_file()}:
        fail("rendering another voice changed the standard voice's files")
    _, settings = sonic_speech.speaker("singaporean", slot("a-singaporean-id"))
    if settings["Slower"] != {"speed": 1.0} or settings["Sorry"] != {**tones()["Sorry"], "speed": 1.1}:
        fail(f"the slot's tones are {settings}")


def check_the_app_bundle_needs_every_voice_folder_whole(fail):
    folder, props = workspace()
    app = folder.parent
    run(["--properties", str(props)], folder, Voice())
    if check_bundled_clips.missing_clips(app):
        fail(f"a whole standard set was refused: {check_bundled_clips.missing_clips(app)}")
    run(["--voice", "singaporean", "--properties", str(props)], folder, Voice(), sources=slot("a-singaporean-id"))
    if check_bundled_clips.missing_clips(app):
        fail(f"two whole sets were refused: {check_bundled_clips.missing_clips(app)}")
    lost = next((folder / "singaporean").glob("*.m4a"))
    lost.unlink()
    if [lost.name in problem for problem in check_bundled_clips.missing_clips(app)] != [True]:
        fail(f"a clip missing from a voice's folder gave {check_bundled_clips.missing_clips(app)}")


def check_a_voice_change_marks_every_clip_stale(fail):
    folder, props = workspace()
    voice = Voice()
    run(["--properties", str(props)], folder, voice)
    m = manifest(folder)
    m["voice"] = "another-voice"
    (folder / "manifest.json").write_text(json.dumps(m), encoding="utf-8")
    voice.calls.clear()
    run(["--properties", str(props)], folder, voice)
    if len(voice.calls) != len(m["clips"]):
        fail(f"a voice change rendered {len(voice.calls)} of {len(m['clips'])} clips again")


def check_an_unrendered_set_gets_an_empty_manifest(fail):
    folder, _ = workspace()
    code, out = run(["--manifest-only"], folder, Voice())
    m = manifest(folder) if (folder / "manifest.json").is_file() else {}
    if code != 0 or m.get("clips") != [] or m.get("rate") != RATE:
        fail(f"--manifest-only on no clips gave exit {code} and {m}")


def main() -> int:
    failures = []
    checks = [check_plan_follows_lines_json, check_trim, check_priming_is_cut_from_the_silence_and_never_from_the_voice,
              check_the_encoder_is_asked_for_aac_and_a_bad_round_trip_fails, check_key_is_read_and_never_printed,
              check_cap_stops_before_any_request, check_no_request_without_the_spend_flag,
              check_render_writes_clips_and_manifest, check_a_failed_clip_fails_the_run,
              check_an_opening_is_cut_at_its_pause, check_a_word_that_leads_into_a_sentence_keeps_only_the_word,
              check_a_sentence_with_no_pause_is_tried_again, check_the_cost_counts_the_whole_sentence,
              check_a_style_change_marks_only_its_clips_stale, check_sonic_settings_are_read_from_the_kotlin_table,
              check_a_tone_row_that_cannot_be_read_fails,
              check_the_environments_key_comes_first_and_is_never_printed, check_each_request_is_the_phones,
              check_a_voice_change_marks_every_clip_stale, check_an_unrendered_set_gets_an_empty_manifest,
              check_an_empty_slot_is_refused_in_one_line, check_another_voice_renders_into_its_own_folder_at_its_own_pace,
              check_the_app_bundle_needs_every_voice_folder_whole]
    for check in checks:
        check(lambda message, name=check.__name__: failures.append(f"{name}: {message}"))
    for failure in failures:
        print(f"FAIL: {failure}")
    print(f"render_fixed_clips self-test: {len(checks)} checks, {len(failures)} failed")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
