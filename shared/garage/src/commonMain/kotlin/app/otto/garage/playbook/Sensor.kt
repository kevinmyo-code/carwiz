package app.otto.garage.playbook

import app.otto.obd.LivePid

private const val OPEN_CIRCUIT_CELSIUS = -40.0
private const val SHORTED_CELSIUS = 140.0

enum class Sensor(val pid: LivePid, internal val lowRail: Double, internal val highRail: Double, internal val leastRevRise: Double? = null) {
    MassAirFlow(LivePid.MassAirFlow, lowRail = 0.5, highRail = 100.0),
    IntakeAirTemperature(LivePid.IntakeAirTemperature, OPEN_CIRCUIT_CELSIUS, SHORTED_CELSIUS),
    CoolantTemperature(LivePid.CoolantTemperature, OPEN_CIRCUIT_CELSIUS, SHORTED_CELSIUS),
    Throttle(LivePid.ThrottlePosition, lowRail = 4.0, highRail = 96.0, leastRevRise = 1.0),
}
