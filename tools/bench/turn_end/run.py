#!/usr/bin/env python3
"""Compare Cartesia's own end of turn with Otto's Silero + Smart Turn, on the same spoken clips.

Each clip is one user turn. Some turns pause in the middle, and a detector that ends the turn in that
pause cuts the user off. For each clip and detector the report gives:
  cut        the turn ended before the user's last word
  end_ms     from the last word to the end of turn
  text_ms    from the last word to final text. For Cartesia that is turn.end, which carries the text.
             For Otto it is end_ms plus Ink's finalize answer, timed by sending `finalize` at Otto's end.
  eager_ms   Cartesia only: the last turn.eager_end before turn.end, the moment a model could start early

Steps, all from one command:
  1. Sonic speaks each piece of each clip once, and the pieces are joined with the clip's pauses.
  2. Ink-2 hears each clip on the plain socket, in real time, so Otto's detector gets the partials the
     phone would get.
  3. Otto's turn detector replays each clip in real time on this machine, through the Gradle task
     :androidApp:replayTurnEnds, with the app's own Silero and Smart Turn models.
  4. For each round, Cartesia's turn socket hears every clip, and the plain socket hears it again with
     `finalize` sent at Otto's end of turn.

Otto's side alone can be replayed for free on the clips the last paid run saved, to check a change to
the turn detector:

    python tools/bench/turn_end/run.py --replay-only --rounds 2

Needs: pip install websockets. CARTESIA_API_KEY in the environment or in local.properties.

    python tools/bench/turn_end/run.py --rounds 2 --profiles responsive fastest --confirm-spend

--profiles picks Cartesia's turn settings: default, responsive (its preset), fastest (the highest
thresholds it allows). Cost for 2 rounds and one profile is about 1,600 Cartesia credits, about $0.08 on the
$5 Pro plan: about 600 characters of Sonic and about 330 s of Ink-2 at 3 credits a second. Each extra
profile adds about 500 credits.
"""

import argparse
import asyncio
import json
import os
import statistics
import subprocess
import sys
import time
from dataclasses import dataclass
from pathlib import Path

REPO = Path(__file__).resolve().parents[3]
sys.path[:0] = [str(REPO / "tools"), str(REPO / "tools" / "fixed_clips")]
import spend_approval
from sonic_speech import CARTESIA, SpeechRefused, body, constant, read_key, speak

CARTESIA_VERSION = constant(CARTESIA / "CartesiaWire.kt", "VERSION")
INK_MODEL = constant(CARTESIA / "InkWire.kt", "MODEL")
SONIC_MODEL = constant(CARTESIA / "SonicWire.kt", "MODEL")
SONIC_VOICE = constant(CARTESIA / "SonicVoice.kt", "VOICE")
SPEECH_RATE = 16_000
WINDOW_BYTES = 1_024
TIMEOUT_S = 30
OUT = REPO / "build" / "turn_end_bench"
LEAD_MS = 400
TAIL_MS = 2_500
EXTRA_WAIT_MS = 3_000
SPEECH_LEVEL = 600
EDGE_MS = 20

PROFILES: dict[str, dict[str, float]] = {
    "default": {},
    "responsive": {"turn_start_threshold": 0.7, "turn_eager_end_threshold": 0.6, "turn_end_threshold": 0.4},
    "fastest": {"turn_start_threshold": 0.9, "turn_eager_end_threshold": 0.8, "turn_end_threshold": 0.5},
}

CLIPS: dict[str, list[str | int]] = {
    "question": ["Is it safe to drive with the check engine light on?"],
    "code": ["What does P zero four two zero mean?"],
    "yes": ["Yes."],
    "command": ["Read my codes."],
    "long": ["The car shakes at about sixty miles an hour, and it pulls a little to the left when I brake hard."],
    "open_and": ["My car shakes when I brake and", 700, "it gets worse on the highway."],
    "open_um": ["I think it's the, um,", 900, "the oxygen sensor."],
    "open_the": ["It started after I changed the", 600, "spark plugs last week."],
    "closed_pause": ["It started last week.", 800, "Right after I filled up with gas."],
    "number": ["The mileage is one hundred", 700, "and twelve thousand."],
    "spelled": ["The code is P", 600, "zero one seven one."],
    "thinking": ["Hmm.", 1_000, "Can you check the battery?"],
}


