package app.otto.cartools

import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.garage.playbook.LiveTest
import app.otto.garage.playbook.LiveTestResult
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
import kotlin.time.Duration

class GarageCodePlaybooks(
    private val car: () -> CarDetails,
    private val history: () -> ScanHistory<DtcCode>?,
    private val live: () -> CallLive,
    private val tests: suspend (within: Duration, fresh: Boolean) -> CallRead<MonitorTests>,
    private val units: () -> Units,
) : CodePlaybooks {
    override suspend fun lookUp(code: String): PlaybookLookup {
        val dtc = DtcCode.parse(code.filterNot { it.isWhitespace() || it == '-' }.uppercase()) ?: return PlaybookLookup.NotACode(code)
        val playbook = Playbooks.forCar(dtc, car().make)
            ?: return PlaybookLookup.NoPlaybook(carCode(dtc, car().make), bulletins(dtc, car()), ownerReports(dtc, car()))
        val ran = playbook.test?.let { run(it) }
        val misfire = ran?.misfires?.let { GarageMisfireMaps.of(dtc, car(), it, history()) }
        return PlaybookLookup.Found(playbookFacts(dtc, playbook, car(), ran?.result, live(), units()).copy(misfire = misfire))
    }

    private suspend fun run(test: LiveTest): Ran {
        if (test != Misfire) return Ran(test.result(live(), MisfireCounts.NotRead, car()), misfires = null)
        val first = counted(test, fresh = false)
        return if (first.result is LiveTestResult.Verdict) counted(test, fresh = true) else first
    }

    private suspend fun counted(test: LiveTest, fresh: Boolean): Ran {
        val counts = MisfireCounts.of(tests(READ_WITHIN, fresh))
        return Ran(test.result(live(), counts), counts)
    }

    private class Ran(val result: LiveTestResult, val misfires: MisfireCounts?)
}
