package app.otto.garage.playbook

import app.otto.obd.LivePid
import app.otto.obd.LiveUnit
import app.otto.obd.OxygenSensorLayout
import kotlin.time.Duration.Companion.seconds

data object IdleSpeed : LiveTest() {
    val IDLE = Segment.Idle(300.0..<2_000.0, 20.seconds)

    override val steps = listOf(IDLE)

    override fun needs(supported: Set<LivePid>, layout: OxygenSensorLayout): Needs = Needs.Pids(setOf(LivePid.VehicleSpeed) + trimPids(supported))

    override fun findings(runs: Map<Segment, List<Frame>>, needed: Set<LivePid>, seen: Seen): List<BankFinding> {
        val idle = runs.getValue(IDLE)
        val trims = idle.idleTrims(needed)
        val read = IdleRead(rpm = idle.map { it[LivePid.EngineSpeed] }.average(), lean = trims.lean)
        return listOf(
            BankFinding(
                bank = null,
                finding = idleSpeedFinding(read),
                measured = listOf(Measure("average warm idle speed", read.rpm, LiveUnit.Rpm)) + trims.measures,
            ),
        )
    }
}
