package app.otto.garage.playbook

import app.otto.garage.FuelBank
import kotlin.math.abs

internal const val OFF_PERCENT = 10.0
private const val CLEARS_BY_POINTS = 8.0
private const val NO_MAF = "This car reports no MAF sensor, so it most likely measures its air with a manifold pressure (MAP) sensor."

enum class TrimFinding(override val said: String) : Finding {
    OneBankLean(
        "only this bank runs lean: a vacuum leak or a clogged injector on this bank's side, or an exhaust leak ahead of its front " +
            "oxygen sensor. A weak fuel pump or a wrong air reading would lean out both banks.",
    ),
    VacuumLeak("vacuum leak likely: lean at idle, and the lean clears at the rpm hold, where a small leak matters less."),
    VacuumLeakWithoutMaf(
        "a vacuum leak likely, or possibly an exhaust leak ahead of the front oxygen sensor: lean at idle, and the lean clears at the rpm hold. " +
            "$NO_MAF On such an engine a vacuum leak often raises the idle and moves the fuel trims less, so if the idle " +
            "is not high, check the exhaust and the fuel pressure too.",
    ),
    FuelDeliveryOrMaf(
        "fuel delivery or a MAF sensor reading low likely: still lean at the rpm hold, so a small vacuum leak does not explain it. " +
            "Have the fuel pressure tested, and clean or test the MAF sensor.",
    ),
    FuelDeliveryOrMap(
        "fuel delivery or a MAP sensor reading low likely: still lean at the rpm hold, so a small vacuum leak does not explain it. " +
            "$NO_MAF Have the fuel pressure tested, then the MAP sensor.",
    ),
    PurgeOrInjector("an EVAP purge valve stuck open or a leaking injector likely: rich at idle, better at the rpm hold."),
    RichThroughout("a leaking injector, high fuel pressure, or a MAF sensor reading high likely: still rich at the rpm hold."),
    RichThroughoutWithoutMaf(
        "a leaking injector, high fuel pressure, or a MAP sensor reading high likely: still rich at the rpm hold. $NO_MAF",
    ),
    Normal(
        "no fuel trim fault on this bank right now: total trim stays within ${OFF_PERCENT.toInt()} % either way at idle and at the " +
            "rpm hold. A code for this bank may be intermittent.",
    ),
    Unclear(
        "trims are off, but the change from idle to the rpm hold is too small to point to a cause. Repeat the test with the " +
            "engine fully warm.",
    ),
}

internal data class BankTrim(val bank: FuelBank, val idle: Double, val hold: Double, val reportsAirflow: Boolean) {
    val lean: Boolean get() = idle > OFF_PERCENT || hold > OFF_PERCENT
    val clearsAtTheHold: Boolean get() = idle > OFF_PERCENT && hold < OFF_PERCENT && idle - hold >= CLEARS_BY_POINTS
    val within: Boolean get() = abs(idle) <= OFF_PERCENT && abs(hold) <= OFF_PERCENT
}

private class TrimRow(val finding: TrimFinding, val matches: (bank: BankTrim, other: BankTrim?) -> Boolean)

private val TRIM_TABLE = listOf(
    TrimRow(TrimFinding.OneBankLean) { bank, other -> bank.lean && other?.within == true },
    TrimRow(TrimFinding.VacuumLeakWithoutMaf) { bank, _ -> !bank.reportsAirflow && bank.clearsAtTheHold },
    TrimRow(TrimFinding.VacuumLeak) { bank, _ -> bank.clearsAtTheHold },
    TrimRow(TrimFinding.FuelDeliveryOrMap) { bank, _ -> !bank.reportsAirflow && bank.hold > OFF_PERCENT },
    TrimRow(TrimFinding.FuelDeliveryOrMaf) { bank, _ -> bank.hold > OFF_PERCENT },
    TrimRow(TrimFinding.PurgeOrInjector) { bank, _ -> bank.idle < -OFF_PERCENT && bank.hold > -OFF_PERCENT && bank.hold - bank.idle >= CLEARS_BY_POINTS },
    TrimRow(TrimFinding.RichThroughoutWithoutMaf) { bank, _ -> !bank.reportsAirflow && bank.hold < -OFF_PERCENT },
    TrimRow(TrimFinding.RichThroughout) { bank, _ -> bank.hold < -OFF_PERCENT },
    TrimRow(TrimFinding.Normal) { bank, _ -> bank.within },
    TrimRow(TrimFinding.Unclear) { _, _ -> true },
)

internal fun trimFinding(bank: BankTrim, other: BankTrim?): TrimFinding = TRIM_TABLE.first { it.matches(bank, other) }.finding