@dataclass
class Clip:
    name: str
    pcm: bytes
    speech_end_ms: int
    pauses: list[tuple[int, int]]


def ms_to_bytes(ms: int) -> int:
    return ms * SPEECH_RATE // 1_000 * 2


def trimmed(pcm: bytes) -> bytes:
    samples = memoryview(pcm).cast("h")
    loud = [i for i, sample in enumerate(samples) if abs(sample) >= SPEECH_LEVEL]
    if not loud:
        raise SystemExit("sonic sent a piece with no speech in it")
    edge = EDGE_MS * SPEECH_RATE // 1_000
    first = max(0, loud[0] - edge)
    last = min(len(samples), loud[-1] + edge)
    return pcm[first * 2:last * 2]


def spoken_request(words: str) -> dict:
    request = body(SONIC_MODEL, SONIC_VOICE, SPEECH_RATE, words, "{}")
    del request["generation_config"]
    return request


def make_clips(key: str) -> list[Clip]:
    clips = []
    for name, parts in CLIPS.items():
        audio = bytearray(ms_to_bytes(LEAD_MS))
        pauses = []
        for part in parts:
            if isinstance(part, int):
                start = len(audio) // 2 * 1_000 // SPEECH_RATE
                audio += bytes(ms_to_bytes(part))
                pauses.append((start, start + part))
            else:
                audio += trimmed(speak(key, CARTESIA_VERSION, spoken_request(part)))
        speech_end_ms = len(audio) // 2 * 1_000 // SPEECH_RATE
        audio += bytes(ms_to_bytes(TAIL_MS))
        clips.append(Clip(name, bytes(audio), speech_end_ms, pauses))
    return clips


def cartesia_url(path: str, key: str, extra: str = "") -> str:
    return f"wss://api.cartesia.ai/{path}?cartesia_version={CARTESIA_VERSION}&api_key={key}{extra}"


def save_clips(clips: list[Clip], partials: dict[str, list[dict]]) -> None:
    (OUT / "clips").mkdir(parents=True, exist_ok=True)
    rows = []
    for clip in clips:
        (OUT / "clips" / f"{clip.name}.pcm").write_bytes(clip.pcm)
        rows.append({"name": clip.name, "pcm": f"clips/{clip.name}.pcm", "speech_end_ms": clip.speech_end_ms,
                     "pauses": clip.pauses, "partials": partials[clip.name]})
    (OUT / "clips.json").write_text(json.dumps(rows, indent=1))


async def stream(socket, pcm: bytes, started: float, at_ms: int | None = None, at_reached=None) -> None:
    """Sends the clip 32 ms at a time on the audio clock, calling at_reached once when at_ms of audio is sent."""
    for offset in range(0, len(pcm), WINDOW_BYTES):
        await socket.send(pcm[offset:offset + WINDOW_BYTES])
        sent_ms = (offset + WINDOW_BYTES) // 2 * 1_000 // SPEECH_RATE
        if at_ms is not None and at_reached and sent_ms >= at_ms:
            await at_reached()
            at_reached = None
        due = started + sent_ms / 1_000
        await asyncio.sleep(max(0.0, due - time.perf_counter()))


def since(started: float) -> int:
    return round((time.perf_counter() - started) * 1_000)


async def ink_partials(key: str, clip: Clip) -> list[dict]:
    """The words so far, as InkTurn hands them to the turn detector: finals joined, then the newest interim."""
    import websockets

    url = cartesia_url("stt/websocket", key, f"&model={INK_MODEL}&encoding=pcm_s16le&sample_rate={SPEECH_RATE}")
    partials = []
    async with websockets.connect(url) as socket:
        started = time.perf_counter()
        sending = asyncio.create_task(stream(socket, clip.pcm, started))
        finals = ""
        while not sending.done():
            try:
                message = json.loads(await asyncio.wait_for(socket.recv(), 0.2))
            except asyncio.TimeoutError:
                continue
            if message.get("type") == "error":
                raise SystemExit(f"ink refused: {message.get('message') or message}")
            if message.get("type") != "transcript":
                continue
            text = message.get("text") or ""
            if message.get("is_final"):
                finals += text
                text = ""
            words = " ".join(f"{finals}{text}".split())
            if words:
                partials.append({"at_ms": since(started), "text": words})
        await sending
    return partials


