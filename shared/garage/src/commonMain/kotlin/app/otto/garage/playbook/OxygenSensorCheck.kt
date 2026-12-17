package app.otto.garage.playbook

import app.otto.obd.LivePid
import app.otto.obd.LiveUnit
import app.otto.obd.OxygenSensorLayout
import kotlin.time.Duration.Companion.seconds

data class OxygenSensorCheck(val bank: Int, val sensor: Int) : LiveTest() {
    init {
        require(bank in 1..2 && sensor in 1..3) { "an oxygen sensor code names bank 1 or 2 and sensor 1 to 3, not bank $bank sensor $sensor" }
    }

    override val steps = listOf(STEADY)

    override fun needs(supported: Set<LivePid>, layout: OxygenSensorLayout): Needs {
        if (layout == OxygenSensorLayout.Unknown) return Needs.Blocked(CannotRunWhy.SensorLayoutUnknown)
        val pid = layout.sensorAt(bank, sensor)?.takeIf { it in supported } ?: return Needs.Blocked(CannotRunWhy.SensorNotNarrowband(bank, sensor))
        return Needs.Pids(setOf(pid))
    }

    override fun findings(runs: Map<Segment, List<Frame>>, needed: Set<LivePid>, seen: Seen): List<BankFinding> {
        val pid = checkNotNull(seen.layout.sensorAt(bank, sensor)) { "needs() found the sensor in this layout" }
        val read = SensorVolts.of(runs.getValue(STEADY).map { it[pid] })
        return listOf(
            BankFinding(
                bank,
                if (sensor == 1) upstreamFinding(read) else downstreamFinding(read),
                listOf(
                    Measure("sensor $sensor low reading", read.low, LiveUnit.Volts),
                    Measure("sensor $sensor high reading", read.high, LiveUnit.Volts),
                    Measure("sensor $sensor crossings of $SWITCH_VOLTS V", read.crossings.toDouble(), null),
                ),
            ),
        )
    }

    companion object {
        val STEADY = Segment.Steady(1_500.0..<3_000.0, 20.seconds)
    }
}
