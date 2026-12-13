package app.otto.obd

import app.otto.model.Units

sealed interface TestScale {
    val id: Int

    data class Known(override val id: Int, val unit: TestUnit) : TestScale

    data class Unknown(override val id: Int) : TestScale
}

sealed interface TestUnit {
    fun shownIn(units: Units): ShownUnit

    data class Fixed(val symbol: String) : TestUnit {
        override fun shownIn(units: Units) = ShownUnit(symbol, 0) { it }
    }

    data class Shown(val unit: LiveUnit) : TestUnit {
        override fun shownIn(units: Units) = unit.shownIn(units)
    }
}

internal class Scaling(val signed: Boolean, val factor: Double, val unit: TestUnit, val offset: Double = 0.0) {
    fun valueOf(raw: Int): Double = (if (signed) signedWord(raw) else raw) * factor + offset

    fun isScaleEnd(raw: Int, low: Boolean): Boolean = raw == if (low) lowestRaw else highestRaw

    private val lowestRaw = if (signed) SIGNED_LOWEST else 0
    private val highestRaw = if (signed) SIGNED_HIGHEST else UNSIGNED_HIGHEST
}

private const val UNSIGNED_HIGHEST = 0xFFFF
private const val SIGNED_LOWEST = 0x8000
private const val SIGNED_HIGHEST = 0x7FFF
private const val WORD = 0x10000

private fun signedWord(raw: Int): Int = if (raw >= SIGNED_LOWEST) raw - WORD else raw

internal val rawCounts = Scaling(signed = false, factor = 1.0, unit = TestUnit.Fixed(""))

internal fun scalingOf(id: Int): Scaling? = testScalings[id]

private val celsius = TestUnit.Shown(LiveUnit.Temperature)
private val kilometresPerHour = TestUnit.Shown(LiveUnit.Speed)
private val kilometres = TestUnit.Shown(LiveUnit.Distance)

private fun unsigned(factor: Double, unit: String, offset: Double = 0.0) = unsigned(factor, TestUnit.Fixed(unit), offset)

private fun unsigned(factor: Double, unit: TestUnit, offset: Double = 0.0) = Scaling(false, factor, unit, offset)

private fun signed(factor: Double, unit: String) = signed(factor, TestUnit.Fixed(unit))

private fun signed(factor: Double, unit: TestUnit) = Scaling(true, factor, unit)

private val testScalings: Map<Int, Scaling> = mapOf(
    0x01 to unsigned(1.0, ""),
    0x02 to unsigned(0.1, ""),
    0x03 to unsigned(0.01, ""),
    0x04 to unsigned(0.001, ""),
    0x05 to unsigned(0.0000305, ""),
    0x06 to unsigned(0.000305, ""),
    0x07 to unsigned(0.25, "rpm"),
    0x08 to unsigned(0.01, kilometresPerHour),
    0x09 to unsigned(1.0, kilometresPerHour),
    0x0A to unsigned(0.122, "mV"),
    0x0B to unsigned(0.001, "V"),
    0x0C to unsigned(0.01, "V"),
    0x0D to unsigned(0.00390625, "mA"),
    0x0E to unsigned(0.001, "A"),
    0x0F to unsigned(0.01, "A"),
    0x10 to unsigned(1.0, "ms"),
    0x11 to unsigned(100.0, "ms"),
    0x12 to unsigned(1.0, "s"),
    0x13 to unsigned(1.0, "milliohms"),
    0x14 to unsigned(1.0, "ohms"),
    0x15 to unsigned(1.0, "kilohms"),
    0x16 to unsigned(0.1, celsius, offset = -40.0),
    0x17 to unsigned(0.01, "kPa"),
    0x18 to unsigned(0.0117, "kPa"),
    0x19 to unsigned(0.079, "kPa"),
    0x1A to unsigned(1.0, "kPa"),
    0x1B to unsigned(10.0, "kPa"),
    0x1C to unsigned(0.01, "°"),
    0x1D to unsigned(0.5, "°"),
    0x1E to unsigned(0.0000305, "lambda"),
    0x1F to unsigned(0.05, "air-fuel ratio"),
    0x20 to unsigned(0.00390625, ""),
    0x21 to unsigned(1.0, "mHz"),
    0x22 to unsigned(1.0, "Hz"),
    0x23 to unsigned(1.0, "kHz"),
    0x24 to unsigned(1.0, "counts"),
    0x25 to unsigned(1.0, kilometres),
    0x26 to unsigned(0.1, "mV/ms"),
    0x27 to unsigned(0.01, "g/s"),
    0x28 to unsigned(1.0, "g/s"),
    0x29 to unsigned(0.25, "Pa/s"),
    0x2A to unsigned(0.001, "kg/h"),
    0x2B to unsigned(1.0, "switches"),
    0x2C to unsigned(0.01, "g per cylinder"),
    0x2D to unsigned(0.01, "mg per stroke"),
    0x2F to unsigned(0.01, "%"),
    0x30 to unsigned(0.001526, "%"),
    0x31 to unsigned(0.001, "L"),
    0x32 to unsigned(0.0000305, "inch"),
    0x33 to unsigned(0.00024414, "lambda"),
    0x34 to unsigned(1.0, "min"),
    0x35 to unsigned(10.0, "ms"),
    0x36 to unsigned(0.01, "g"),
    0x37 to unsigned(0.1, "g"),
    0x38 to unsigned(1.0, "g"),
    0x39 to unsigned(0.01, "%", offset = -327.68),
    0x3A to unsigned(0.001, "g"),
    0x3B to unsigned(0.0001, "g"),
    0x3C to unsigned(0.1, "µs"),
    0x3D to unsigned(0.01, "mA"),
    0x3E to unsigned(0.00006103516, "mm²"),
    0x3F to unsigned(0.01, "L"),
    0x40 to unsigned(1.0, "ppm"),
    0x41 to unsigned(0.01, "µA"),
    0x81 to signed(1.0, ""),
    0x82 to signed(0.1, ""),
    0x83 to signed(0.01, ""),
    0x84 to signed(0.001, ""),
    0x85 to signed(0.0000305, ""),
    0x86 to signed(0.000305, ""),
    0x87 to signed(1.0, "ppm"),
    0x8A to signed(0.122, "mV"),
    0x8B to signed(0.001, "V"),
    0x8C to signed(0.01, "V"),
    0x8D to signed(0.00390625, "mA"),
    0x8E to signed(0.001, "A"),
    0x90 to signed(1.0, "ms"),
    0x96 to signed(0.1, celsius),
    0x99 to signed(0.1, "kPa"),
    0x9C to signed(0.01, "°"),
    0x9D to signed(0.5, "°"),
    0xA8 to signed(1.0, "g/s"),
    0xA9 to signed(0.25, "Pa/s"),
    0xAD to signed(0.01, "mg per stroke"),
    0xAE to signed(0.1, "mg per stroke"),
    0xAF to signed(0.01, "%"),
    0xB0 to signed(0.003052, "%"),
    0xB1 to signed(2.0, "mV/s"),
    0xFC to signed(0.01, "kPa"),
    0xFD to signed(0.001, "kPa"),
    0xFE to signed(0.25, "Pa"),
)
