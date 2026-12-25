package app.otto.voice

import kotlinx.datetime.LocalDate

internal object CardDates {
    fun day(date: LocalDate): String = "${titled(date.month.name.lowercase())} ${date.day}"
}
