package app.otto.voice

import kotlin.time.TimeSource

class TestClock(source: TimeSource) {
    private val origin = source.markNow()

    val nowMs: Long get() = origin.elapsedNow().inWholeMilliseconds
}
