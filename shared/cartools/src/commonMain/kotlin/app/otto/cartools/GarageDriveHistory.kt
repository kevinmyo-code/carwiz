package app.otto.cartools

import app.otto.garage.DriveBook
import app.otto.garage.DriveDay
import app.otto.garage.DriveSample
import app.otto.garage.RecordedDrive
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.voice.CodeSetOn
import app.otto.voice.DriveHistoryBook
import app.otto.voice.DrivenDay
import app.otto.voice.ReadingSpread
import app.otto.voice.RecordedDrives
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

class GarageDriveHistory(
    private val drives: DriveBook,
    private val ownCar: () -> CarId?,
    private val units: () -> Units,
    private val now: () -> Instant,
    private val zone: () -> TimeZone,
) : DriveHistoryBook {
    override suspend fun lastDays(days: Int): RecordedDrives {
        val car = ownCar() ?: return RecordedDrives.NoCar
        val zone = zone()
        val today = now().toLocalDateTime(zone).date
        val from = today.minus(DatePeriod(days = days - 1)).atStartOfDayIn(zone)
        val read = drives.drives(car, from, today.plus(DatePeriod(days = 1)).atStartOfDayIn(zone))
        val driven = read.drives.groupBy { it.started.toLocalDateTime(zone).date }
            .map { (date, onDate) -> drivenDay(DriveDay(date, onDate, unreadable = 0)) }
            .sortedByDescending(DrivenDay::date)
        return when {
            driven.isNotEmpty() -> RecordedDrives.Recorded(days, driven, read.unreadable)
            read.unreadable > 0 -> RecordedDrives.NoneReadable(days, read.unreadable)
            else -> RecordedDrives.NoneRecorded(days)
        }
    }

    private fun drivenDay(day: DriveDay) = DrivenDay(
        date = day.date,
        drives = day.drives.size,
        driven = day.drives.fold(Duration.ZERO) { total, drive -> total + (drive.ended - drive.started) },
        readings = day.readings.map { spread(it, day.drives) },
        codesSet = day.drives.flatMap(RecordedDrive::codesSet).sortedBy { it.at }.map { CodeSetOn(it.code.value, it.at) },
    )

    private fun spread(pid: LivePid, drives: List<RecordedDrive>): ReadingSpread {
        val shown = pid.unit.shownIn(units())
        val read = drives.flatMap { it.readings[pid].orEmpty() }.map { it.value }
        val values = read.map(shown::of)
        return ReadingSpread(
            pid.labelIn(OxygenSensorLayout.Unknown),
            shown.symbol,
            shown.decimals,
            values.min(),
            values.average(),
            values.max(),
            shown.signed,
            averageMeans = pid.trimMeaning(read.average()),
        )
    }
}
