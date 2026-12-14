package app.otto.voice

import kotlin.time.Instant
import kotlinx.datetime.TimeZone

internal object DayAge {
    fun age(at: Instant, asOf: Instant, zone: TimeZone): String = when (val days = CalendarDay.daysBetween(at, asOf, zone)) {
        0 -> "today"
        1 -> "yesterday"
        else -> "$days days ago"
    }

    fun dated(at: Instant, asOf: Instant, zone: TimeZone): String = "${CalendarDay.onPhone(at, zone)}, ${age(at, asOf, zone)}"
}
