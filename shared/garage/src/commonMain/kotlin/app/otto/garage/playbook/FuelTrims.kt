package app.otto.garage.playbook

import app.otto.garage.FuelBank
import app.otto.obd.LivePid
import app.otto.obd.LiveUnit
import app.otto.obd.OxygenSensorLayout
import kotlin.time.Duration.Companion.seconds

data object FuelTrims : LiveTest() {
    val IDLE = Segment.Idle(400.0..<1_000.0, 10.seconds)
    val HOLD = Segment.ParkedRev(2_200.0..<2_800.0, 10.seconds)

    override val steps = listOf(IDLE, HOLD)

    override fun needs(supported: Set<LivePid>, layout: OxygenSensorLayout): Needs =
        Needs.Pids(setOf(LivePid.VehicleSpeed) + FuelBank.One.trims + FuelBank.Two.trims.takeIf { supported.containsAll(it) }.orEmpty())

    override fun findings(runs: Map<Segment, List<Frame>>, needed: Set<LivePid>, layout: OxygenSensorLayout): List<BankFinding> {
        val banks = FuelBank.entries.filter { needed.containsAll(it.trims) }
            .map { bank -> BankTrim(bank, runs.getValue(IDLE).meanTotal(bank), runs.getValue(HOLD).meanTotal(bank)) }
        return banks.map { bank ->
            BankFinding(
                bank.bank.number,
                trimFinding(bank, banks.singleOrNull { it != bank }),
                listOf(Measure("total fuel trim at idle", bank.idle, LiveUnit.FuelTrim), Measure("total fuel trim at the rpm hold", bank.hold, LiveUnit.FuelTrim)),
            )
        }
    }
}

private val FuelBank.trims: Set<LivePid> get() = setOf(shortTerm, longTerm)

private fun List<Frame>.meanTotal(bank: FuelBank): Double = map { it[bank.shortTerm] + it[bank.longTerm] }.average()
