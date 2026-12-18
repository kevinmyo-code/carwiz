"""Render Otto's fixed clips in his own Gemini voice: the pickups, the fillers and the spoken failure lines.

The words come from androidApp/src/main/assets/fixed_clips/lines.json, the one list of them, and so does
the tone of each kind. The request comes from shared/gemini/speech-request.json and the style of each tone
from shared/gemini/tone-styles.json, which FixedLinesTest pins to the phone's GeminiSpeechWire and
GeminiToneStyle, so the clips are in the model, voice and style the phone speaks with. A clip is stale when
its model, voice or style changes, and a run renders it again (#197).

    python tools/fixed_clips/render_fixed_clips.py --dry-run     # plan and estimate; no network, no files
    python tools/fixed_clips/render_fixed_clips.py --confirm-spend           # render missing or stale clips
    python tools/fixed_clips/render_fixed_clips.py --confirm-spend --force   # render every clip again
    python tools/fixed_clips/render_fixed_clips.py --manifest-only

The key is the GEMINI_API_KEY line of local.properties (OTTO_LOCAL_PROPERTIES or --properties, default
./local.properties). It is never printed. The spend estimate prints before any request, and a worst case
over --cap-usd stops the run before it starts.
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
from pathlib import Path

import clip_audio
import gemini_speech

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import spend_approval

REPO = Path(__file__).resolve().parents[2]
CLIPS = REPO / "androidApp" / "src" / "main" / "assets" / "fixed_clips"
REQUEST = REPO / "shared" / "gemini" / "speech-request.json"
STYLES = REPO / "shared" / "gemini" / "tone-styles.json"
PROPERTIES_ENV = "OTTO_LOCAL_PROPERTIES"
MAX_TRIES = 4
RETRY_WAIT_S = 2
FATAL_STATUS = {400, 401, 403, 404}

# docs/recommendations/running-costs.md: gemini-3.8-flash-tts at the 2027 price, the higher one, is
# $0.043 for 1.6 minutes of audio, 25 audio tokens a second. Input is a few tokens a line. The clips use
# gemini-3.8-flash-lite-tts, whose price was not found on 2026-12-17, so the flash-tts price is the cap.
USD_PER_MTOK_AUDIO_OUT = 18.0
USD_PER_MTOK_IN = 1.0
AUDIO_TOKENS_PER_S = 25
SECONDS_PER_CHAR = 60 / 750
SILENCE_S = 0.4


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


def to_render(clips: list[dict], folder: Path, request: dict, force: bool) -> tuple[list[dict], str]:
    manifest = folder / "manifest.json"
    old = json.loads(manifest.read_text(encoding="utf-8")) if manifest.is_file() else {}
    rendered = {(c["kind"], c["words"], c["take"], c.get("style")) for c in old.get("clips", [])}
    stale_voice = (old.get("model"), old.get("voice")) != (request["model"], gemini_speech.voice(request))
    if force or (stale_voice and rendered):
        return clips, "every clip (--force)" if force else "every clip (the manifest is in another model or voice)"
    todo = [c for c in clips if (c["kind"], c["words"], c["take"], c["style"]) not in rendered or not (folder / f"{c['id']}.wav").is_file()]
    return todo, "missing clips, or stale in their style"


def fits(lines: dict, clip: dict, pcm: bytes, rate: int) -> bool:
    shortest, longest = lines["gates_ms"][clip["kind"]]
    return shortest <= clip_audio.ms(pcm, rate) <= longest


def render_one(clip: dict, lines: dict, request: dict, speak) -> tuple[bytes | None, float]:
    """The clip's trimmed PCM, rendered again (at most MAX_TRIES) until it passes its kind's length gate."""
    spent = 0.0
    for attempt in range(1, MAX_TRIES + 1):
        try:
            raw, usage = speak(clip["words"], clip["style"])
        except urllib.error.HTTPError as e:
            if e.code in FATAL_STATUS:
                raise gemini_speech.SpeechRefused(f"Gemini refused {clip['id']} with HTTP {e.code}") from None
            print(f"  {clip['id']}: try {attempt} failed (HTTP {e.code})")
            time.sleep(RETRY_WAIT_S * attempt)
            continue
        except (urllib.error.URLError, OSError, ValueError) as e:
            print(f"  {clip['id']}: try {attempt} failed ({type(e).__name__})")
            continue
        spent += cost(usage)
        pcm = clip_audio.trim(raw, request["rate"])
        took = clip_audio.ms(pcm, request["rate"])
        if fits(lines, clip, pcm, request["rate"]):
            print(f"  {clip['id']}: ok on try {attempt}, {took} ms")
            return pcm, spent
        print(f"  {clip['id']}: try {attempt} is {took} ms, outside {clip['kind']}'s gate {lines['gates_ms'][clip['kind']]}")
    return None, spent


def write_manifest(folder: Path, clips: list[dict], request: dict, fresh: set[str] = frozenset()) -> int:
    """manifest.json for the clips on disk, and every WAV no line names removed. Returns the clip count.

    A clip rendered in this run (its id in fresh) records its planned style. Any other clip keeps the style
    the old manifest gave the same bytes, or none, so a rewrite never claims a style the audio lacks."""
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
            entries.append({**c, "style": style, "file": f.name, "ms": clip_audio.ms(clip_audio.wav_pcm(data), request["rate"]),
                            "sha256": sha256})
    named = {e["file"] for e in entries}
    for orphan in sorted(p for p in folder.glob("*.wav") if p.name not in named):
        print(f"  removed {orphan.name}: no line in lines.json names it")
        orphan.unlink()
    manifest = {"model": request["model"], "voice": gemini_speech.voice(request), "rate": request["rate"], "clips": entries}
    with open(manifest_file, "w", encoding="utf-8", newline="\n") as f:
        f.write(json.dumps(manifest, indent=2) + "\n")
    return len(entries)


def arguments(argv: list[str]) -> argparse.Namespace:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--dry-run", action="store_true", help="plan, estimate and read the key; no request, no file written")
    ap.add_argument("--force", action="store_true", help="render every clip again, not only missing or stale ones")
    ap.add_argument("--cap-usd", type=float, default=0.25, help="stop before the worst case can spend more than this")
    ap.add_argument("--manifest-only", action="store_true", help="rewrite manifest.json from the WAVs on disk; no key, no request")
    ap.add_argument("--properties", type=Path, default=Path(os.environ.get(PROPERTIES_ENV, "local.properties")),
                    help=f"the local.properties that holds GEMINI_API_KEY (default ${PROPERTIES_ENV} or ./local.properties)")
    spend_approval.add_flag(ap)
    args = ap.parse_args(argv)
    if not (args.dry_run or args.manifest_only):
        spend_approval.require(ap, args)
    return args


def main(argv: list[str], folder: Path = CLIPS, request_file: Path = REQUEST, speak=gemini_speech.speak, styles_file: Path = STYLES) -> int:
    args = arguments(argv)
    request = gemini_speech.load_request(request_file)
    lines = json.loads((folder / "lines.json").read_text(encoding="utf-8"))
    clips = plan(lines, json.loads(styles_file.read_text(encoding="utf-8")))
    if args.manifest_only:
        print(f"manifest.json lists {write_manifest(folder, clips, request)} of {len(clips)} clips")
        return 0
    todo, why = to_render(clips, folder, request, args.force)
    expected = sum(expected_usd(c["words"]) for c in todo)
    worst = expected * MAX_TRIES
    print(f"{request['model']} voice {gemini_speech.voice(request)}: {len(todo)} of {len(clips)} clips to render ({why})")
    print(f"estimate ${expected:.4f}, worst case with every retry ${worst:.4f}, cap ${args.cap_usd:.2f}")
    if worst > args.cap_usd:
        print("the worst case is over the cap: nothing was rendered")
        return 2
    try:
        key = gemini_speech.read_key(args.properties)
    except gemini_speech.SpeechRefused as e:
        print(f"no key: {e}")
        return 2
    print(f"key read from {args.properties}")
    if args.dry_run:
        for c in todo:
            print(f"  would render {c['id']} ({lines['tones'][c['kind']]}): {c['words']}")
        return 0
    for c in todo:
        (folder / f"{c['id']}.wav").unlink(missing_ok=True)
    spent, failed, fresh = 0.0, [], set()
    try:
        for c in todo:
            pcm, cost_usd = render_one(c, lines, request, lambda words, style: speak(key, request, words, style))
            spent += cost_usd
            if pcm is None:
                failed.append(c["id"])
            else:
                (folder / f"{c['id']}.wav").write_bytes(clip_audio.wav(pcm, request["rate"]))
                fresh.add(c["id"])
            if spent > args.cap_usd:
                print("the cap is reached: stopping")
                break
    except gemini_speech.SpeechRefused as e:
        print(f"stopped: {e}")
        failed.append("(stopped)")
    count = write_manifest(folder, clips, request, fresh)
    print(f"spent about ${spent:.4f}; manifest.json lists {count} of {len(clips)} clips; failed: {', '.join(failed) or 'none'}")
    return 1 if failed or count != len(clips) else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
