"""Render Otto's fixed clips in his own voices: the pickups, the fillers and the spoken failure lines.

There are two clip sets with the same lines. The gemini set, in fixed_clips, is in the relay path's Gemini
voice. The sonic set, in fixed_clips_sonic, is in the direct path's Cartesia Sonic voice, so a call does not
change voice between a clip and a reply.

The words come from androidApp/src/main/assets/fixed_clips/lines.json, the one list of them, and so does
the tone of each kind. For the gemini set, the request comes from shared/gemini/speech-request.json and the
style of each tone from shared/gemini/tone-styles.json, which FixedLinesTest pins to the phone's
GeminiSpeechWire and GeminiToneStyle. For the sonic set, the voice, the model and each tone's emotion and
speed come from shared/cartesia, as sonic_speech.py reads them. A clip is stale when its model, voice or
style changes, and a run renders it again (#197).

    python tools/fixed_clips/render_fixed_clips.py --dry-run     # plan and estimate; no network, no files
    python tools/fixed_clips/render_fixed_clips.py --confirm-spend           # render missing or stale clips
    python tools/fixed_clips/render_fixed_clips.py --confirm-spend --force   # render every clip again
    python tools/fixed_clips/render_fixed_clips.py --manifest-only
    python tools/fixed_clips/render_fixed_clips.py --voice sonic --cap-usd 0.40

The gemini key is the GEMINI_API_KEY line of local.properties. The sonic key is CARTESIA_API_KEY in the
environment, or its line in local.properties. local.properties is OTTO_LOCAL_PROPERTIES or --properties,
default ./local.properties. No key is ever printed. The spend estimate prints before any request, and a
worst case over --cap-usd stops the run before it starts.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import sys
import time
import urllib.error
from dataclasses import dataclass
from pathlib import Path
from typing import Callable

import clip_audio
import gemini_speech
import sonic_speech

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import spend_approval

REPO = Path(__file__).resolve().parents[2]
ASSETS = REPO / "androidApp" / "src" / "main" / "assets"
CLIPS = ASSETS / "fixed_clips"
SONIC_CLIPS = ASSETS / "fixed_clips_sonic"
REQUEST = REPO / "shared" / "gemini" / "speech-request.json"
STYLES = REPO / "shared" / "gemini" / "tone-styles.json"
REPLY_AUDIO = REPO / "shared" / "voice" / "src" / "commonMain" / "kotlin" / "app" / "otto" / "voice" / "ReplyAudio.kt"
PROPERTIES_ENV = "OTTO_LOCAL_PROPERTIES"
MAX_TRIES = 4
RETRY_WAIT_S = 2
FATAL_STATUS = {400, 401, 402, 403, 404}


class Refused(Exception):
    """A refusal that a retry cannot fix, such as a bad key, a bad request or no credit left."""


REFUSALS = (Refused, gemini_speech.SpeechRefused, sonic_speech.SpeechRefused)

# docs/recommendations/running-costs.md: gemini-3.8-flash-tts at the 2027 price, the higher one, is
# $0.043 for 1.6 minutes of audio, 25 audio tokens a second. Input is a few tokens a line. The clips use
# gemini-3.8-flash-lite-tts, whose price was not found on 2026-12-17, so the flash-tts price is the cap.
USD_PER_MTOK_AUDIO_OUT = 18.0
USD_PER_MTOK_IN = 1.0
AUDIO_TOKENS_PER_S = 25
SECONDS_PER_CHAR = 60 / 750
SILENCE_S = 0.4


@dataclass(frozen=True)
class ClipVoice:
    """One clip set: the folder it renders into, the voice it is in, and how it speaks one line in a style."""
    folder: Path
    lines: Path
    model: str
    voice: str
    rate: int
    styles: dict[str, str]
    read_key: Callable[[Path], str]
    speak: Callable[[str, str, str], tuple[bytes, float]]
    expected_usd: Callable[[str], float]


def gemini_voice(folder: Path = CLIPS, request_file: Path = REQUEST, styles_file: Path = STYLES, speak=gemini_speech.speak) -> ClipVoice:
    request = gemini_speech.load_request(request_file)

    def say(key: str, words: str, style: str) -> tuple[bytes, float]:
        pcm, usage = speak(key, request, words, style)
        return pcm, cost(usage)
    return ClipVoice(folder, folder / "lines.json", request["model"], gemini_speech.voice(request), request["rate"],
                     json.loads(styles_file.read_text(encoding="utf-8")), gemini_speech.read_key, say, expected_usd)


def sonic_voice(folder: Path = SONIC_CLIPS, lines: Path = CLIPS / "lines.json", speak=sonic_speech.speak, environ=os.environ) -> ClipVoice:
    model = sonic_speech.constant(sonic_speech.CARTESIA / "SonicWire.kt", "MODEL")
    voice = sonic_speech.constant(sonic_speech.CARTESIA / "SonicVoice.kt", "VOICE")
    version = sonic_speech.constant(sonic_speech.CARTESIA / "CartesiaWire.kt", "VERSION")
    rate = int(sonic_speech.constant(REPLY_AUDIO, "SAMPLE_RATE_HZ"))
    styles = {tone: sonic_speech.style(setting) for tone, setting in sonic_speech.tone_settings(sonic_speech.CARTESIA / "SonicVoice.kt").items()}

    def say(key: str, words: str, style: str) -> tuple[bytes, float]:
        return speak(key, version, sonic_speech.body(model, voice, rate, words, style)), sonic_speech.usd(words)
    return ClipVoice(folder, lines, model, voice, rate, styles, lambda properties: sonic_speech.read_key(properties, environ), say, sonic_speech.usd)


VOICES = {"gemini": gemini_voice, "sonic": sonic_voice}


def kind_name(kind: str) -> str:
    return re.sub(r"(?<!^)(?=[A-Z])", "_", kind).lower()


def slug(words: str) -> str:
    return "_".join(re.findall(r"[a-z0-9]+", words.lower())[:6])


def plan(lines: dict, styles: dict) -> list[dict]:
    """Every clip lines.json asks for, in its order: id, kind, words, take, and the style of its kind's tone."""
    clips = [
        {"id": f"{kind_name(row['kind'])}_{slug(row['words'])}_{take}", "kind": row["kind"], "words": row["words"], "take": take,
         "style": styles[lines["tones"][row["kind"]]]}
        for row in lines["lines"] for take in range(lines["takes"][row["kind"]])
    ]
    ids = [c["id"] for c in clips]
    if len(ids) != len(set(ids)):
        raise ValueError(f"two clips share an id: {sorted({i for i in ids if ids.count(i) > 1})}")
    return clips


