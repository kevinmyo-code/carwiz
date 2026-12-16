package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class CallLabelsTest {
    @Test
    fun theCallTimeReadsMinutesAndSeconds() {
        assertEquals("0:07", callTime(7.seconds))
        assertEquals("12:40", callTime(760.seconds))
    }

    @Test
    fun aCallOfAMinuteOrMoreIsCountedInWholeMinutes() {
        assertEquals(CallLength.Minutes(4), CallLength.of(4.minutes + 59.seconds))
        assertEquals(CallLength.Minutes(1), CallLength.of(60.seconds))
    }

    @Test
    fun aCallUnderAMinuteIsCountedInSeconds() {
        assertEquals(CallLength.Seconds(59), CallLength.of(59.seconds))
    }
}
