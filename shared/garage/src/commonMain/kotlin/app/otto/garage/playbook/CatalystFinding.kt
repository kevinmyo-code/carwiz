package app.otto.garage.playbook

import kotlin.math.roundToInt

internal const val SWITCH_VOLTS = 0.45
private const val FRONT_SWITCHING_VOLTS = 0.3
private const val REAR_STEADY_VOLTS = 0.2
private const val WORN_SWING_SHARE = 0.6
private const val WORN_CROSSING_SHARE = 0.5
private const val FRONT_ACTIVE_LAMBDA = 0.02
private const val WIDEBAND_WORN_REAR_VOLTS = 0.5

enum class CatalystFinding(override val said: String) : Finding {
    FrontSteady(
        "the front wideband sensor held the air-fuel ratio almost still, so this drive did not exercise the catalyst and the test " +
            "cannot judge it. Retest after a 15-minute drive, or read the car's own catalyst monitor result in the monitor tests.",
    ),
    FrontLazy(
        "the front oxygen sensor barely switches, so it is lazy or not switching, and this test cannot judge the catalyst. Check " +
            "the front sensor and the fuel trims first.",
    ),
    Storing(
        "the catalyst is storing oxygen and working right now: the rear sensor stays steady. Suspect the rear sensor, an exhaust " +
            "leak, or a fault that comes and goes. This does not point to a worn converter.",
    ),
    Worn("the catalyst is likely worn: the rear sensor swings almost like the front one, so the converter is not storing oxygen."),
    Borderline(
        "the catalyst is borderline: the rear sensor moves more than on a healthy converter, but not like a worn one. Retest after " +
            "a 15-minute drive.",
    ),
}

internal data class SensorSwing(val spread: Double, val crossings: Int)

internal data class CatalystRead(val front: SensorSwing, val rear: SensorSwing) {
    val crossingShare: Double get() = if (front.crossings == 0) 0.0 else rear.crossings.toDouble() / front.crossings
}

private class CatalystRow(val finding: CatalystFinding, val matches: (CatalystRead) -> Boolean)

private val CATALYST_TABLE = listOf(
    CatalystRow(CatalystFinding.FrontLazy) { it.front.spread < FRONT_SWITCHING_VOLTS },
    CatalystRow(CatalystFinding.Storing) { it.rear.spread < REAR_STEADY_VOLTS },
    CatalystRow(CatalystFinding.Worn) { it.rear.spread >= WORN_SWING_SHARE * it.front.spread || it.crossingShare > WORN_CROSSING_SHARE },
    CatalystRow(CatalystFinding.Borderline) { true },
)

internal fun catalystFinding(read: CatalystRead): CatalystFinding = CATALYST_TABLE.first { it.matches(read) }.finding

internal data class WidebandCatalystRead(val frontLambdaSpread: Double, val rear: SensorSwing)

private class WidebandCatalystRow(val finding: CatalystFinding, val matches: (WidebandCatalystRead) -> Boolean)

private val WIDEBAND_CATALYST_TABLE = listOf(
    WidebandCatalystRow(CatalystFinding.FrontSteady) { it.frontLambdaSpread < FRONT_ACTIVE_LAMBDA },
    WidebandCatalystRow(CatalystFinding.Storing) { it.rear.spread < REAR_STEADY_VOLTS },
    WidebandCatalystRow(CatalystFinding.Worn) { it.rear.spread >= WIDEBAND_WORN_REAR_VOLTS },
    WidebandCatalystRow(CatalystFinding.Borderline) { true },
)

internal fun widebandCatalystFinding(read: WidebandCatalystRead): CatalystFinding = WIDEBAND_CATALYST_TABLE.first { it.matches(read) }.finding

internal fun swing(volts: List<Double>): SensorSwing {
    val crossings = volts.zipWithNext().count { (before, after) -> (before >= SWITCH_VOLTS) != (after >= SWITCH_VOLTS) }
    return SensorSwing(spread(volts), crossings)
}

internal fun spread(values: List<Double>): Double = values.sorted().let { it.atShare(0.9) - it.atShare(0.1) }

private fun List<Double>.atShare(share: Double): Double = this[((size - 1) * share).roundToInt()]