def expected_usd(words: str) -> float:
    seconds = SILENCE_S + len(words) * SECONDS_PER_CHAR
    return (seconds * AUDIO_TOKENS_PER_S * USD_PER_MTOK_AUDIO_OUT + (len(words) / 4 + 10) * USD_PER_MTOK_IN) / 1e6


def cost(usage: dict) -> float:
    return (usage.get("candidatesTokenCount", 0) * USD_PER_MTOK_AUDIO_OUT + usage.get("promptTokenCount", 0) * USD_PER_MTOK_IN) / 1e6


def to_render(clips: list[dict], voice: ClipVoice, force: bool) -> tuple[list[dict], str]:
    manifest = voice.folder / "manifest.json"
    old = json.loads(manifest.read_text(encoding="utf-8")) if manifest.is_file() else {}
    rendered = {(c["kind"], c["words"], c["take"], c.get("style")) for c in old.get("clips", [])}
    stale_voice = (old.get("model"), old.get("voice")) != (voice.model, voice.voice)
    if force or (stale_voice and rendered):
        return clips, "every clip (--force)" if force else "every clip (the manifest is in another model or voice)"
    todo = [c for c in clips if (c["kind"], c["words"], c["take"], c["style"]) not in rendered or not (voice.folder / f"{c['id']}.wav").is_file()]
    return todo, "missing clips, or stale in their style"


def fits(lines: dict, clip: dict, pcm: bytes, rate: int) -> bool:
    shortest, longest = lines["gates_ms"][clip["kind"]]
    return shortest <= clip_audio.ms(pcm, rate) <= longest


def render_one(clip: dict, lines: dict, voice: ClipVoice, key: str) -> tuple[bytes | None, float]:
    """The clip's trimmed PCM, rendered again (at most MAX_TRIES) until it passes its kind's length gate."""
    spent = 0.0
    for attempt in range(1, MAX_TRIES + 1):
        try:
            raw, cost_usd = voice.speak(key, clip["words"], clip["style"])
        except urllib.error.HTTPError as e:
            if e.code in FATAL_STATUS:
                raise Refused(f"{voice.model} refused {clip['id']} with HTTP {e.code}") from None
            print(f"  {clip['id']}: try {attempt} failed (HTTP {e.code})")
            time.sleep(RETRY_WAIT_S * attempt)
            continue
        except (urllib.error.URLError, OSError, ValueError) as e:
            print(f"  {clip['id']}: try {attempt} failed ({type(e).__name__})")
            continue
        spent += cost_usd
        pcm = clip_audio.trim(raw, voice.rate)
        took = clip_audio.ms(pcm, voice.rate)
        if fits(lines, clip, pcm, voice.rate):
            print(f"  {clip['id']}: ok on try {attempt}, {took} ms")
            return pcm, spent
        print(f"  {clip['id']}: try {attempt} is {took} ms, outside {clip['kind']}'s gate {lines['gates_ms'][clip['kind']]}")
    return None, spent


