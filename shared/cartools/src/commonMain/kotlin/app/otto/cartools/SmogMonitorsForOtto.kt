package app.otto.cartools

import app.otto.obd.CarScan
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Reading
import app.otto.voice.SmogMonitors

internal fun CarScan.smogMonitors(): SmogMonitors? = (readiness as? Reading.Read)?.value?.let { read ->
    SmogMonitors(
        supported = read.monitors.size,
        notComplete = read.monitors.filterValues { it == MonitorState.Incomplete }.keys.sorted().map { it.said },
        engineLightOn = read.checkEngineLightOn,
    )
}

private val Monitor.said: String
    get() = when (this) {
        Monitor.Misfire -> "misfire"
        Monitor.FuelSystem -> "fuel system"
        Monitor.Components -> "components"
        Monitor.Catalyst -> "catalyst"
        Monitor.HeatedCatalyst -> "heated catalyst"
        Monitor.EvaporativeSystem -> "evaporative system"
        Monitor.SecondaryAirSystem -> "secondary air"
        Monitor.OxygenSensor -> "oxygen sensor"
        Monitor.OxygenSensorHeater -> "oxygen sensor heater"
        Monitor.EgrSystem -> "EGR system"
        Monitor.NmhcCatalyst -> "NMHC catalyst"
        Monitor.NoxAftertreatment -> "NOx aftertreatment"
        Monitor.BoostPressure -> "boost pressure"
        Monitor.ExhaustGasSensor -> "exhaust gas sensor"
        Monitor.ParticulateFilter -> "particulate filter"
        Monitor.EgrVvtSystem -> "EGR and VVT system"
    }
