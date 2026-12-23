package app.otto.cartools

import app.otto.garage.AdapterPlace
import app.otto.garage.CallRead
import app.otto.garage.LinkState
import app.otto.garage.ScreenRead
import app.otto.obd.MonitorId
import app.otto.obd.MonitorTest
import app.otto.obd.MonitorTests
import app.otto.obd.Reading
import app.otto.obd.TestId
import app.otto.obd.TestScale
import app.otto.obd.TestVerdict
import app.otto.voice.TestOutcome
import app.otto.voice.TestResults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class TestResultsPageTest {
    private val car = CheckedCar()

    private fun TestScope.open(): TestResultsPage = TestResultsPage(checkedCar, backgroundScope, car.reads).also { page ->
        backgroundScope.launch { page.shown.collect {} }
        runCurrent()
    }

    private fun TestScope.shown(page: TestResultsPage): TestResultsShown {
        runCurrent()
        return page.shown.value
    }

    private fun unavailable(why: String) = TestResultsShown.Shown(TestResults.Unavailable(why), canReadAgain = false)

    private fun results(vararg verdicts: Pair<Double, TestVerdict>): CallRead<MonitorTests> {
        val monitor = MonitorId(1)
        val tests = verdicts.map { (value, verdict) -> MonitorTest(monitor, TestId(1), TestScale.Unknown(0), value, null, null, verdict) }
        return CallRead.Done(Reading.Read(MonitorTests.Results(mapOf(monitor to Reading.Read(tests)))))
    }

    @Test
    fun theFailedTestsComeFirstThenThoseCloseToTheirLimitThenTheRestInTheCarsOrder() = runTest {
        val page = open()
        assertEquals(TestResultsShown.Reading, page.shown.value)
        car.tests.value = results(
            1.0 to TestVerdict.NotRunYet,
            2.0 to TestVerdict.PassedCloseToLimit,
            3.0 to TestVerdict.PassedWithMargin,
            4.0 to TestVerdict.Failed,
        )
        val tests = assertIs<TestResults.Reported>(assertIs<TestResultsShown.Shown>(shown(page)).results).tests
        assertEquals(listOf(4.0, 2.0, 1.0, 3.0), tests.map { it.value })
        assertEquals(TestOutcome.Failed, tests.first().outcome)
    }

    @Test
    fun anAdapterInAnotherCarSaysSoAndShowsNoneOfItsResults() = runTest {
        car.tests.value = results(4.0 to TestVerdict.Failed)
        car.place.value = inTheAccord
        val page = open()
        assertEquals(unavailable(IN_THE_ACCORD), page.shown.value)
        assertEquals("The adapter is plugged into another car from the garage, the Accord, so it does not read this car.", TestResults.Unavailable(IN_THE_ACCORD).sentence)
        car.place.value = AdapterPlace.PickedCar
        assertIs<TestResults.Reported>(assertIs<TestResultsShown.Shown>(shown(page)).results)
    }

    @Test
    fun withNoAdapterThePageSaysSoAndReadsOnceItConnects() = runTest {
        car.link.value = LinkState.Idle
        val page = open()
        assertEquals(unavailable("the adapter is not connected"), page.shown.value)
        car.link.value = CheckedCar.connected
        car.tests.value = CallRead.InProgress
        assertEquals(TestResultsShown.Reading, shown(page))
    }

    @Test
    fun resultsAlreadyReadFromThisCarStayWhenTheAdapterIsUnplugged() = runTest {
        car.tests.value = results(4.0 to TestVerdict.Failed)
        val page = open()
        val read = assertIs<TestResultsShown.Shown>(page.shown.value).results
        car.link.value = LinkState.Idle
        assertEquals(read, assertIs<TestResultsShown.Shown>(shown(page)).results)
    }

    @Test
    fun anotherCarsResultsDoNotShowAfterTheAdapterIsUnpluggedFromIt() = runTest {
        car.tests.value = results(4.0 to TestVerdict.Failed)
        car.link.value = LinkState.Idle
        car.place.value = AdapterPlace.NotReadYet
        assertEquals(unavailable("the adapter is not connected"), open().shown.value)
    }

    @Test
    fun readAgainShowsReadingThenTheNewResults() = runTest {
        car.tests.value = results(4.0 to TestVerdict.Failed)
        val page = open()
        page.readAgain()
        assertEquals(TestResultsShown.Reading, shown(page))
        assertEquals(1, car.timesAskedAgain)
        car.tests.value = results(5.0 to TestVerdict.PassedWithMargin)
        assertEquals(5.0, assertIs<TestResults.Reported>(assertIs<TestResultsShown.Shown>(shown(page)).results).tests.single().value)
    }

    @Test
    fun duringACallReadAgainLeavesTheCallsResultsAlone() = runTest {
        car.tests.value = results(4.0 to TestVerdict.Failed)
        car.calling.value = true
        assertReadAgainKeepsTheResults(open())
    }

    @Test
    fun withTheAdapterAwayReadAgainKeepsTheLastResults() = runTest {
        car.tests.value = results(4.0 to TestVerdict.Failed)
        car.link.value = LinkState.Idle
        assertReadAgainKeepsTheResults(open())
    }

    private fun TestScope.assertReadAgainKeepsTheResults(page: TestResultsPage) {
        val before = assertIs<TestResultsShown.Shown>(page.shown.value)
        assertIs<TestResults.Reported>(before.results)
        assertEquals(false, before.canReadAgain)
        page.readAgain()
        assertEquals(before, shown(page))
        assertEquals(0, car.timesAskedAgain)
    }

    @Test
    fun aRetryInTheBackgroundKeepsWhatThePageSays() = runTest {
        car.tests.value = CallRead.Done(Reading.NotRead.NoData)
        val page = open()
        val failed = page.shown.value
        assertIs<TestResults.Unavailable>(assertIs<TestResultsShown.Shown>(failed).results)
        car.tests.value = CallRead.InProgress
        assertEquals(failed, shown(page))
    }

    @Test
    fun anOlderCarAndACarThatReportsNothingSaySo() = runTest {
        car.tests.value = CallRead.Done(Reading.Read(MonitorTests.OlderProtocol))
        val page = open()
        assertEquals(TestResultsShown.Shown(TestResults.OlderProtocol, canReadAgain = true), page.shown.value)
        car.tests.value = CallRead.Done(Reading.Read(MonitorTests.NoneSupported))
        assertEquals(TestResultsShown.Shown(TestResults.NoneReported, canReadAgain = true), shown(page))
    }

    @Test
    fun theMonitorTestsAreHeldOnlyWhileThePageIsWatched() = runTest {
        val page = TestResultsPage(checkedCar, backgroundScope, car.reads)
        val watching = launch { page.shown.collect {} }
        runCurrent()
        assertEquals(listOf(setOf(ScreenRead.MonitorTests)), car.held)
        watching.cancelAndJoin()
        runCurrent()
        assertEquals(emptyList(), car.held)
    }
}
