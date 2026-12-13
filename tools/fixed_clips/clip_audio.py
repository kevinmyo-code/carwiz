"""PCM16 mono audio for the fixed clips: trim the voice's edges, measure, and wrap in a WAV header."""

from __future__ import annotations

import struct

SILENCE_LEVEL = 600
PAD_MS = 60
FADE_MS = 5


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


def ms(pcm: bytes, rate: int) -> int:
    """Whole milliseconds, rounded down, as FixedClipsAssetsTest measures them."""
    return (len(pcm) // 2) * 1000 // rate


def wav(pcm: bytes, rate: int) -> bytes:
    fmt = struct.pack("<HHIIHH", 1, 1, rate, rate * 2, 2, 16)
    return (b"RIFF" + struct.pack("<I", 36 + len(pcm)) + b"WAVE"
            + b"fmt " + struct.pack("<I", len(fmt)) + fmt
            + b"data" + struct.pack("<I", len(pcm)) + pcm)


def wav_pcm(data: bytes) -> bytes:
    """The data chunk of a WAV this module wrote."""
    if data[:4] != b"RIFF" or data[8:12] != b"WAVE" or data[36:40] != b"data":
        raise ValueError("not a WAV file this script wrote")
    return data[44:44 + struct.unpack("<I", data[40:44])[0]]
