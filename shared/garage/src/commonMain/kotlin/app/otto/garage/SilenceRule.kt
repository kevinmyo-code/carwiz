package app.otto.garage

import app.otto.obd.LivePid
import kotlin.time.ComparableTimeMark

class SilenceRule : DriveRule {
    override val alwaysSays = false
    override val watches = setOf(LivePid.VehicleSpeed)
    private var moving = false
    private var said = false

    override fun hear(reading: DriveReading, at: ComparableTimeMark, mayAlert: Boolean): DriveAlert? = when (reading) {
        is DriveReading.Live -> {
            reading.values[LivePid.VehicleSpeed]?.let { moving = it >= DriveLimits.MOVING_FROM_KMH }
            null
        }
        DriveReading.NoAnswer -> if (moving && !said && mayAlert) DriveAlert.CarWentSilent.also { said = true } else null
        is DriveReading.Codes -> null
    }
}
