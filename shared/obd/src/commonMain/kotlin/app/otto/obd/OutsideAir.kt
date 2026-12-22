package app.otto.obd

data class OutsideAir(val celsius: Double? = null, val pressureKpa: Double? = null)

internal enum class OutsidePid(val pid: Int, private val formula: (Int) -> Double) {
    Pressure(0x33, { it.toDouble() }),
    Temperature(0x46, { it - 40.0 }),
    ;

    fun valueIn(data: List<Int>): Double? = data.firstOrNull()?.let(formula)
}

internal val outsideRanges: List<Int> = (0..OutsidePid.entries.maxOf { it.pid } step RANGE_SIZE).toList()
