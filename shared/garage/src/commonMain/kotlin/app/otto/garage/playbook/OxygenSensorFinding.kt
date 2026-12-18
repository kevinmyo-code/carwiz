package app.otto.garage.playbook

import kotlin.math.roundToInt

private const val NOT_SWITCHING_SPREAD_VOLTS = 0.3
private const val FLAT_LOW_VOLTS = 0.2
private const val FLAT_HIGH_VOLTS = 0.9
private const val ONE_READ_A_SECOND =
    "The app reads the sensor about once a second, so it cannot time how fast the sensor switches; a slow response code still needs a shop's scope test."

enum class UpstreamFinding(override val said: String) : Finding {
    StuckLean(
        "the sensor reads lean the whole time, never above $SWITCH_VOLTS V: a failing sensor, a short to ground in its wiring, an " +
            "exhaust leak ahead of it, or a real lean mixture. Check the fuel trims and look for leaks before replacing the sensor.",
    ),
    StuckRich(
        "the sensor reads rich the whole time, never below $SWITCH_VOLTS V: a sensor shorted to voltage or fouled by oil or coolant, " +
            "or a real rich mixture such as a leaking injector. Check the fuel trims before replacing the sensor.",
    ),
    NotSwitching(
        "the sensor barely moves around $SWITCH_VOLTS V, so it is lazy or not switching: an aged or contaminated sensor, a heater " +
            "fault, or a wiring fault. $ONE_READ_A_SECOND",
    ),
    Switching(
        "the sensor switches between rich and lean right now, so it is alive. Check its connector and wiring for heat damage, since " +
            "the code may come and go. $ONE_READ_A_SECOND",
    ),
}

enum class DownstreamFinding(override val said: String) : Finding {
    FlatLow(
        "the sensor stays below ${FLAT_LOW_VOLTS} V the whole time: a dead sensor, a short to ground in its wiring, or an exhaust " +
            "leak near it can do this. Some healthy rear sensors sit low, so check the wiring and look for exhaust leaks before replacing it.",
    ),
    FlatHigh(
        "the sensor stays above ${FLAT_HIGH_VOLTS} V the whole time: a sensor shorted to voltage, or a real rich mixture. Check the " +
            "wiring and the fuel trims before replacing it.",
    ),
    Active(
        "the sensor reads within its normal range right now. Check its connector and wiring for heat damage, since the code may come " +
            "and go. $ONE_READ_A_SECOND",
    ),
}

internal data class SensorVolts(val low: Double, val high: Double, val crossings: Int) {
    val spread: Double get() = high - low

    companion object {
        fun of(volts: List<Double>): SensorVolts {
            val sorted = volts.sorted()
            val crossings = volts.zipWithNext().count { (before, after) -> (before >= SWITCH_VOLTS) != (after >= SWITCH_VOLTS) }
            return SensorVolts(sorted.atShare(0.1), sorted.atShare(0.9), crossings)
        }
    }
}

private fun List<Double>.atShare(share: Double): Double = this[((size - 1) * share).roundToInt()]

private class Row<F : Finding>(val finding: F, val matches: (SensorVolts) -> Boolean)

private val UPSTREAM_TABLE = listOf(
    Row(UpstreamFinding.StuckLean) { it.high < SWITCH_VOLTS },
    Row(UpstreamFinding.StuckRich) { it.low > SWITCH_VOLTS },
    Row(UpstreamFinding.NotSwitching) { it.spread < NOT_SWITCHING_SPREAD_VOLTS },
    Row(UpstreamFinding.Switching) { true },
)

private val DOWNSTREAM_TABLE = listOf(
    Row(DownstreamFinding.FlatLow) { it.high < FLAT_LOW_VOLTS },
    Row(DownstreamFinding.FlatHigh) { it.low > FLAT_HIGH_VOLTS },
    Row(DownstreamFinding.Active) { true },
)

internal fun upstreamFinding(read: SensorVolts): UpstreamFinding = UPSTREAM_TABLE.first { it.matches(read) }.finding

internal fun downstreamFinding(read: SensorVolts): DownstreamFinding = DOWNSTREAM_TABLE.first { it.matches(read) }.finding
