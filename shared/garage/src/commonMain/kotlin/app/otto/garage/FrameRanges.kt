package app.otto.garage

import app.otto.garage.playbook.ThermostatOpening
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.MakerFamily
import app.otto.obd.Reading

enum class FrameCondition { Idle, Driving, Unknown }

class FrameRange internal constructor(
    val scale: ClosedFloatingPointRange<Double>,
    private val idle: ClosedFloatingPointRange<Double>?,
    private val driving: ClosedFloatingPointRange<Double>?,
) {
    fun normalAt(condition: FrameCondition): ClosedFloatingPointRange<Double>? = when (condition) {
        FrameCondition.Idle -> idle
        FrameCondition.Driving -> driving
        FrameCondition.Unknown -> idle?.takeIf { it == driving }
    }
}

private fun always(scale: ClosedFloatingPointRange<Double>, normal: ClosedFloatingPointRange<Double>) = FrameRange(scale, normal, normal)

private fun atIdle(scale: ClosedFloatingPointRange<Double>, normal: ClosedFloatingPointRange<Double>) = FrameRange(scale, normal, null)

private fun noNormal(scale: ClosedFloatingPointRange<Double>) = FrameRange(scale, null, null)

private val FUEL_TRIM = always(scale = -25.0..25.0, normal = -10.0..10.0)
private val ENGINE_SPEED = atIdle(scale = 0.0..7000.0, normal = 600.0..1000.0)
private val ENGINE_LOAD = atIdle(scale = 0.0..100.0, normal = 15.0..40.0)
private val MASS_AIR_FLOW = atIdle(scale = 0.0..50.0, normal = 2.0..7.0)
private val VEHICLE_SPEED = noNormal(scale = 0.0..200.0)
private val INTAKE_AIR = noNormal(scale = -40.0..80.0)
private val PERCENT = noNormal(scale = 0.0..100.0)
private val TIMING_ADVANCE = atIdle(scale = -10.0..50.0, normal = 0.0..20.0)
private val NARROWBAND_VOLTS = always(scale = 0.0..1.1, normal = 0.1..0.9)
private val WIDEBAND_LAMBDA = atIdle(scale = 0.6..1.4, normal = 0.97..1.03)
private val MODULE_VOLTAGE = noNormal(scale = 10.0..16.0)

private const val COOLANT_NORMAL_FROM = 80.0
private const val COOLANT_NORMAL_TO = 105.0
private const val BMW_ECONOMY_COOLANT = 112.0

private fun coolant(make: String?) = always(
    scale = 0.0..130.0,
    normal = minOf(COOLANT_NORMAL_FROM, ThermostatOpening.of(make).celsius.start)..
        if (MakerFamily.of(make) == MakerFamily.Bmw) BMW_ECONOMY_COOLANT else COOLANT_NORMAL_TO,
)

fun LivePid.frameRange(make: String?): FrameRange = when (this) {
    LivePid.LongTermFuelTrimBank1, LivePid.LongTermFuelTrimBank2,
    LivePid.ShortTermFuelTrimBank1, LivePid.ShortTermFuelTrimBank2,
    -> FUEL_TRIM
    LivePid.CoolantTemperature -> coolant(make)
    LivePid.EngineSpeed -> ENGINE_SPEED
    LivePid.EngineLoad -> ENGINE_LOAD
    LivePid.MassAirFlow -> MASS_AIR_FLOW
    LivePid.VehicleSpeed -> VEHICLE_SPEED
    LivePid.IntakeAirTemperature -> INTAKE_AIR
    LivePid.ThrottlePosition, LivePid.FuelLevel -> PERCENT
    LivePid.TimingAdvance -> TIMING_ADVANCE
    LivePid.OxygenSensor1, LivePid.OxygenSensor2, LivePid.OxygenSensor3, LivePid.OxygenSensor4,
    LivePid.OxygenSensor5, LivePid.OxygenSensor6, LivePid.OxygenSensor7, LivePid.OxygenSensor8,
    -> NARROWBAND_VOLTS
    LivePid.WidebandSensor1, LivePid.WidebandSensor2, LivePid.WidebandSensor3, LivePid.WidebandSensor4,
    LivePid.WidebandSensor5, LivePid.WidebandSensor6, LivePid.WidebandSensor7, LivePid.WidebandSensor8,
    LivePid.WidebandCurrentSensor1, LivePid.WidebandCurrentSensor2, LivePid.WidebandCurrentSensor3, LivePid.WidebandCurrentSensor4,
    LivePid.WidebandCurrentSensor5, LivePid.WidebandCurrentSensor6, LivePid.WidebandCurrentSensor7, LivePid.WidebandCurrentSensor8,
    -> WIDEBAND_LAMBDA
    LivePid.ControlModuleVoltage -> MODULE_VOLTAGE
}

private const val IDLE_BELOW_RPM = 1100.0

val FreezeFrame.Stored.condition: FrameCondition
    get() {
        read(LivePid.VehicleSpeed)?.let { return if (it > 0) FrameCondition.Driving else FrameCondition.Idle }
        read(LivePid.EngineSpeed)?.let { return if (it < IDLE_BELOW_RPM) FrameCondition.Idle else FrameCondition.Driving }
        return FrameCondition.Unknown
    }

private fun FreezeFrame.Stored.read(pid: LivePid): Double? = (values[pid] as? Reading.Read)?.value
