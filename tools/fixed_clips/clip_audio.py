"""PCM16 mono audio for the fixed clips: keep a sentence's opening, trim the voice's edges, measure, and encode it
as AAC in an M4A."""

from __future__ import annotations

import math
import struct
import subprocess
import tempfile
from pathlib import Path

SILENCE_LEVEL = 600
PAD_MS = 60
FADE_MS = 5
FRAME_MS = 10
VOICE_SHARE_OF_LOUDEST = 0.2
PAUSE_SHARE_OF_LOUDEST = 0.05
PAUSE_MS = 60


def samples(pcm: bytes) -> list[int]:
    count = len(pcm) // 2
    return list(struct.unpack(f"<{count}h", pcm[: count * 2]))


def trim(pcm: bytes, rate: int) -> bytes:
    """The voice's leading and trailing silence cut to PAD_MS, with a FADE_MS fade at each edge."""
    s = samples(pcm)
    loud = [i for i, v in enumerate(s) if abs(v) > SILENCE_LEVEL]
    if not loud:
        return b""
    pad = rate * PAD_MS // 1000
    s = s[max(0, loud[0] - pad): min(len(s), loud[-1] + pad + 1)]
    span = min(rate * FADE_MS // 1000, len(s) // 2)
    for i in range(span):
        s[i] = s[i] * i // span
        s[-1 - i] = s[-1 - i] * i // span
    return struct.pack(f"<{len(s)}h", *s)


def opening(pcm: bytes, rate: int) -> bytes | None:
    """The audio up to PAUSE_MS into the first pause in the first half of the voice, or None when it has none there.

    A voice that runs over its comma can first go quiet much later, before the "t" of "not", so a late pause is refused.
    The two shares are of the loudest frame's RMS, because one voice records louder than another. A stop consonant
    can be as long as a pause, such as the "t" of "Right", so this suits words with no stop inside."""
    s = samples(pcm)
    frame = rate * FRAME_MS // 1000
    levels = [math.sqrt(sum(v * v for v in s[i:i + frame]) / frame) for i in range(0, len(s) - frame + 1, frame)]
    loudest = max(levels, default=0)
    if not loudest:
        return None
    quiet = [level <= loudest * PAUSE_SHARE_OF_LOUDEST for level in levels]
    first = next(i for i, level in enumerate(levels) if level >= loudest * VOICE_SHARE_OF_LOUDEST)
    last = max(i for i, is_quiet in enumerate(quiet) if not is_quiet)
    pause = PAUSE_MS // FRAME_MS
    start = next((i for i in range(first, (first + last) // 2) if all(quiet[i:i + pause])), None)
    return None if start is None else pcm[:(start + pause) * frame * 2]


def ms(pcm: bytes, rate: int) -> int:
    """Whole milliseconds, rounded down, as FixedClipsAssetsTest measures them."""
    return (len(pcm) // 2) * 1000 // rate


AAC_BITRATE = "64k"
FFMPEG_AAC_PRIMING_SAMPLES = 1024
MIN_ROUND_TRIP_SNR_DB = 10.0


def shave_priming(pcm: bytes, rate: int) -> bytes:
    """The clip with up to as much leading silence cut as the AAC encoder adds back as priming, so a decoder
    that keeps the priming plays about the same lead-in as the WAV did, and one that drops it starts sooner.
    The cut stops a fade's length before the first loud sample, and the new start fades in."""
    s = samples(pcm)
    span = rate * FADE_MS // 1000
    loud = next((i for i, v in enumerate(s) if abs(v) > SILENCE_LEVEL), None)
    if loud is None:
        raise ValueError("the clip is silent")
    s = s[min(FFMPEG_AAC_PRIMING_SAMPLES, max(0, loud - span)):]
    for i in range(min(span, len(s))):
        s[i] = s[i] * i // span
    return struct.pack(f"<{len(s)}h", *s)


def aac_command(source: str, target: str, rate: int) -> list[str]:
    return ["ffmpeg", "-v", "error", "-y", "-f", "s16le", "-ar", str(rate), "-ac", "1", "-i", source,
            "-c:a", "aac", "-b:a", AAC_BITRATE, "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", target]


def decode_command(source: str, rate: int) -> list[str]:
    return ["ffmpeg", "-v", "error", "-i", source, "-f", "s16le", "-ac", "1", "-ar", str(rate), "-"]


def snr_db(reference: list[int], decoded: list[int]) -> float:
    signal = sum(v * v for v in reference)
    noise = sum((a - b) ** 2 for a, b in zip(reference, decoded))
    return math.inf if noise == 0 else 10 * math.log10(signal / noise)


def m4a(pcm: bytes, rate: int, run=subprocess.run) -> bytes:
    """The clip as AAC-LC in an M4A, decoded back once to prove it plays the same words."""
    shaved = shave_priming(pcm, rate)
    with tempfile.TemporaryDirectory() as folder:
        source, target = Path(folder) / "clip.pcm", Path(folder) / "clip.m4a"
        source.write_bytes(shaved)
        run(aac_command(str(source), str(target), rate), check=True)
        encoded = target.read_bytes()
        decoded = samples(run(decode_command(str(target), rate), check=True, capture_output=True).stdout)
    reference = samples(shaved)
    if not len(reference) <= len(decoded) < len(reference) + 2 * FFMPEG_AAC_PRIMING_SAMPLES:
        raise ValueError(f"the M4A decodes to {len(decoded)} samples, not about {len(reference)}")
    quality = snr_db(reference, decoded)
    if quality < MIN_ROUND_TRIP_SNR_DB:
        raise ValueError(f"the M4A decodes {quality:.1f} dB from the clip, under {MIN_ROUND_TRIP_SNR_DB} dB")
    return encoded
