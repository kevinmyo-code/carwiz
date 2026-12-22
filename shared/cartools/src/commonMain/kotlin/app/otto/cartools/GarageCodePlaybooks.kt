package app.otto.cartools

import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.garage.playbook.LiveTest
import app.otto.garage.playbook.LiveTestResult
import app.otto.garage.playbook.Misfire
import app.otto.garage.playbook.MisfireCounts
import app.otto.garage.playbook.Playbooks
import app.otto.model.CarDetails
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.obd.MonitorTests
import app.otto.voice.CodePlaybooks
import app.otto.voice.PlaybookLookup
import kotlin.time.Duration

class GarageCodePlaybooks(
    private val car: () -> CarDetails,
    private val live: () -> CallLive,
    private val tests: suspend (within: Duration, fresh: Boolean) -> CallRead<MonitorTests>,
    private val units: () -> Units,
) : CodePlaybooks {
    override suspend fun lookUp(code: String): PlaybookLookup {
        val dtc = DtcCode.parse(code.filterNot { it.isWhitespace() || it == '-' }.uppercase()) ?: return PlaybookLookup.NotACode(code)
        val playbook = Playbooks.forCar(dtc, car().make)
            ?: return PlaybookLookup.NoPlaybook(carCode(dtc, car().make), bulletins(dtc, car()), ownerReports(dtc, car()))
        return PlaybookLookup.Found(playbookFacts(dtc, playbook, car(), playbook.test?.let { result(it) }, live(), units()))
    }

    private suspend fun result(test: LiveTest): LiveTestResult {
        if (test != Misfire) return test.result(live(), MisfireCounts.NotRead, car())
        val first = test.result(live(), MisfireCounts.of(tests(READ_WITHIN, false)))
        if (first !is LiveTestResult.Verdict) return first
        return test.result(live(), MisfireCounts.of(tests(READ_WITHIN, true)))
    }
}
