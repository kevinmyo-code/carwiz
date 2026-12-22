package app.otto.ios

import app.otto.cartools.TestResultsShown
import app.otto.cartools.sentence
import app.otto.voice.CylinderCount
import app.otto.voice.TestResult
import app.otto.voice.TestResults
import app.otto.voice.plain

sealed class TestResultsView

object TestsReadingView : TestResultsView()

object TestsTooOldView : TestResultsView()

object TestsNoneSharedView : TestResultsView()

class TestsUnavailableView internal constructor(val why: String) : TestResultsView()

class TestsReportedView internal constructor(
    val cylinders: List<CylinderMisfiresView>,
    val allCylinders: MisfireCountView?,
    val tests: List<CarTestView>,
    val notRead: List<String>,
) : TestResultsView()

class CylinderMisfiresView internal constructor(val cylinder: Int, val count: MisfireCountView)

class MisfireCountView internal constructor(val thisDrive: Int?, val lastTenAverage: Int?)

class CarTestView internal constructor(
    val name: String,
    val monitor: String,
    val figure: String,
    val lowest: String?,
    val highest: String?,
    val outcome: String,
)

internal fun testResultsView(shown: TestResultsShown): TestResultsView = when (shown) {
    TestResultsShown.Reading -> TestsReadingView
    is TestResultsShown.Shown -> when (val results = shown.results) {
        is TestResults.Unavailable -> TestsUnavailableView(results.sentence)
        TestResults.OlderProtocol -> TestsTooOldView
        TestResults.NoneReported -> TestsNoneSharedView
        is TestResults.Reported -> TestsReportedView(
            results.misfires.map(::cylinderView),
            results.misfireTotal?.let { MisfireCountView(it.thisDrive, it.lastTenAverage) },
            results.tests.map(::carTestView),
            results.notRead,
        )
    }
}

private fun cylinderView(count: CylinderCount): CylinderMisfiresView =
    CylinderMisfiresView(count.cylinder, MisfireCountView(count.thisDrive, count.lastTenAverage))

private fun carTestView(result: TestResult): CarTestView = CarTestView(
    name = result.test.capitalized(),
    monitor = result.monitor.capitalized(),
    figure = listOfNotNull(plain(result.value), result.unit).joinToString(" "),
    lowest = result.lowest?.let(::plain),
    highest = result.highest?.let(::plain),
    outcome = result.outcome.name,
)
