package app.otto.voice

import kotlin.time.Instant

internal object SpokenDay {
    private val months = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )

    fun of(day: Instant): String {
        val (year, month, date) = day.toString().substringBefore('T').split('-').map(String::toInt)
        return "${months[month - 1]} $date, $year"
    }
}
