package app.otto.garage

import app.otto.obd.LivePid
import kotlin.time.ComparableTimeMark

class HeatRule : DriveRule {
    override val alwaysSays = true
    override val watches = setOf(LivePid.CoolantTemperature)
    private var hot = false

    override fun hear(reading: DriveReading, at: ComparableTimeMark, mayAlert: Boolean): DriveAlert? {
        val celsius = (reading as? DriveReading.Live)?.values?.get(LivePid.CoolantTemperature) ?: return null
        if (hot) {
            if (celsius < DriveLimits.COOLED_BELOW_CELSIUS) hot = false
            return null
        }
        if (celsius < DriveLimits.HOT_FROM_CELSIUS || !mayAlert) return null
        hot = true
        return DriveAlert.Overheating(celsius)
    }
}
