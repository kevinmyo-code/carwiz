package app.otto.voice

import kotlin.time.ComparableTimeMark
import kotlin.time.TimeSource

class AudioWindow(val pcm: ShortArray, val capturedAt: ComparableTimeMark = TimeSource.Monotonic.markNow()) {
    companion object {
        const val SAMPLE_RATE_HZ = 16_000
        const val SAMPLES = 512
        const val MS = SAMPLES * 1_000 / SAMPLE_RATE_HZ
    }
}
