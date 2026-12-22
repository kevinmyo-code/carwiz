package app.otto.cartools

import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.garage.playbook.LiveTest
import app.otto.garage.playbook.Misfire
import app.otto.garage.playbook.MisfireCounts
import app.otto.garage.playbook.Playbooks
import app.otto.model.CarDetails
import app.otto.model.ScanHistory
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.obd.MonitorTests
import app.otto.voice.CodePlaybooks
import app.otto.voice.PlaybookLookup
import app.otto.voice.TestRun
import kotlin.time.Duration

class GarageCodePlaybooks(
    private val car: () -> CarDetails,
    private val history: () -> ScanHistory<DtcCode>?,
    private val live: () -> CallLive,
    private val tests: suspend (within: Duration, fresh: Boolean) -> CallRead<MonitorTests>,
    private val units: () -> Units,
    private val whyNotThisCar: () -> String?,
) : CodePlaybooks {
    override suspend fun lookUp(code: String): PlaybookLookup {
        val dtc = DtcCode.parse(code.filterNot { it.isWhitespace() || it == '-' }.uppercase()) ?: return PlaybookLookup.NotACode(code)
        val playbook = Playbooks.forCar(dtc, car().make)
            ?: return PlaybookLookup.NoPlaybook(carCode(dtc, car().make), bulletins(dtc, car()), ownerReports(dtc, car()))
        val ran = playbook.test?.let { run(it) }
        val misfire = ran?.misfires?.let { GarageMisfireMaps.of(dtc, car(), it, history()) }
        return PlaybookLookup.Found(playbookFacts(dtc, playbook, car(), ran?.outcome, live().oxygenSensors, units()).copy(misfire = misfire))
    }

    private suspend fun run(test: LiveTest): Ran {
        val ran = runOnTheAdaptersCar(test)
        return whyNotThisCar()?.let { Ran(TestRun.CannotRun(it), ran.misfires?.let { MisfireCounts.NotRead }) } ?: ran
    }

    private suspend fun runOnTheAdaptersCar(test: LiveTest): Ran {
        if (test != Misfire) return Ran(outcome(test, MisfireCounts.NotRead), misfires = null)
        val first = counted(test, fresh = false)
        return if (first.outcome is TestRun.Verdict) counted(test, fresh = true) else first
    }

    private suspend fun counted(test: LiveTest, fresh: Boolean): Ran {
        val counts = MisfireCounts.of(tests(READ_WITHIN, fresh))
        return Ran(outcome(test, counts), counts)
    }

    private fun outcome(test: LiveTest, counts: MisfireCounts): TestRun = live().let { testRun(test.result(it, counts, car()), it.oxygenSensors, units()) }

    private class Ran(val outcome: TestRun, val misfires: MisfireCounts?)
}