def write_manifest(voice: ClipVoice, clips: list[dict], fresh: set[str] = frozenset()) -> int:
    """manifest.json for the clips on disk, and every WAV no line names removed. Returns the clip count.

    A clip rendered in this run (its id in fresh) records its planned style. Any other clip keeps the style
    the old manifest gave the same bytes, or none, so a rewrite never claims a style the audio lacks."""
    folder = voice.folder
    manifest_file = folder / "manifest.json"
    old = json.loads(manifest_file.read_text(encoding="utf-8")).get("clips", []) if manifest_file.is_file() else []
    old_styles = {e["sha256"]: e.get("style") for e in old}
    entries = []
    for c in clips:
        f = folder / f"{c['id']}.wav"
        if f.is_file():
            data = f.read_bytes()
            sha256 = hashlib.sha256(data).hexdigest()
            style = c["style"] if c["id"] in fresh else old_styles.get(sha256)
            entries.append({**c, "style": style, "file": f.name, "ms": clip_audio.ms(clip_audio.wav_pcm(data), voice.rate),
                            "sha256": sha256})
    named = {e["file"] for e in entries}
    for orphan in sorted(p for p in folder.glob("*.wav") if p.name not in named):
        print(f"  removed {orphan.name}: no line in lines.json names it")
        orphan.unlink()
    manifest = {"model": voice.model, "voice": voice.voice, "rate": voice.rate, "clips": entries}
    with open(manifest_file, "w", encoding="utf-8", newline="\n") as f:
        f.write(json.dumps(manifest, indent=2) + "\n")
    return len(entries)


def arguments(argv: list[str], voices: dict) -> argparse.Namespace:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--voice", choices=sorted(voices), default="gemini", help="the clip set to render (default gemini)")
    ap.add_argument("--dry-run", action="store_true", help="plan, estimate and read the key; no request, no file written")
    ap.add_argument("--force", action="store_true", help="render every clip again, not only missing or stale ones")
    ap.add_argument("--cap-usd", type=float, default=0.25, help="stop before the worst case can spend more than this")
    ap.add_argument("--manifest-only", action="store_true", help="rewrite manifest.json from the WAVs on disk; no key, no request")
    ap.add_argument("--properties", type=Path, default=Path(os.environ.get(PROPERTIES_ENV, "local.properties")),
                    help=f"the local.properties that holds the key (default ${PROPERTIES_ENV} or ./local.properties)")
    spend_approval.add_flag(ap)
    args = ap.parse_args(argv)
    if not (args.dry_run or args.manifest_only):
        spend_approval.require(ap, args)
    return args


def main(argv: list[str], voices: dict = VOICES) -> int:
    args = arguments(argv, voices)
    voice = voices[args.voice]()
    lines = json.loads(voice.lines.read_text(encoding="utf-8"))
    clips = plan(lines, voice.styles)
    if args.manifest_only:
        voice.folder.mkdir(parents=True, exist_ok=True)
        print(f"manifest.json lists {write_manifest(voice, clips)} of {len(clips)} clips")
        return 0
    todo, why = to_render(clips, voice, args.force)
    expected = sum(voice.expected_usd(c["words"]) for c in todo)
    worst = expected * MAX_TRIES
    print(f"{voice.model} voice {voice.voice}: {len(todo)} of {len(clips)} clips to render ({why})")
    print(f"estimate ${expected:.4f}, worst case with every retry ${worst:.4f}, cap ${args.cap_usd:.2f}")
    if worst > args.cap_usd:
        print("the worst case is over the cap: nothing was rendered")
        return 2
    try:
        key = voice.read_key(args.properties)
    except REFUSALS as e:
        print(f"no key: {e}")
        return 2
    print("key read")
    if args.dry_run:
        for c in todo:
            print(f"  would render {c['id']} ({lines['tones'][c['kind']]}): {c['words']}")
        return 0
    voice.folder.mkdir(parents=True, exist_ok=True)
    for c in todo:
        (voice.folder / f"{c['id']}.wav").unlink(missing_ok=True)
    spent, failed, fresh = 0.0, [], set()
    try:
        for c in todo:
            pcm, cost_usd = render_one(c, lines, voice, key)
            spent += cost_usd
            if pcm is None:
                failed.append(c["id"])
            else:
                (voice.folder / f"{c['id']}.wav").write_bytes(clip_audio.wav(pcm, voice.rate))
                fresh.add(c["id"])
            if spent > args.cap_usd:
                print("the cap is reached: stopping")
                break
    except REFUSALS as e:
        print(f"stopped: {e}")
        failed.append("(stopped)")
    count = write_manifest(voice, clips, fresh)
    print(f"spent about ${spent:.4f}; manifest.json lists {count} of {len(clips)} clips; failed: {', '.join(failed) or 'none'}")
    return 1 if failed or count != len(clips) else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
