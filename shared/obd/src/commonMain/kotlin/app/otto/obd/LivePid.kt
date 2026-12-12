package app.otto.obd

enum class LiveUnit(val symbol: String, val decimals: Int) {
    Percent("%", 1),
    Celsius("°C", 0),
    Rpm("rpm", 0),
    MilesPerHour("mph", 0),
    DegreesBeforeTopDeadCentre("° before top dead centre", 1),
    GramsPerSecond("g/s", 1),
    Volts("V", 2),
}

enum class LivePid(
    internal val pid: Int,
    private val naming: LiveNaming,
    val unit: LiveUnit,
    private val dataBytes: Int,
    private val formula: (List<Int>) -> Double,
) {
    EngineLoad(0x04, Named("engine load"), LiveUnit.Percent, 1, ::percent),
    CoolantTemperature(0x05, Named("coolant temperature"), LiveUnit.Celsius, 1, ::temperature),
    ShortTermFuelTrimBank1(0x06, Named("short term fuel trim bank 1"), LiveUnit.Percent, 1, ::fuelTrim),
    LongTermFuelTrimBank1(0x07, Named("long term fuel trim bank 1"), LiveUnit.Percent, 1, ::fuelTrim),
    ShortTermFuelTrimBank2(0x08, Named("short term fuel trim bank 2"), LiveUnit.Percent, 1, ::fuelTrim),
    LongTermFuelTrimBank2(0x09, Named("long term fuel trim bank 2"), LiveUnit.Percent, 1, ::fuelTrim),
    EngineSpeed(0x0C, Named("engine speed"), LiveUnit.Rpm, 2, { word(it) / 4.0 }),
    VehicleSpeed(0x0D, Named("vehicle speed"), LiveUnit.MilesPerHour, 1, ::milesPerHour),
    TimingAdvance(0x0E, Named("timing advance"), LiveUnit.DegreesBeforeTopDeadCentre, 1, { it[0] / 2.0 - 64 }),
    IntakeAirTemperature(0x0F, Named("intake air temperature"), LiveUnit.Celsius, 1, ::temperature),
    MassAirFlow(0x10, Named("mass air flow"), LiveUnit.GramsPerSecond, 2, { word(it) / 100.0 }),
    ThrottlePosition(0x11, Named("throttle position"), LiveUnit.Percent, 1, ::percent),
    OxygenSensor1(0x14, OxygenSensorAt(0), LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensor2(0x15, OxygenSensorAt(1), LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensor3(0x16, OxygenSensorAt(2), LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensor4(0x17, OxygenSensorAt(3), LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensor5(0x18, OxygenSensorAt(4), LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensor6(0x19, OxygenSensorAt(5), LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensor7(0x1A, OxygenSensorAt(6), LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensor8(0x1B, OxygenSensorAt(7), LiveUnit.Volts, 2, ::oxygenVolts),
    FuelLevel(0x2F, Named("fuel level"), LiveUnit.Percent, 1, ::percent),
    ControlModuleVoltage(0x42, Named("control module voltage"), LiveUnit.Volts, 2, { word(it) / 1000.0 }),
    ;

    fun labelIn(oxygenSensors: OxygenSensorLayout): String = naming.labelIn(oxygenSensors)

    internal fun valueIn(message: List<Int>): Double? {
        val data = message.drop(2)
        return if (data.size < dataBytes) null else formula(data)
    }
}

internal sealed interface LiveNaming {
    fun labelIn(oxygenSensors: OxygenSensorLayout): String
}

internal class Named(private val label: String) : LiveNaming {
    override fun labelIn(oxygenSensors: OxygenSensorLayout) = label
}

internal class OxygenSensorAt(private val position: Int) : LiveNaming {
    override fun labelIn(oxygenSensors: OxygenSensorLayout) = oxygenSensors.sensorName(position)
}

private const val KILOMETRES_PER_MILE = 1.609344

private fun milesPerHour(data: List<Int>): Double = data[0] / KILOMETRES_PER_MILE

private fun percent(data: List<Int>): Double = data[0] * 100.0 / 255

private fun temperature(data: List<Int>): Double = data[0] - 40.0

private fun fuelTrim(data: List<Int>): Double = (data[0] - 128) * 100.0 / 128

private fun oxygenVolts(data: List<Int>): Double = data[0] / 200.0

private fun word(data: List<Int>): Int = 256 * data[0] + data[1]
