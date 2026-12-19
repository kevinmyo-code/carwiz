package app.otto.ui

import app.otto.garage.ChartPoint
import app.otto.garage.CodeSet
import app.otto.garage.DriveDay
import app.otto.garage.DriveHistory
import app.otto.garage.DriveSample
import app.otto.garage.DriveTrend
import app.otto.garage.RecordedDrive
import app.otto.model.CarId
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.sin
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.time.toKotlinInstant
import kotlinx.datetime.LocalDate

val driveDate = LocalDate(2026, 12, 17)

fun phoneTime(hour: Int, minute: Int): Instant = LocalDateTime.of(2026, 12, 17, hour, minute).atZone(ZoneId.systemDefault()).toInstant().toKotlinInstant()

fun recordedDrive(startHour: Int, startMinute: Int, minutes: Int, trimFrom: Double, codesSet: List<CodeSet> = emptyList()): RecordedDrive {
    val sweeps = 0..minutes * 6
    fun series(value: (Int) -> Double) = sweeps.map { DriveSample(it * 10, value(it)) }
    return RecordedDrive(
        CarId("daily"),
        phoneTime(startHour, startMinute),
        phoneTime(startHour, startMinute) + minutes.minutes,
        mapOf(
            LivePid.LongTermFuelTrimBank1 to series { trimFrom + sin(it / 14.0) * 1.5 + sin(it * 1.7) * 0.4 },
            LivePid.CoolantTemperature to series { minOf(90.0, 30.0 + it) },
            LivePid.VehicleSpeed to series { 36.0 + sin(it / 5.0) * 20 },
            LivePid.ControlModuleVoltage to series { 14.1 },
        ),
        codesSet,
    )
}

val threeDrives = DriveDay(
    driveDate,
    listOf(
        recordedDrive(7, 58, 23, trimFrom = 2.0),
        recordedDrive(12, 10, 22, trimFrom = 8.0, codesSet = listOf(CodeSet(checkNotNull(DtcCode.parse("P0171")), phoneTime(12, 24)))),
        recordedDrive(17, 45, 27, trimFrom = 9.0),
    ),
    unreadable = 0,
)

private val trimByDay = listOf(0.30, 0.34, null, 0.31, 0.36, 0.28, null, 0.24, 0.27, 0.74, 0.70, 0.76, null, 0.72, 0.30, 0.26, 0.22, null, 0.25, 0.29, 0.31)

val leanTrend = DriveTrend(
    LivePid.LongTermFuelTrimBank1,
    LocalDate(2026, 11, 29),
    trimByDay.mapIndexedNotNull { day, y -> y?.let { ChartPoint(day / 20.0, it) } },
    codeSet = 10 / 20.0,
)

val shownDrives = DriveHistory.Shown(setOf(LocalDate(2026, 12, 15), LocalDate(2026, 12, 16), driveDate), threeDrives, LivePid.LongTermFuelTrimBank1)
