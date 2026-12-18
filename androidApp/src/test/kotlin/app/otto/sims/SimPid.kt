package app.otto.sims

import kotlin.math.roundToInt

enum class SimPid(val key: String, val pid: Int, private val encode: (Double) -> List<Int>) {
    EngineLoad("engine_load_percent", 0x04, { listOf(percent(it)) }),
    Coolant("coolant_c", 0x05, { listOf(celsius(it)) }),
    ShortTrimBank1("short_trim_bank1_percent", 0x06, { listOf(trim(it)) }),
    LongTrimBank1("long_trim_bank1_percent", 0x07, { listOf(trim(it)) }),
    ShortTrimBank2("short_trim_bank2_percent", 0x08, { listOf(trim(it)) }),
    LongTrimBank2("long_trim_bank2_percent", 0x09, { listOf(trim(it)) }),
    Rpm("rpm", 0x0C, { word((it * 4).roundToInt()) }),
    Speed("speed_kmh", 0x0D, { listOf(byte(it.roundToInt())) }),
    Timing("timing_advance_degrees", 0x0E, { listOf(byte(((it + 64) * 2).roundToInt())) }),
    IntakeAir("intake_air_c", 0x0F, { listOf(celsius(it)) }),
    AirFlow("mass_air_flow_gps", 0x10, { word((it * 100).roundToInt()) }),
    Throttle("throttle_percent", 0x11, { listOf(percent(it)) }),
    OxygenBank1Sensor1("oxygen_bank1_sensor1_volts", 0x14, { listOf(byte((it * 200).roundToInt()), NO_TRIM) }),
    OxygenBank1Sensor2("oxygen_bank1_sensor2_volts", 0x15, { listOf(byte((it * 200).roundToInt()), NO_TRIM) }),
    WidebandBank1Sensor1("wideband_bank1_sensor1_lambda", 0x24, { word((it * 32_768).roundToInt()) + SENSOR_VOLTS_UNUSED }),
    FuelLevel("fuel_level_percent", 0x2F, { listOf(percent(it)) }),
    Voltage("module_volts", 0x42, { word((it * 1000).roundToInt()) }),
    ;

    fun bytes(value: Double): List<Int> = encode(value)

    companion object {
        fun of(key: String): SimPid = requireNotNull(entries.firstOrNull { it.key == key }) {
            "no live value $key; the live values are ${entries.joinToString { it.key }}"
        }
    }
}

private const val NO_TRIM = 0xFF

private val SENSOR_VOLTS_UNUSED = listOf(0x00, 0x00)

private fun byte(value: Int): Int = value.coerceIn(0, 0xFF)

private fun word(value: Int): List<Int> = value.coerceIn(0, 0xFFFF).let { listOf(it shr 8, it and 0xFF) }

private fun percent(value: Double): Int = byte((value * 255 / 100).roundToInt())

private fun celsius(value: Double): Int = byte(value.roundToInt() + 40)

private fun trim(value: Double): Int = byte((value * 128 / 100).roundToInt() + 128)
