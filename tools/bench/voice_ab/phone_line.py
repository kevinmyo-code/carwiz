"""PCM16 mono audio for the bench: resampling, and a phone line's 8 kHz mu-law band."""

from __future__ import annotations

import math
from array import array

LIVE_IN_RATE = 16_000
PHONE_RATE = 8_000
PHONE_TOP_HZ = 3_400
FIR_TAPS = 31
MU = 255


def samples(pcm: bytes) -> array:
    out = array("h")
    out.frombytes(pcm)
    return out


def resample(pcm: bytes, from_rate: int, to_rate: int) -> bytes:
    """Linear interpolation; enough for speech at these rates once the band is limited."""
    if from_rate == to_rate:
        return pcm
    source = samples(pcm)
    count = int(len(source) * to_rate / from_rate)
    out = array("h", bytes(2 * count))
    step = from_rate / to_rate
    for i in range(count):
        at = i * step
        left = int(at)
        right = min(left + 1, len(source) - 1)
        frac = at - left
        out[i] = int(source[left] * (1 - frac) + source[right] * frac)
    return out.tobytes()


def lowpass(pcm: bytes, rate: int, cutoff_hz: int) -> bytes:
    """A Hamming-windowed sinc FIR, so decimation to 8 kHz does not fold high speech into the band."""
    fc = cutoff_hz / rate
    middle = FIR_TAPS // 2
    taps = []
    for n in range(FIR_TAPS):
        k = n - middle
        ideal = 2 * fc if k == 0 else math.sin(2 * math.pi * fc * k) / (math.pi * k)
        taps.append(ideal * (0.54 - 0.46 * math.cos(2 * math.pi * n / (FIR_TAPS - 1))))
    gain = sum(taps)
    taps = [t / gain for t in taps]
    source = samples(pcm)
    out = array("h", bytes(2 * len(source)))
    for i in range(len(source)):
        acc = 0.0
        for n, tap in enumerate(taps):
            j = i + n - middle
            if 0 <= j < len(source):
                acc += tap * source[j]
        out[i] = max(-32768, min(32767, int(acc)))
    return out.tobytes()


def mulaw_round_trip(pcm: bytes) -> bytes:
    """Each sample through G.711 mu-law's 8-bit companding and back, as a phone network carries it."""
    out = array("h")
    for s in samples(pcm):
        x = s / 32768.0
        y = math.copysign(math.log1p(MU * abs(x)) / math.log1p(MU), x)
        level = round(y * 127) / 127
        back = math.copysign((math.pow(1 + MU, abs(level)) - 1) / MU, level)
        out.append(max(-32768, min(32767, int(back * 32768))))
    return out.tobytes()


def phone_line(pcm: bytes, rate: int) -> bytes:
    """Speech as a shop's phone line delivers it, back at 16 kHz for the models: 3.4 kHz band, 8 kHz, mu-law."""
    narrow = lowpass(pcm, rate, PHONE_TOP_HZ)
    eight = mulaw_round_trip(resample(narrow, rate, PHONE_RATE))
    return resample(eight, PHONE_RATE, LIVE_IN_RATE)


def wideband(pcm: bytes, rate: int) -> bytes:
    """Speech as the phone's microphone gives it to the app, at 16 kHz."""
    return resample(lowpass(pcm, rate, 7_000), rate, LIVE_IN_RATE) if rate > LIVE_IN_RATE else resample(pcm, rate, LIVE_IN_RATE)


def silence(ms: int, rate: int = LIVE_IN_RATE) -> bytes:
    return bytes(2 * rate * ms // 1000)


def chunks(pcm: bytes, ms: int, rate: int = LIVE_IN_RATE) -> list[bytes]:
    size = 2 * rate * ms // 1000
    return [pcm[i:i + size] for i in range(0, len(pcm), size)]


def seconds(pcm: bytes, rate: int) -> float:
    return len(pcm) / 2 / rate