async def ink_finalize(key: str, clip: Clip, finalize_at_ms: int) -> int:
    """Ms from Otto's end of turn, where `finalize` is sent, to Ink's flush_done."""
    import websockets

    url = cartesia_url("stt/websocket", key, f"&model={INK_MODEL}&encoding=pcm_s16le&sample_rate={SPEECH_RATE}")
    async with websockets.connect(url) as socket:
        sent_at: list[float] = []

        async def finalize():
            sent_at.append(time.perf_counter())
            await socket.send("finalize")

        started = time.perf_counter()
        sending = asyncio.create_task(stream(socket, clip.pcm[:ms_to_bytes(finalize_at_ms + 32)], started, finalize_at_ms, finalize))
        while True:
            message = json.loads(await asyncio.wait_for(socket.recv(), TIMEOUT_S))
            if message.get("type") == "error":
                raise SystemExit(f"ink refused: {message.get('message') or message}")
            if message.get("type") == "flush_done" and sent_at:
                sending.cancel()
                return round((time.perf_counter() - sent_at[0]) * 1_000)


async def cartesia_turns(key: str, clip: Clip, thresholds: dict[str, float]) -> list[dict]:
    """Every turn event with the ms of audio sent when it arrived. Keeps sending silence after the clip until turn.end."""
    import websockets

    tuning = "".join(f"&{name}={value}" for name, value in thresholds.items())
    url = cartesia_url("stt/turns/websocket", key, f"&model={INK_MODEL}&encoding=pcm_s16le&sample_rate={SPEECH_RATE}{tuning}")
    extra = bytes(ms_to_bytes(EXTRA_WAIT_MS))
    events = []
    async with websockets.connect(url) as socket:
        started = time.perf_counter()
        sending = asyncio.create_task(stream(socket, clip.pcm + extra, started))
        while not sending.done():
            try:
                message = json.loads(await asyncio.wait_for(socket.recv(), 0.2))
            except asyncio.TimeoutError:
                continue
            kind = message.get("type", "")
            if kind == "error":
                raise SystemExit(f"cartesia turns refused: {message.get('message') or message}")
            if kind.startswith("turn.") and kind != "turn.update":
                events.append({"type": kind, "at_ms": since(started), "text": message.get("transcript", "")})
            if kind == "turn.end" and events[-1]["at_ms"] > clip.speech_end_ms:
                sending.cancel()
                break
    return events


def judged(ends: list[int], clip: Clip) -> tuple[bool, int | None]:
    """Whether a turn ended before the last word, and the ms from the last word to the end that came after it."""
    cut = any(end < clip.speech_end_ms for end in ends)
    after = [end - clip.speech_end_ms for end in ends if end >= clip.speech_end_ms]
    return cut, (after[0] if after else None)


def run_gradle(rounds: int) -> dict:
    gradlew = REPO / ("gradlew.bat" if os.name == "nt" else "gradlew")
    subprocess.run([str(gradlew), ":androidApp:replayTurnEnds", f"-Potto.turnends.rounds={rounds}", "--quiet"], cwd=REPO, check=True)
    return json.loads((OUT / "ours.json").read_text())


def median(values: list[int | None]) -> str:
    present = [value for value in values if value is not None]
    return f"{statistics.median(present):.0f}" if present else "-"


def spread(values: list[int | None]) -> str:
    present = [value for value in values if value is not None]
    return f"{min(present)}-{max(present)}" if present else "-"


def saved_clips() -> list[Clip]:
    rows = json.loads((OUT / "clips.json").read_text())
    return [Clip(row["name"], (OUT / row["pcm"]).read_bytes(), row["speech_end_ms"], [tuple(pause) for pause in row["pauses"]]) for row in rows]


def replay_only(rounds: int) -> int:
    clips = saved_clips()
    ours = run_gradle(rounds)
    print(f"{'clip':13} {'cuts':>4} {'end ms':>7}   reasons")
    cuts = 0
    ends: list[int | None] = []
    for clip in clips:
        judgements = [judged([end["at_ms"] for end in ended], clip) for ended in ours[clip.name]]
        clip_cuts = sum(cut for cut, _ in judgements)
        clip_ends = [end_ms for _, end_ms in judgements]
        cuts += clip_cuts
        ends += clip_ends
        reasons = " | ".join(",".join(end["reason"] for end in ended) for ended in ours[clip.name])
        print(f"{clip.name:13} {clip_cuts:>4} {median(clip_ends):>7}   {reasons}")
    print(f"\nOtto: cuts {cuts}/{len(clips) * rounds}, end {median(ends)} ms ({spread(ends)}) after the last word")
    return 0


