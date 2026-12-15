package app.otto.voice

import kotlinx.datetime.LocalDate

internal object SpokenDay {
    private val months = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )

    fun of(date: LocalDate): String = "${months[date.month.ordinal]} ${date.day}, ${date.year}"
}
