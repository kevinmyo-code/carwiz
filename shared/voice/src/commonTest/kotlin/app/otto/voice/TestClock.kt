package app.otto.voice

import kotlin.time.TimeSource

class TestClock(val source: TimeSource) {
    private val origin = source.markNow()

    val nowMs: Long get() = origin.elapsedNow().inWholeMilliseconds
}
