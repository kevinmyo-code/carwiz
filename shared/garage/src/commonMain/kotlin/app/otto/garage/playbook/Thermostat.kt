package app.otto.garage.playbook

import app.otto.obd.LivePid
import app.otto.obd.LiveUnit
import app.otto.obd.OxygenSensorLayout
import kotlin.time.Duration.Companion.seconds

data object Thermostat : LiveTest() {
    val CRUISE = Segment.Cruise(atLeastKmh = 50.0, holdFor = 60.seconds)

    override val steps = listOf(CRUISE)

    override val preparation: Preparation = Preparation.DriveFirst(minutes = 10)

    override fun needs(supported: Set<LivePid>, layout: OxygenSensorLayout): Needs = Needs.Pids(setOf(LivePid.VehicleSpeed))

    override fun findings(runs: Map<Segment, List<Frame>>, needed: Set<LivePid>, seen: Seen): List<BankFinding> {
        val coolant = runs.getValue(CRUISE).map { it[LivePid.CoolantTemperature] }
        val read = CoolantRead(start = coolant.first(), end = coolant.last())
        return listOf(
            BankFinding(
                bank = null,
                finding = thermostatFinding(read, ThermostatOpening.of(seen.car.make)),
                measured = listOf(
                    Measure("coolant at the start of the steady drive", read.start, LiveUnit.Temperature),
                    Measure("coolant at the end of the steady drive", read.end, LiveUnit.Temperature),
                ),
            ),
        )
    }
}
