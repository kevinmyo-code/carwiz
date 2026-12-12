package app.otto.obd

enum class LiveUnit(val symbol: String, val decimals: Int) {
    Percent("%", 1),
    Celsius("°C", 0),
    Rpm("rpm", 0),
    KmPerHour("km/h", 0),
    DegreesBeforeTopDeadCentre("° before top dead centre", 1),
    GramsPerSecond("g/s", 1),
    Volts("V", 2),
}

enum class LivePid(
    internal val pid: Int,
    val label: String,
    val unit: LiveUnit,
    private val dataBytes: Int,
    private val formula: (List<Int>) -> Double,
) {
    EngineLoad(0x04, "engine load", LiveUnit.Percent, 1, ::percent),
    CoolantTemperature(0x05, "coolant temperature", LiveUnit.Celsius, 1, ::temperature),
    ShortTermFuelTrimBank1(0x06, "short term fuel trim bank 1", LiveUnit.Percent, 1, ::fuelTrim),
    LongTermFuelTrimBank1(0x07, "long term fuel trim bank 1", LiveUnit.Percent, 1, ::fuelTrim),
    ShortTermFuelTrimBank2(0x08, "short term fuel trim bank 2", LiveUnit.Percent, 1, ::fuelTrim),
    LongTermFuelTrimBank2(0x09, "long term fuel trim bank 2", LiveUnit.Percent, 1, ::fuelTrim),
    EngineSpeed(0x0C, "engine speed", LiveUnit.Rpm, 2, { word(it) / 4.0 }),
    VehicleSpeed(0x0D, "vehicle speed", LiveUnit.KmPerHour, 1, { it[0].toDouble() }),
    TimingAdvance(0x0E, "timing advance", LiveUnit.DegreesBeforeTopDeadCentre, 1, { it[0] / 2.0 - 64 }),
    IntakeAirTemperature(0x0F, "intake air temperature", LiveUnit.Celsius, 1, ::temperature),
    MassAirFlow(0x10, "mass air flow", LiveUnit.GramsPerSecond, 2, { word(it) / 100.0 }),
    ThrottlePosition(0x11, "throttle position", LiveUnit.Percent, 1, ::percent),
    OxygenSensorBank1Sensor1(0x14, "oxygen sensor bank 1 sensor 1", LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensorBank1Sensor2(0x15, "oxygen sensor bank 1 sensor 2", LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensorBank1Sensor3(0x16, "oxygen sensor bank 1 sensor 3", LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensorBank1Sensor4(0x17, "oxygen sensor bank 1 sensor 4", LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensorBank2Sensor1(0x18, "oxygen sensor bank 2 sensor 1", LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensorBank2Sensor2(0x19, "oxygen sensor bank 2 sensor 2", LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensorBank2Sensor3(0x1A, "oxygen sensor bank 2 sensor 3", LiveUnit.Volts, 2, ::oxygenVolts),
    OxygenSensorBank2Sensor4(0x1B, "oxygen sensor bank 2 sensor 4", LiveUnit.Volts, 2, ::oxygenVolts),
    FuelLevel(0x2F, "fuel level", LiveUnit.Percent, 1, ::percent),
    ControlModuleVoltage(0x42, "control module voltage", LiveUnit.Volts, 2, { word(it) / 1000.0 }),
    ;

    internal fun valueIn(message: List<Int>): Double? {
        val data = message.drop(2)
        return if (data.size < dataBytes) null else formula(data)
    }
}

private fun percent(data: List<Int>): Double = data[0] * 100.0 / 255

private fun temperature(data: List<Int>): Double = data[0] - 40.0

private fun fuelTrim(data: List<Int>): Double = (data[0] - 128) * 100.0 / 128

private fun oxygenVolts(data: List<Int>): Double = data[0] / 200.0

private fun word(data: List<Int>): Int = 256 * data[0] + data[1]
