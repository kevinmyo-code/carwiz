package app.otto.voice

import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class ResetHour(val hour: Int) {
    init {
        require(hour in 0..<HOURS) { "a reset hour is 0 to 23, not $hour" }
    }

    val words: String get() = "They reset at ${clock()}."

    private fun clock(): String = when (hour) {
        0 -> "midnight"
        NOON -> "noon"
        in 1..<NOON -> "$hour AM"
        else -> "${hour - NOON} PM"
    }

    companion object {
        private const val HOURS = 24
        private const val NOON = 12
        val all: List<ResetHour> = (0..<HOURS).map(::ResetHour)

        fun of(resetsAt: Instant, zone: TimeZone): ResetHour? {
            val local = resetsAt.toLocalDateTime(zone)
            return if (local.minute == 0 && local.second == 0) ResetHour(local.hour) else null
        }
    }
}
