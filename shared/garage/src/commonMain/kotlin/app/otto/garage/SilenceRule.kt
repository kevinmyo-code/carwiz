package app.otto.garage

import app.otto.obd.LivePid
import kotlin.time.ComparableTimeMark

class SilenceRule : DriveRule {
    override val alwaysSays = false
    override val watches = setOf(LivePid.VehicleSpeed)
    private var lastMoving: ComparableTimeMark? = null
    private var owed = false
    private var said = false

    override fun hear(reading: DriveReading, at: ComparableTimeMark, mayAlert: Boolean): DriveAlert? = when (reading) {
        is DriveReading.Live -> {
            reading.values[LivePid.VehicleSpeed]?.let { kmh -> lastMoving = at.takeIf { kmh >= DriveLimits.MOVING_FROM_KMH } }
            owed = false
            null
        }
        DriveReading.NoAnswer -> {
            if (movedLately(at)) owed = true
            if (owed && !said && mayAlert) DriveAlert.CarWentSilent.also { said = true } else null
        }
        is DriveReading.Codes -> null
    }

    private fun movedLately(at: ComparableTimeMark): Boolean = lastMoving?.let { at - it <= DriveLimits.SILENT_WITHIN_OF_MOVING } ?: false
}
