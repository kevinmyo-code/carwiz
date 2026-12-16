package app.otto.cartools

import app.otto.garage.CallRead
import app.otto.model.Units
import app.otto.obd.MonitorTest
import app.otto.obd.MonitorTests
import app.otto.obd.Reading
import app.otto.obd.TestVerdict
import app.otto.voice.CylinderCount
import app.otto.voice.MisfireTotal
import app.otto.voice.TestOutcome
import app.otto.voice.TestResult
import app.otto.voice.TestResults

fun testResults(read: CallRead<MonitorTests>, units: Units): TestResults = read.answered(TestResults::Unavailable) { tests ->
    when (tests) {
        MonitorTests.OlderProtocol -> TestResults.OlderProtocol
        MonitorTests.NoneSupported -> TestResults.NoneReported
        is MonitorTests.Results -> TestResults.Reported(
            misfires = tests.misfires.map { CylinderCount(it.cylinder, it.thisDrive, it.lastTenAverage) },
            misfireTotal = tests.misfireTotal?.let { MisfireTotal(it.thisDrive, it.lastTenAverage) },
            tests = tests.systemTests.map { result(it, units) },
            notRead = tests.results.entries.sortedBy { it.key.id }.mapNotNull { (monitor, reading) ->
                (reading as? Reading.NotRead)?.let { "${monitor.label} (${reason(it)})" }
            },
        )
    }
}

private fun result(test: MonitorTest, units: Units): TestResult {
    val shown = test.shownIn(units)
    return TestResult(test.monitor.label, test.test.label, shown.unit, shown.value, shown.lowest, shown.highest, outcome(test.verdict))
}

private fun outcome(verdict: TestVerdict): TestOutcome = when (verdict) {
    TestVerdict.NotRunYet -> TestOutcome.NotRunYet
    TestVerdict.PassedWithNoLimit -> TestOutcome.PassedWithNoLimit
    TestVerdict.PassedWithMargin -> TestOutcome.PassedWithMargin
    TestVerdict.PassedCloseToLimit -> TestOutcome.PassedCloseToLimit
    TestVerdict.Failed -> TestOutcome.Failed
}
