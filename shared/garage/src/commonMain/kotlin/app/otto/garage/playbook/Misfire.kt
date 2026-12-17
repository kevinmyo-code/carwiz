package app.otto.garage.playbook

import app.otto.garage.FuelBank
import app.otto.obd.LivePid
import app.otto.obd.LiveUnit
import app.otto.obd.OxygenSensorLayout
import kotlin.time.Duration.Companion.seconds

data object Misfire : LiveTest() {
    val IDLE = Segment.Idle(400.0..<1_000.0, 30.seconds)

    override val steps = listOf(IDLE)

    override fun needs(supported: Set<LivePid>, layout: OxygenSensorLayout): Needs =
        Needs.Pids(setOf(LivePid.VehicleSpeed) + FuelBank.One.trims + FuelBank.Two.trims.takeIf { supported.containsAll(it) }.orEmpty())

    override fun findings(runs: Map<Segment, List<Frame>>, needed: Set<LivePid>, seen: Seen): List<BankFinding> {
        val idle = runs.getValue(IDLE)
        val trims = FuelBank.entries.filter { needed.containsAll(it.trims) }.associateWith { idle.meanTotal(it) }
        val read = MisfireRead(seen.misfires, lean = trims.values.any { it > OFF_PERCENT })
        val trimMeasures = trims.map { (bank, trim) -> Measure("total fuel trim at idle, bank ${bank.number}", trim, LiveUnit.FuelTrim) }
        return listOf(BankFinding(bank = null, finding = misfireFinding(read), measured = trimMeasures + read.countMeasures()))
    }
}
