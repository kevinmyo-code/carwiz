package app.otto.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class WhenTextTest {
    private val now = Instant.parse("2026-12-18T15:00:00Z")
    private val resources = RuntimeEnvironment.getApplication().resources

    @Test
    fun yesterdayReadsInTheMiddleOfASentence() {
        assertEquals("yesterday", resources.whenText(now - 1.days, now))
    }

    @Test
    fun aCountOfHoursStaysAsWritten() {
        assertEquals("3 hours ago", resources.whenText(now - 3.hours, now))
    }

    @Test
    fun theFirstMinuteReadsAsJustNow() {
        assertEquals("just now", resources.whenText(now, now))
        assertEquals("just now", resources.whenText(now - 59.seconds, now))
        assertEquals("1 minute ago", resources.whenText(now - 60.seconds, now))
    }
}
