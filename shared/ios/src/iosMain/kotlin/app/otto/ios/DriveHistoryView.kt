package app.otto.ios

import app.otto.garage.CalendarDay
import app.otto.garage.DriveCalendar
import app.otto.garage.DriveChart
import app.otto.garage.DriveHistory
import app.otto.garage.RecordedDrive
import app.otto.garage.driveFigure
import app.otto.garage.kilometres
import app.otto.garage.readingName
import app.otto.model.Units
import app.otto.obd.LivePid
import kotlin.math.roundToInt
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

class DriveHistoryPageView internal constructor(val loading: Boolean, val day: DriveDayView?)

class DriveDayView internal constructor(
    val year: Int,
    val month: Int,
    val dayOfMonth: Int,
    val drives: List<DriveRowView>,
    val readings: List<ReadingChipView>,
    val average: DriveFigureView?,
    val chart: DriveChartView?,
    val unreadable: Int,
    val distanceSymbol: String,
)

class ReadingChipView internal constructor(internal val pid: LivePid, val key: String, val name: String, val picked: Boolean)

class DriveFigureView internal constructor(val value: String, val unit: String)

class DriveChartView internal constructor(val lines: List<List<ChartPointView>>, val marks: List<Double>, val tickSeconds: List<Double>)

class ChartPointView internal constructor(val x: Double, val y: Double)

class DriveRowView internal constructor(val key: String, val startedSeconds: Double, val endedSeconds: Double, val minutes: Int, val distance: Int, val codesSet: List<CodeSetView>)

class CodeSetView internal constructor(val code: String, val atSeconds: Double)

class DriveCalendarView internal constructor(val year: Int, val month: Int, val weeks: List<List<CalendarCellView>>, val earlier: Boolean, val later: Boolean)

sealed class CalendarCellView

object BlankCellView : CalendarCellView()

class CalendarDayView internal constructor(
    internal val date: LocalDate,
    val year: Int,
    val month: Int,
    val dayOfMonth: Int,
    val hasDrives: Boolean,
    val picked: Boolean,
) : CalendarCellView()

internal fun pageView(history: DriveHistory, units: Units): DriveHistoryPageView = when (history) {
    DriveHistory.Loading -> DriveHistoryPageView(loading = true, day = null)
    DriveHistory.NoDrives -> DriveHistoryPageView(loading = false, day = null)
    is DriveHistory.Shown -> DriveHistoryPageView(loading = false, day = dayView(history, units))
}

internal fun calendarView(calendar: DriveCalendar, picked: LocalDate): DriveCalendarView = DriveCalendarView(
    calendar.month.year,
    calendar.month.month.number,
    calendar.weeks.map { week -> week.map { day -> day?.let { cellView(it, picked) } ?: BlankCellView } },
    earlier = calendar.earlier != null,
    later = calendar.later != null,
)

private fun cellView(day: CalendarDay, picked: LocalDate): CalendarCellView = CalendarDayView(day.date, day.date.year, day.date.month.number, day.date.day, day.hasDrives, day.date == picked)

private fun dayView(history: DriveHistory.Shown, units: Units): DriveDayView {
    val day = history.day
    return DriveDayView(
        day.date.year,
        day.date.month.number,
        day.date.day,
        day.drives.map { rowView(it, units) },
        day.readings.map { ReadingChipView(it, it.name, readingName(it), it == history.reading) },
        history.reading?.let { reading -> day.average(reading)?.let { driveFigure(reading, it, units) } }?.let { DriveFigureView(it.value, it.unit) },
        history.chart?.let(::chartView),
        day.unreadable,
        units.distance.symbol,
    )
}

private fun chartView(chart: DriveChart): DriveChartView = DriveChartView(
    chart.lines.map { line -> line.map { ChartPointView(it.x, it.y) } },
    chart.marks.map { it.x },
    chart.ticks.map(::seconds),
)

private fun rowView(drive: RecordedDrive, units: Units): DriveRowView = DriveRowView(
    "${drive.started.epochSeconds}",
    seconds(drive.started),
    seconds(drive.ended),
    (drive.ended - drive.started).inWholeMinutes.toInt(),
    units.distance.fromKilometres(drive.kilometres).roundToInt(),
    drive.codesSet.map { CodeSetView(it.code.value, seconds(it.at)) },
)

private fun seconds(at: Instant): Double = at.epochSeconds.toDouble()
