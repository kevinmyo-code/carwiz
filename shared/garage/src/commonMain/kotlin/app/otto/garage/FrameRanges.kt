package app.otto.garage

import app.otto.garage.playbook.LiveTest
import app.otto.garage.playbook.TYPICAL_IDLE_FROM_RPM
import app.otto.garage.playbook.TYPICAL_IDLE_TO_RPM
import app.otto.garage.playbook.ThermostatOpening
import app.otto.model.Fuel
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.MakerFamily
import app.otto.obd.Reading

enum class FrameCondition { Idle, Driving, Unknown }

class FrameRange internal constructor(
    val scale: ClosedFloatingPointRange<Double>,
    private val normal: ClosedFloatingPointRange<Double>?,
    private val onlyAtWarmGasolineIdle: Boolean,
) {
    fun normalFor(readings: Map<LivePid, Reading<Double>>, fuel: Fuel?): ClosedFloatingPointRange<Double>? =
        normal.takeIf { !onlyAtWarmGasolineIdle || (readings.isWarmIdle && fuel !in IDLES_ANOTHER_WAY) }
}

private val IDLES_ANOTHER_WAY = setOf(Fuel.Diesel, Fuel.Hybrid, Fuel.PlugInHybrid)

private fun always(scale: ClosedFloatingPointRange<Double>, normal: ClosedFloatingPointRange<Double>) =
    FrameRange(scale, normal, onlyAtWarmGasolineIdle = false)

private fun atIdle(scale: ClosedFloatingPointRange<Double>, normal: ClosedFloatingPointRange<Double>) =
    FrameRange(scale, normal, onlyAtWarmGasolineIdle = true)

private fun noNormal(scale: ClosedFloatingPointRange<Double>) = FrameRange(scale, normal = null, onlyAtWarmGasolineIdle = false)

private val FUEL_TRIM = always(scale = -25.0..25.0, normal = -10.0..10.0)
private val ENGINE_SPEED = atIdle(scale = 0.0..7000.0, normal = TYPICAL_IDLE_FROM_RPM.toDouble()..TYPICAL_IDLE_TO_RPM.toDouble())
private val ENGINE_LOAD = atIdle(scale = 0.0..100.0, normal = 1.0..40.5)
private val MASS_AIR_FLOW = atIdle(scale = 0.0..50.0, normal = 1.0..9.0)
private val VEHICLE_SPEED = noNormal(scale = 0.0..200.0)
private val INTAKE_AIR = noNormal(scale = -40.0..80.0)
private val PERCENT = noNormal(scale = 0.0..100.0)
private val TIMING_ADVANCE = atIdle(scale = -10.0..50.0, normal = 0.0..20.0)
private val NARROWBAND_VOLTS = always(scale = 0.0..1.1, normal = 0.0..1.0)
private val WIDEBAND_LAMBDA = atIdle(scale = 0.6..1.4, normal = 0.8..1.2)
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

val FreezeFrame.Stored.condition: FrameCondition get() = values.condition

private val Map<LivePid, Reading<Double>>.condition: FrameCondition
    get() {
        val vehicleSpeed = read(LivePid.VehicleSpeed)
        val engineSpeed = read(LivePid.EngineSpeed)
        return when {
            vehicleSpeed != null && vehicleSpeed > 0 -> FrameCondition.Driving
            engineSpeed == 0.0 -> FrameCondition.Unknown
            vehicleSpeed != null -> FrameCondition.Idle
            engineSpeed == null -> FrameCondition.Unknown
            engineSpeed < IDLE_BELOW_RPM -> FrameCondition.Idle
            else -> FrameCondition.Driving
        }
    }

private val Map<LivePid, Reading<Double>>.isWarmIdle: Boolean
    get() {
        val coolant = read(LivePid.CoolantTemperature)
        return condition == FrameCondition.Idle && (coolant == null || coolant >= LiveTest.WARM_AT_LEAST_CELSIUS)
    }

private fun Map<LivePid, Reading<Double>>.read(pid: LivePid): Double? = (this[pid] as? Reading.Read)?.value
