package app.otto.garage

import app.otto.obd.LivePid

sealed interface EngineHeat {
    data object NotRead : EngineHeat
    data object Cool : EngineHeat
    data class Hot(val celsius: Double) : EngineHeat

    fun after(reading: DriveReading): EngineHeat {
        val celsius = (reading as? DriveReading.Live)?.values?.get(LivePid.CoolantTemperature) ?: return this
        return when {
            celsius >= DriveLimits.HOT_FROM_CELSIUS -> Hot(celsius)
            celsius < DriveLimits.COOLED_BELOW_CELSIUS -> Cool
            this is Hot -> Hot(celsius)
            else -> this
        }
    }
}
