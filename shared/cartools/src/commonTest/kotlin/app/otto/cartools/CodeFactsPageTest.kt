package app.otto.cartools

import app.otto.garage.AdapterPlace
import app.otto.garage.CallRead
import app.otto.garage.LinkState
import app.otto.garage.ScreenRead
import app.otto.garage.playbook.MisfireFinding
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.obd.MonitorId
import app.otto.obd.MonitorTest
import app.otto.obd.MonitorTests
import app.otto.obd.Reading
import app.otto.obd.TestId
import app.otto.obd.TestScale
import app.otto.obd.TestVerdict
import app.otto.voice.PlaybookFacts
import app.otto.voice.PlaybookLookup
import app.otto.voice.TestRun
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CodeFactsPageTest {
    private val cherokee = CarDetails("JEEP", "Cherokee", 1998, Engine.Combustion(4.0, 6), Fuel.Gasoline)
    private val car = CheckedCar()

    private fun TestScope.open(code: String, on: CheckedCar = car): CodeFactsPage = CodeFactsPage(checkedCar, code, backgroundScope, on.reads).also { page ->
        backgroundScope.launch { page.shown.collect {} }
        runCurrent()
    }

    private fun CodeFactsPage.facts(): PlaybookFacts = assertIs<PlaybookLookup.Found>(assertIs<CodeFactsShown.Shown>(shown.value).lookup).playbook

    private fun CodeFactsPage.outcome(): TestRun = checkNotNull(facts().test).outcome

    private fun misfires(inCylinder3: Int): CallRead<MonitorTests> = CallRead.Done(
        Reading.Read(
            MonitorTests.Results(
                mapOf(1 to 0, 2 to 0, 3 to inCylinder3, 4 to 0).entries.associate { (cylinder, count) ->
                    val monitor = MonitorId(0xA1 + cylinder)
                    monitor to Reading.Read(listOf(MonitorTest(monitor, TestId(0x0C), TestScale.Unknown(0x24), count.toDouble(), null, null, TestVerdict.PassedWithNoLimit)))
                },
            ),
        ),
    )

    @Test
    fun theFactsShowAtOnceWhileTheCarIsStillAnswering() = runTest {
        car.tests.value = CallRead.InProgress
        car.idles(totalTrim = 2.0)
        val page = open("P0303")
        assertTrue(page.facts().causes.isNotEmpty())
        assertEquals(0, testScheduler.currentTime)
        assertEquals(TestRun.CannotRun("live data is still starting, so try again in a few seconds"), page.outcome())
        car.tests.value = misfires(inCylinder3 = 41)
        runCurrent()
        assertEquals(MisfireFinding.OneCylinder.said, assertIs<TestRun.Verdict>(page.outcome()).banks.single().said)
    }

    @Test
    fun theTestFollowsTheCarEveryFewSeconds() = runTest {
        val page = open("P0171")
        car.idles(totalTrim = 18.0, seconds = 3)
        runCurrent()
        assertEquals(2, assertIs<TestRun.StepsLeft>(page.outcome()).steps.size)
        car.idles(totalTrim = 18.0)
        advanceTimeBy(CodeFactsPage.REFRESH_EVERY)
        runCurrent()
        assertEquals(1, assertIs<TestRun.StepsLeft>(page.outcome()).steps.size)
    }

    @Test
    fun anAdapterInAnotherCarSaysSoAndShowsNoneOfItsValues() = runTest {
        car.idles(totalTrim = 2.0)
        car.tests.value = misfires(inCylinder3 = 41)
        val page = open("P0303")
        assertIs<TestRun.Verdict>(page.outcome())
        car.place.value = inTheAccord
        runCurrent()
        assertEquals(TestRun.CannotRun(IN_THE_ACCORD), page.outcome())
        assertNull(page.facts().misfire?.counts)
        car.place.value = AdapterPlace.PickedCar
        runCurrent()
        assertIs<TestRun.Verdict>(page.outcome())
    }

    @Test
    fun anAdapterThatDisconnectsSaysSoAndTheFactsStay() = runTest {
        car.idles(totalTrim = 18.0)
        val page = open("P0171")
        car.link.value = LinkState.Idle
        runCurrent()
        assertEquals(TestRun.CannotRun("the adapter is not connected"), page.outcome())
        assertTrue(page.facts().fix.isNotBlank())
    }

    @Test
    fun theFactsAreForTheCarOnThePageNotThePickedOne() = runTest {
        val jeep = CheckedCar(cherokee)
        jeep.garage.value = jeep.garage.value!!.add(CarId("truck"), "Truck").tell(CarId("truck"), CarDetails("FORD", "F-150", 2021, null, null))
        assertEquals("Engine Operating Temp Below Acceptable Range (Chrysler maker code, from a public list)", open("P1281", jeep).facts().meaning)
    }

    @Test
    fun aDetailTheUserCorrectsChangesTheFacts() = runTest {
        val page = open("P1281")
        assertIs<PlaybookLookup.NoPlaybook>(assertIs<CodeFactsShown.Shown>(page.shown.value).lookup)
        car.garage.value = car.garage.value!!.tell(checkedCar, cherokee)
        runCurrent()
        assertIs<PlaybookLookup.Found>(assertIs<CodeFactsShown.Shown>(page.shown.value).lookup)
    }

    @Test
    fun onlyACodeWithATestReadsTheCarAndOnlyWhileThePageIsWatched() = runTest {
        open("P0500")
        assertEquals(emptyList(), car.held)
        val page = CodeFactsPage(checkedCar, "P0171", backgroundScope, car.reads)
        val watching = launch { page.shown.collect {} }
        runCurrent()
        assertEquals(listOf(ScreenRead.entries.toSet()), car.held)
        watching.cancelAndJoin()
        runCurrent()
        assertEquals(emptyList(), car.held)
    }

    @Test
    fun aGarageStillLoadingShowsLoading() = runTest {
        car.garage.value = null
        assertEquals(CodeFactsShown.Loading, open("P0171").shown.value)
    }
}
