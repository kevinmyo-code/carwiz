package app.otto.voice

import kotlin.time.Instant

internal object SpokenDay {
    private val months = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )

    fun of(midnightUtc: Instant): String {
        val date = CalendarDay.given(midnightUtc)
        return "${months[date.month.ordinal]} ${date.day}, ${date.year}"
    }
}