async def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--rounds", type=int, default=2)
    ap.add_argument("--properties", type=Path, default=Path(os.environ.get("OTTO_LOCAL_PROPERTIES", REPO / "local.properties")))
    ap.add_argument("--profiles", nargs="+", choices=sorted(PROFILES), default=["default"],
                    help="Cartesia turn settings to time: its defaults, its Responsive preset, or the fastest values it allows")
    ap.add_argument("--replay-only", action="store_true", help="replay Otto's detector on the saved clips, with no paid calls")
    spend_approval.add_flag(ap)
    args = ap.parse_args()
    if args.replay_only:
        return replay_only(args.rounds)
    spend_approval.require(ap, args)

    try:
        key = read_key(args.properties)
    except SpeechRefused as refused:
        raise SystemExit(str(refused)) from None
    clips = make_clips(key)
    partials = {clip.name: await ink_partials(key, clip) for clip in clips}
    save_clips(clips, partials)
    print(f"{len(clips)} clips made. Replaying Otto's detector, {args.rounds} rounds in real time...")
    ours = run_gradle(args.rounds)

    rows = {clip.name: {"ours_cut": [], "ours_end": [], "ours_text": [], "ours_reason": []} for clip in clips}
    for row in rows.values():
        for profile in args.profiles:
            row.update({f"{profile}_cut": [], f"{profile}_end": [], f"{profile}_eager": [], f"{profile}_events": []})
    for round_number in range(args.rounds):
        for clip in clips:
            row = rows[clip.name]
            ended = ours[clip.name][round_number]
            cut, end_ms = judged([end["at_ms"] for end in ended], clip)
            row["ours_cut"].append(cut)
            row["ours_end"].append(end_ms)
            row["ours_reason"].append(",".join(end["reason"] for end in ended))
            first_end = ended[0]["at_ms"] if ended else None
            finalize_ms = await ink_finalize(key, clip, first_end) if first_end is not None else None
            row["ours_text"].append(end_ms + finalize_ms if end_ms is not None and not cut and finalize_ms is not None else None)

            for profile in args.profiles:
                events = await cartesia_turns(key, clip, PROFILES[profile])
                ends = [event["at_ms"] for event in events if event["type"] == "turn.end"]
                cut, end_ms = judged(ends, clip)
                eager = [event["at_ms"] for event in events if event["type"] == "turn.eager_end" and event["at_ms"] >= clip.speech_end_ms]
                row[f"{profile}_cut"].append(cut)
                row[f"{profile}_end"].append(end_ms)
                row[f"{profile}_eager"].append(eager[0] - clip.speech_end_ms if eager and not cut else None)
                row[f"{profile}_events"].append(events)
        print(f"round {round_number + 1} of {args.rounds} done")

    print(f"\n{'clip':13} {'ours cut':>8} {'ours end':>9}" + "".join(f" {profile[:10] + ' cut':>15} {'end':>5}" for profile in args.profiles) + "   ours reasons")
    for name, row in rows.items():
        print(f"{name:13} {sum(row['ours_cut']):>8} {median(row['ours_end']):>9}"
              + "".join(f" {sum(row[f'{profile}_cut']):>15} {median(row[f'{profile}_end']):>5}" for profile in args.profiles)
              + f"   {row['ours_reason'][0]}")

    def every(field: str) -> list:
        return [value for row in rows.values() for value in row[field]]

    total = len(clips) * args.rounds
    print(f"\nAll clips, {args.rounds} rounds (ms after the last word; median, range):")
    print(f"  Otto          cuts {sum(every('ours_cut'))}/{total}  end {median(every('ours_end'))} ({spread(every('ours_end'))})  "
          f"text {median(every('ours_text'))} ({spread(every('ours_text'))})")
    for profile in args.profiles:
        print(f"  Cartesia {profile:12} cuts {sum(every(f'{profile}_cut'))}/{total}  end = text {median(every(f'{profile}_end'))} "
              f"({spread(every(f'{profile}_end'))})  eager {median(every(f'{profile}_eager'))} ({spread(every(f'{profile}_eager'))})")
    (OUT / "results.json").write_text(json.dumps(rows, indent=1))
    print(f"raw numbers: {(OUT / 'results.json').relative_to(REPO)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(asyncio.run(main()))
