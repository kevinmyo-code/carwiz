package app.otto.obd

enum class LivePid(
    internal val pid: Int,
    internal val naming: LiveNaming,
    val unit: LiveUnit,
    private val dataBytes: Int,
    private val formula: (List<Int>) -> Double,
) {
    EngineLoad(0x04, Named("engine load", "engine load"), LiveUnit.Percent, 1, ::percent),
    CoolantTemperature(0x05, Named("coolant temperature", "coolant"), LiveUnit.Temperature, 1, ::temperature),
    ShortTermFuelTrimBank1(0x06, Named("short term fuel trim bank 1", "short trim, bank 1"), LiveUnit.FuelTrim, 1, ::fuelTrim),
    LongTermFuelTrimBank1(0x07, Named("long term fuel trim bank 1", "long trim, bank 1"), LiveUnit.FuelTrim, 1, ::fuelTrim),
    ShortTermFuelTrimBank2(0x08, Named("short term fuel trim bank 2", "short trim, bank 2"), LiveUnit.FuelTrim, 1, ::fuelTrim),
    LongTermFuelTrimBank2(0x09, Named("long term fuel trim bank 2", "long trim, bank 2"), LiveUnit.FuelTrim, 1, ::fuelTrim),
    EngineSpeed(0x0C, Named("engine speed", "engine speed"), LiveUnit.Rpm, 2, { word(it) / 4.0 }),
    VehicleSpeed(0x0D, Named("vehicle speed", "speed"), LiveUnit.Speed, 1, { it[0].toDouble() }),
    TimingAdvance(0x0E, Named("timing advance", "timing advance"), LiveUnit.DegreesBeforeTopDeadCentre, 1, { it[0] / 2.0 - 64 }),
    IntakeAirTemperature(0x0F, Named("intake air temperature", "intake air"), LiveUnit.Temperature, 1, ::temperature),
    MassAirFlow(0x10, Named("mass air flow", "air flow"), LiveUnit.GramsPerSecond, 2, { word(it) / 100.0 }),
    ThrottlePosition(0x11, Named("throttle position", "throttle"), LiveUnit.Percent, 1, ::percent),
    OxygenSensor1(0x14, OxygenSensorAt(0, OxygenSignal.Volts), LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensor2(0x15, OxygenSensorAt(1, OxygenSignal.Volts), LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensor3(0x16, OxygenSensorAt(2, OxygenSignal.Volts), LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensor4(0x17, OxygenSensorAt(3, OxygenSignal.Volts), LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensor5(0x18, OxygenSensorAt(4, OxygenSignal.Volts), LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensor6(0x19, OxygenSensorAt(5, OxygenSignal.Volts), LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensor7(0x1A, OxygenSensorAt(6, OxygenSignal.Volts), LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensor8(0x1B, OxygenSensorAt(7, OxygenSignal.Volts), LiveUnit.Volts, 2, ::oxygenVolts),
    WidebandSensor1(0x24, OxygenSensorAt(0, OxygenSignal.Lambda), LiveUnit.Lambda, 4, ::lambda),
    WidebandSensor2(0x25, OxygenSensorAt(1, OxygenSignal.Lambda), LiveUnit.Lambda, 4, ::lambda),
    WidebandSensor3(0x26, OxygenSensorAt(2, OxygenSignal.Lambda), LiveUnit.Lambda, 4, ::lambda),
    WidebandSensor4(0x27, OxygenSensorAt(3, OxygenSignal.Lambda), LiveUnit.Lambda, 4, ::lambda),
    WidebandSensor5(0x28, OxygenSensorAt(4, OxygenSignal.Lambda), LiveUnit.Lambda, 4, ::lambda),
    WidebandSensor6(0x29, OxygenSensorAt(5, OxygenSignal.Lambda), LiveUnit.Lambda, 4, ::lambda),
    WidebandSensor7(0x2A, OxygenSensorAt(6, OxygenSignal.Lambda), LiveUnit.Lambda, 4, ::lambda),
    WidebandSensor8(0x2B, OxygenSensorAt(7, OxygenSignal.Lambda), LiveUnit.Lambda, 4, ::lambda),
    FuelLevel(0x2F, Named("fuel level", "fuel level"), LiveUnit.Percent, 1, ::percent),
    WidebandCurrentSensor1(0x34, OxygenSensorAt(0, OxygenSignal.Lambda), LiveUnit.Lambda, 4, ::lambda),
    WidebandCurrentSensor2(0x35, OxygenSensorAt(1, OxygenSignal.Lambda), LiveUnit.Lambda, 4, ::lambda),
    WidebandCurrentSensor3(0x36, OxygenSensorAt(2, OxygenSignal.Lambda), LiveUnit.Lambda, 4, ::lambda),
    WidebandCurrentSensor4(0x37, OxygenSensorAt(3, OxygenSignal.Lambda), LiveUnit.Lambda, 4, ::lambda),
    WidebandCurrentSensor5(0x38, OxygenSensorAt(4, OxygenSignal.Lambda), LiveUnit.Lambda, 4, ::lambda),
    WidebandCurrentSensor6(0x39, OxygenSensorAt(5, OxygenSignal.Lambda), LiveUnit.Lambda, 4, ::lambda),
    WidebandCurrentSensor7(0x3A, OxygenSensorAt(6, OxygenSignal.Lambda), LiveUnit.Lambda, 4, ::lambda),
    WidebandCurrentSensor8(0x3B, OxygenSensorAt(7, OxygenSignal.Lambda), LiveUnit.Lambda, 4, ::lambda),
    ControlModuleVoltage(0x42, Named("control module voltage", "voltage"), LiveUnit.Volts, 2, { word(it) / 1000.0 }),
    ;

    fun labelIn(oxygenSensors: OxygenSensorLayout): String = naming.labelIn(oxygenSensors)

    fun shortLabelIn(oxygenSensors: OxygenSensorLayout): String = naming.shortLabelIn(oxygenSensors)

    internal fun valueIn(data: List<Int>): Double? = if (data.size < dataBytes) null else formula(data)
}

internal sealed interface LiveNaming {
    fun labelIn(oxygenSensors: OxygenSensorLayout): String

    fun shortLabelIn(oxygenSensors: OxygenSensorLayout): String
}

internal class Named(private val label: String, private val short: String) : LiveNaming {
    override fun labelIn(oxygenSensors: OxygenSensorLayout) = label

    override fun shortLabelIn(oxygenSensors: OxygenSensorLayout) = short
}

internal class OxygenSensorAt(val position: Int, val signal: OxygenSignal) : LiveNaming {
    override fun labelIn(oxygenSensors: OxygenSensorLayout) = oxygenSensors.sensorName(position) + signal.suffix

    override fun shortLabelIn(oxygenSensors: OxygenSensorLayout) = signal.short + oxygenSensors.shortSensorName(position)
}

internal enum class OxygenSignal(val suffix: String, val short: String) { Volts("", "O2 "), Lambda(" lambda", "lambda ") }

private fun percent(data: List<Int>): Double = data[0] * 100.0 / 255

private fun temperature(data: List<Int>): Double = data[0] - 40.0

private fun fuelTrim(data: List<Int>): Double = (data[0] - 128) * 100.0 / 128

private fun oxygenVolts(data: List<Int>): Double = data[0] / 200.0

private fun lambda(data: List<Int>): Double = word(data) * 2.0 / 65_536

private fun word(data: List<Int>): Int = 256 * data[0] + data[1]
