package app.otto.garage.playbook

import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import kotlin.time.Duration.Companion.seconds

data object Misfire : LiveTest() {
    val IDLE = Segment.Idle(400.0..<1_000.0, 30.seconds)

    override val steps = listOf(IDLE)

    override fun needs(supported: Set<LivePid>, layout: OxygenSensorLayout): Needs =
        Needs.Pids(setOf(LivePid.VehicleSpeed) + trimPids(supported))

    override fun findings(runs: Map<Segment, List<Frame>>, needed: Set<LivePid>, seen: Seen): List<BankFinding> {
        val trims = runs.getValue(IDLE).idleTrims(needed)
        val read = MisfireRead(seen.misfires, lean = trims.lean)
        return listOf(BankFinding(bank = null, finding = misfireFinding(read), measured = trims.measures + read.countMeasures()))
    }
}
