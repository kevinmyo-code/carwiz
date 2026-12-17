package app.otto.garage.playbook

import app.otto.obd.LivePid
import app.otto.obd.LiveUnit
import app.otto.obd.OxygenSensorLayout
import kotlin.time.Duration.Companion.seconds

data object Catalyst : LiveTest() {
    val STEADY = Segment.Steady(1_500.0..<3_000.0, 20.seconds)

    override val steps = listOf(STEADY)

    override fun needs(supported: Set<LivePid>, layout: OxygenSensorLayout): Needs {
        if (layout == OxygenSensorLayout.Unknown) return Needs.Blocked(CannotRunWhy.SensorLayoutUnknown)
        val pairs = pairsIn(layout).filter { supported.containsAll(it.pids) }
        return if (pairs.isEmpty()) Needs.Blocked(CannotRunWhy.NoNarrowbandPair) else Needs.Pids(pairs.flatMap { it.pids }.toSet())
    }

    override fun findings(runs: Map<Segment, List<Frame>>, needed: Set<LivePid>, layout: OxygenSensorLayout): List<BankFinding> =
        pairsIn(layout).filter { needed.containsAll(it.pids) }.map { pair ->
            val steady = runs.getValue(STEADY)
            val read = CatalystRead(swing(steady.map { it[pair.front] }), swing(steady.map { it[pair.rear] }))
            BankFinding(
                pair.bank,
                catalystFinding(read),
                listOf(
                    Measure("front oxygen sensor swing", read.front.spread, LiveUnit.Volts),
                    Measure("rear oxygen sensor swing", read.rear.spread, LiveUnit.Volts),
                    Measure("front sensor crossings of $SWITCH_VOLTS V", read.front.crossings.toDouble(), null),
                    Measure("rear sensor crossings of $SWITCH_VOLTS V", read.rear.crossings.toDouble(), null),
                ),
            )
        }
}

private class SensorPair(val bank: Int, val front: LivePid, val rear: LivePid) {
    val pids = setOf(front, rear)
}

private fun pairsIn(layout: OxygenSensorLayout): List<SensorPair> = (1..4).mapNotNull { bank ->
    layout.sensorAt(bank, sensor = 1)?.let { front -> layout.sensorAt(bank, sensor = 2)?.let { rear -> SensorPair(bank, front, rear) } }
}
