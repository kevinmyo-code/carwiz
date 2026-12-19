package app.otto.garage

import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import kotlin.time.Instant
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

data class DriveTrend(val reading: LivePid, val from: LocalDate, val line: List<ChartPoint>, val codeSet: Double?) {
    companion object {
        const val DAYS = 21
        const val FEWEST_DAYS = 2
    }
}

suspend fun DriveBook.trend(car: SavedCar, code: DtcCode, reading: LivePid, today: LocalDate, zone: TimeZone): DriveTrend? {
    val from = today.minus(DatePeriod(days = DriveTrend.DAYS - 1))
    val drives = drives(car.id, from.atStartOfDayIn(zone), today.plus(DatePeriod(days = 1)).atStartOfDayIn(zone)).drives
    val averages = drives.groupBy { it.started.toLocalDateTime(zone).date }
        .mapNotNull { (date, onDate) -> DriveDay(date, onDate, unreadable = 0).average(reading)?.let { date to it } }
    if (averages.size < DriveTrend.FEWEST_DAYS) return null
    val scale = ChartScale(averages.map { it.second }, reading.unit)
    val x = { date: LocalDate -> from.daysUntil(date).toDouble() / (DriveTrend.DAYS - 1) }
    val setAt = drives.flatMap(RecordedDrive::codesSet).filter { it.code == code }.maxOfOrNull(CodeSet::at) ?: car.firstSeen(code)
    val setOn = setAt?.toLocalDateTime(zone)?.date?.takeIf { it in from..today }
    return DriveTrend(reading, from, averages.map { (date, average) -> ChartPoint(x(date), scale.y(average)) }, setOn?.let(x))
}

private fun SavedCar.firstSeen(code: DtcCode): Instant? = scans.firstOrNull { scan -> scan.reads.activeCodes().any { it.code == code } }?.at
