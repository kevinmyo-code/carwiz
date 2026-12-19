package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.LivePid
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

data class DriveDay(val date: LocalDate, val drives: List<RecordedDrive>, val unreadable: Int) {
    val readings: List<LivePid> = SHOWN_IN_ORDER.filter { pid -> drives.any { it.readings[pid].orEmpty().isNotEmpty() } }

    fun average(pid: LivePid): Double? = drives.flatMap { it.readings[pid].orEmpty() }.takeIf { it.isNotEmpty() }?.map(DriveSample::value)?.average()

    companion object {
        val SHOWN_IN_ORDER = listOf(
            LivePid.LongTermFuelTrimBank1,
            LivePid.LongTermFuelTrimBank2,
            LivePid.ShortTermFuelTrimBank1,
            LivePid.ShortTermFuelTrimBank2,
            LivePid.CoolantTemperature,
            LivePid.VehicleSpeed,
            LivePid.ControlModuleVoltage,
        )
    }
}

suspend fun DriveBook.daysWithDrives(car: CarId, zone: TimeZone): Set<LocalDate> =
    startTimes(car).map { it.toLocalDateTime(zone).date }.toSet()

suspend fun DriveBook.day(car: CarId, date: LocalDate, zone: TimeZone): DriveDay {
    val read = drives(car, date.atStartOfDayIn(zone), date.plus(DatePeriod(days = 1)).atStartOfDayIn(zone))
    return DriveDay(date, read.drives, read.unreadable)
}
