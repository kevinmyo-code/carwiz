package app.otto.voice

import kotlinx.datetime.LocalDate

internal object SpokenDay {
    private val months = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )

    fun of(date: LocalDate, today: LocalDate): String =
        "${months[date.month.ordinal]} ${ordinal(date.day)}" + if (date.year == today.year) "" else ", ${date.year}"

    private fun ordinal(day: Int): String = when {
        day in 11..13 -> "${day}th"
        day % 10 == 1 -> "${day}st"
        day % 10 == 2 -> "${day}nd"
        day % 10 == 3 -> "${day}rd"
        else -> "${day}th"
    }
}
