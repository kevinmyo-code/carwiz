package app.otto.garage.playbook

import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import kotlin.time.Duration.Companion.seconds

data class SensorReadingCheck(val sensor: Sensor) : LiveTest() {
    override val steps = if (sensor.leastRevRise == null) listOf(IDLE) else listOf(IDLE, REV)

    override val preparation: Preparation = Preparation.EngineRunning

    override fun needs(supported: Set<LivePid>, layout: OxygenSensorLayout): Needs = Needs.Pids(setOf(LivePid.VehicleSpeed, sensor.pid))

    override fun findings(runs: Map<Segment, List<Frame>>, needed: Set<LivePid>, seen: Seen): List<BankFinding> {
        val read = SensorRead.of(idle = runs.getValue(IDLE).map { it[sensor.pid] }, rev = runs[REV]?.map { it[sensor.pid] })
        val label = sensor.pid.labelIn(seen.layout)
        val unit = sensor.pid.unit
        val revMeasures = read.atRev?.let { listOf(Measure("$label at idle", read.atIdle, unit), Measure("$label at the rpm hold", it, unit)) }.orEmpty()
        return listOf(
            BankFinding(
                bank = null,
                finding = SensorFinding(sensor, sensorReading(sensor, read)),
                measured = listOf(Measure("lowest $label", read.lowest, unit), Measure("highest $label", read.highest, unit)) + revMeasures,
            ),
        )
    }

    companion object {
        val IDLE = Segment.Idle(400.0..<1_500.0, 10.seconds)
        val REV = Segment.ParkedRev(2_000.0..<3_000.0, 10.seconds)
    }
}
