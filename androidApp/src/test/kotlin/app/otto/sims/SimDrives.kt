package app.otto.sims

import app.otto.garage.CodeSet
import app.otto.garage.DriveBook
import app.otto.garage.DriveSample
import app.otto.garage.RecordedDrive
import app.otto.model.CarId
import app.otto.obd.LivePid
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

object SimDrives {
    private val livePids = mapOf(
        SimPid.EngineLoad to LivePid.EngineLoad,
        SimPid.Coolant to LivePid.CoolantTemperature,
        SimPid.ShortTrimBank1 to LivePid.ShortTermFuelTrimBank1,
        SimPid.LongTrimBank1 to LivePid.LongTermFuelTrimBank1,
        SimPid.ShortTrimBank2 to LivePid.ShortTermFuelTrimBank2,
        SimPid.LongTrimBank2 to LivePid.LongTermFuelTrimBank2,
        SimPid.Rpm to LivePid.EngineSpeed,
        SimPid.Speed to LivePid.VehicleSpeed,
        SimPid.IntakeAir to LivePid.IntakeAirTemperature,
        SimPid.Voltage to LivePid.ControlModuleVoltage,
    )

    suspend fun seed(book: DriveBook, car: CarId, drives: List<SimDrive>, now: Instant) = drives.forEach { drive ->
        val started = now - drive.daysAgo.days - drive.minutes.minutes
        val seconds = drive.minutes * SECONDS_IN_A_MINUTE
        book.save(
            RecordedDrive(
                car,
                started,
                started + drive.minutes.minutes,
                drive.readings.entries.associate { (pid, values) -> livePid(pid) to spread(values, seconds) },
                drive.codesSet.map { CodeSet(it, started + (drive.minutes / 2).minutes) },
            ),
        )
    }

    private fun livePid(pid: SimPid): LivePid = requireNotNull(livePids[pid]) { "a drive cannot record ${pid.key}; it records ${livePids.keys.joinToString { it.key }}" }

    private fun spread(values: List<Double>, seconds: Int): List<DriveSample> =
        values.mapIndexed { index, value -> DriveSample(if (values.size == 1) 0 else index * seconds / (values.size - 1), value) }

    private const val SECONDS_IN_A_MINUTE = 60
}
