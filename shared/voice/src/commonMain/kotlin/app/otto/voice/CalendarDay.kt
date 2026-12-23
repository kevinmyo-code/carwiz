package app.otto.voice

import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime

internal object CalendarDay {
    fun onPhone(at: Instant, zone: TimeZone): LocalDate = at.toLocalDateTime(zone).date

    fun clockOnPhone(at: Instant, zone: TimeZone): String = at.toLocalDateTime(zone).run { "$hour:${minute.toString().padStart(2, '0')}" }

    fun daysBetween(from: Instant, to: Instant, zone: TimeZone): Int = onPhone(from, zone).daysUntil(onPhone(to, zone))
}
