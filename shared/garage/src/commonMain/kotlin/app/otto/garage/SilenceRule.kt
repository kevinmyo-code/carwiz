package app.otto.garage

import app.otto.obd.LivePid
import kotlin.time.ComparableTimeMark

class SilenceRule : DriveRule {
    override val alwaysSays = false
    override val watches = setOf(LivePid.VehicleSpeed)
    private var lastAnswer: ComparableTimeMark? = null
    private var lastAtSpeed: ComparableTimeMark? = null
    private var silentSince: ComparableTimeMark? = null
    private var said = false

    override fun hear(reading: DriveReading, at: ComparableTimeMark, mayAlert: Boolean): DriveAlert? = when (reading) {
        is DriveReading.Live -> answered(reading, at)
        DriveReading.NoAnswer -> silent(at, mayAlert)
        is DriveReading.Codes -> null
    }

    private fun answered(reading: DriveReading.Live, at: ComparableTimeMark): DriveAlert? {
        reading.values[LivePid.VehicleSpeed]?.let { kmh -> lastAtSpeed = at.takeIf { kmh >= DriveLimits.SILENCE_ALERTS_FROM_KMH } }
        lastAnswer = at
        silentSince = null
        return null
    }

    private fun silent(at: ComparableTimeMark, mayAlert: Boolean): DriveAlert? {
        val began = silentSince ?: at.also { silentSince = it }
        val wentSilentAtSpeed = lastAtSpeed?.let { began - it <= DriveLimits.SILENT_WITHIN_OF_SPEED } ?: false
        val lastedTwoSweeps = lastAnswer?.let { at - it >= DriveLimits.SILENT_FOR } ?: false
        if (said || !wentSilentAtSpeed || !lastedTwoSweeps || !mayAlert) return null
        said = true
        return DriveAlert.CarWentSilent
    }
}
