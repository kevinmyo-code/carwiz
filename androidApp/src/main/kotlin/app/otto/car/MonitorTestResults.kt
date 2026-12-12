package app.otto.car

import app.otto.garage.OnDemand
import app.otto.obd.MonitorTest
import app.otto.obd.MonitorTests
import app.otto.obd.Reading
import app.otto.obd.TestScale
import app.otto.voice.CylinderCount
import app.otto.voice.TestResult
import app.otto.voice.TestResults

fun testResults(read: OnDemand<MonitorTests>): TestResults = read.answered(TestResults::Unavailable) { tests ->
    when (tests) {
        MonitorTests.OlderProtocol -> TestResults.OlderProtocol
        MonitorTests.NoneSupported -> TestResults.NoneReported
        is MonitorTests.Results -> TestResults.Reported(
            misfires = tests.misfires.map { CylinderCount(it.cylinder, it.thisDrive, it.lastTenAverage) },
            tests = tests.systemTests.map(::result),
            notRead = tests.results.entries.sortedBy { it.key.id }.mapNotNull { (monitor, reading) ->
                (reading as? Reading.NotRead)?.let { "${monitor.label} (${reason(it)})" }
            },
        )
    }
}

private fun result(test: MonitorTest) = TestResult(
    monitor = test.monitor.label,
    test = test.test.label,
    unit = (test.scale as? TestScale.Known)?.unit,
    value = test.value,
    lowest = test.lowest,
    highest = test.highest,
    passed = test.passed,
)
