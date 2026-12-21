package app.otto.voice

import app.otto.model.EngineLayout
import app.otto.model.EngineMount
import app.otto.model.EnginePlan

internal class BankShape(val from: Double, val to: Double, val outward: Int) {
    val middle: Double get() = (from + to) / 2
    val width: Double get() = to - from
}

internal class EngineShape(val plan: EnginePlan) {
    val vee: Boolean = plan.layout.banks > 1
    val rows: Int = plan.layout.rows
    val crosswise: Boolean = plan.mount == EngineMount.Crosswise
    val banks: List<BankShape> = if (vee) listOf(BankShape(0.60, 0.85, outward = 1), BankShape(0.15, 0.40, outward = -1)) else listOf(BankShape(0.27, 0.79, outward = 1))
    val plenum: ClosedFloatingPointRange<Double> = if (vee) 0.425..0.575 else 0.0..0.115
    val plenumMiddle: Double get() = (plenum.start + plenum.endInclusive) / 2

    companion object {
        val TYPICAL = EnginePlan(EngineLayout.Inline4, EngineMount.Crosswise)
    }
}
