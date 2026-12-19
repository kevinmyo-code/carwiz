package app.otto.ios

import app.otto.garage.DriveBook
import app.otto.garage.DriveCalendar
import app.otto.garage.DriveHistory
import app.otto.garage.DriveHistoryPage
import app.otto.model.CarId
import app.otto.model.Units
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.todayIn

class OpenDriveHistory internal constructor(book: DriveBook, car: CarId, units: Units, private val scope: CoroutineScope, onChange: (DriveHistoryPageView) -> Unit) {
    private val page = DriveHistoryPage(book, car, TimeZone::currentSystemDefault, scope)

    init {
        scope.launch { page.state.collect { onChange(pageView(it, units)) } }
    }

    fun pickDay(day: CalendarDayView) = page.pick(day.date)

    fun pickReading(chip: ReadingChipView) = page.pick(chip.pid)

    fun calendar(year: Int, month: Int, firstWeekday: Int): DriveCalendarView? {
        val shown = page.state.value as? DriveHistory.Shown ?: return null
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        return calendarView(DriveCalendar.of(YearMonth(year, month), shown.days, today, appleWeekday(firstWeekday)), shown.day.date)
    }

    fun close() = scope.cancel()
}

private const val DAYS_IN_WEEK = 7

private fun appleWeekday(weekday: Int): DayOfWeek = DayOfWeek((weekday + DAYS_IN_WEEK - 2) % DAYS_IN_WEEK + 1)
