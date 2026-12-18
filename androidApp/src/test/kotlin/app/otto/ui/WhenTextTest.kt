package app.otto.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WhenTextTest {
    private val now = Instant.parse("2026-12-18T15:00:00Z")

    @Test
    fun yesterdayReadsInTheMiddleOfASentence() {
        assertEquals("yesterday", whenText(now - 1.days, now))
    }

    @Test
    fun aCountOfHoursStaysAsWritten() {
        assertEquals("3 hours ago", whenText(now - 3.hours, now))
    }
}
