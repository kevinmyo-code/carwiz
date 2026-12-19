package app.otto.garage

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minusMonth
import kotlinx.datetime.plusMonth
import kotlinx.datetime.yearMonth

data class CalendarDay(val date: LocalDate, val hasDrives: Boolean)

data class DriveCalendar(val month: YearMonth, val weeks: List<List<CalendarDay?>>, val earlier: YearMonth?, val later: YearMonth?) {
    companion object {
        private const val DAYS_IN_WEEK = 7

        fun of(month: YearMonth, days: Set<LocalDate>, today: LocalDate, firstDay: DayOfWeek): DriveCalendar {
            val blanks = (month.firstDay.dayOfWeek.isoDayNumber - firstDay.isoDayNumber).mod(DAYS_IN_WEEK)
            val cells = List<CalendarDay?>(blanks) { null } + month.days.map { CalendarDay(it, it in days) }
            val weeks = cells.chunked(DAYS_IN_WEEK).map { it + List(DAYS_IN_WEEK - it.size) { null } }
            val oldest = (days.minOrNull() ?: today).yearMonth
            return DriveCalendar(month, weeks, month.minusMonth().takeIf { month > oldest }, month.plusMonth().takeIf { month < today.yearMonth })
        }
    }
}
