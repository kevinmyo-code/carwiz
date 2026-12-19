package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

class DriveCalendarTest {
    private val today = LocalDate(2026, 12, 19)
    private val drove = setOf(LocalDate(2026, 11, 28), LocalDate(2026, 12, 17))

    @Test
    fun aMonthStartsOnTheChosenFirstDayOfTheWeek() {
        val monday = DriveCalendar.of(YearMonth(2026, 12), drove, today, DayOfWeek.MONDAY)
        assertEquals(LocalDate(2026, 12, 1), monday.weeks.first()[1]?.date)
        val sunday = DriveCalendar.of(YearMonth(2026, 12), drove, today, DayOfWeek.SUNDAY)
        assertEquals(LocalDate(2026, 12, 1), sunday.weeks.first()[2]?.date)
        assertEquals(listOf(7), sunday.weeks.map { it.size }.distinct())
        assertEquals(31, sunday.weeks.flatten().filterNotNull().size)
    }

    @Test
    fun onlyDaysWithDrivesCanBePicked() {
        val days = DriveCalendar.of(YearMonth(2026, 12), drove, today, DayOfWeek.MONDAY).weeks.flatten().filterNotNull()
        assertEquals(listOf(LocalDate(2026, 12, 17)), days.filter(CalendarDay::hasDrives).map(CalendarDay::date))
    }

    @Test
    fun theMonthsRunFromTheFirstDriveToToday() {
        val december = DriveCalendar.of(YearMonth(2026, 12), drove, today, DayOfWeek.MONDAY)
        assertEquals(YearMonth(2026, 11), december.earlier)
        assertEquals(null, december.later)
        val november = DriveCalendar.of(YearMonth(2026, 11), drove, today, DayOfWeek.MONDAY)
        assertEquals(null, november.earlier)
        assertEquals(YearMonth(2026, 12), november.later)
    }
}
