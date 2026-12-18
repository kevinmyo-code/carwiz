package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class ResetHourTest {
    @Test
    fun theHourIsSaidOnATwelveHourClock() {
        assertEquals(
            listOf("They reset at midnight.", "They reset at 9 AM.", "They reset at noon.", "They reset at 4 PM.", "They reset at 11 PM."),
            listOf(0, 9, 12, 16, 23).map { ResetHour(it).words },
        )
    }

    @Test
    fun midnightUtcIsTheLocalHourItFallsOn() {
        val midnightUtc = Instant.parse("2026-12-19T00:00:00Z")
        assertEquals(ResetHour(16), ResetHour.of(midnightUtc, TimeZone.of("America/Los_Angeles")))
        assertEquals(ResetHour(9), ResetHour.of(midnightUtc, TimeZone.of("Asia/Tokyo")))
        assertEquals(ResetHour(0), ResetHour.of(midnightUtc, TimeZone.UTC))
    }

    @Test
    fun aResetOffTheHourHasNoHour() {
        assertEquals(null, ResetHour.of(Instant.parse("2026-12-19T00:00:00Z"), TimeZone.of("Asia/Kolkata")))
    }

    @Test
    fun anHourOutsideTheDayIsRefused() {
        assertFailsWith<IllegalArgumentException> { ResetHour(24) }
    }
}
