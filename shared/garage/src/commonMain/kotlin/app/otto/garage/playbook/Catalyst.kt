package app.otto.garage.playbook

import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import kotlin.time.Duration.Companion.seconds

data object Catalyst : LiveTest() {
    val STEADY = Segment.Steady(1_500.0..<3_000.0, 20.seconds)

    override val steps = listOf(STEADY)

    override fun needs(supported: Set<LivePid>, layout: OxygenSensorLayout): Needs {
        if (layout == OxygenSensorLayout.Unknown) return Needs.Blocked(CannotRunWhy.SensorLayoutUnknown)
        val pairs = pairsIn(layout, supported)
        return if (pairs.isEmpty()) Needs.Blocked(CannotRunWhy.NoOxygenSensorPair) else Needs.Pids(pairs.flatMap { it.pids }.toSet())
    }

    override fun findings(runs: Map<Segment, List<Frame>>, needed: Set<LivePid>, layout: OxygenSensorLayout): List<BankFinding> {
        val steady = runs.getValue(STEADY)
        return pairsIn(layout, needed).map { pair -> BankFinding(pair.bank, pair.finding(steady), pair.measured(steady)) }
    }
}

private fun pairsIn(layout: OxygenSensorLayout, supported: Set<LivePid>): List<SensorPair> = (1..4).mapNotNull { bank ->
    val rear = layout.sensorAt(bank, sensor = 2)?.takeIf { it in supported } ?: return@mapNotNull null
    val wideband = layout.lambdaAt(bank, sensor = 1).firstOrNull { it in supported }
    val narrowband = layout.sensorAt(bank, sensor = 1)?.takeIf { it in supported }
    when {
        wideband != null -> SensorPair.Wideband(bank, wideband, rear)
        narrowband != null -> SensorPair.Narrowband(bank, narrowband, rear)
        else -> null
    }
}
