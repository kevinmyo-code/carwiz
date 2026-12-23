package app.otto.graph

import app.otto.cartools.CodeFactsShown
import app.otto.cartools.TestResultsShown
import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.voice.PlaybookLookup
import app.otto.voice.TestResults
import app.otto.voice.TestRun
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class OwnCarChecksTest {
    private val gti = CarId("gti")
    private val accord = CarId("accord")
    private val gtiVin = Vin.parse("2T1BURHE0JC000001")!!
    private val accordVin = Vin.parse("1HGCM82633A004352")!!
    private val readings = arrayOf(
        "0100" to "410008180000",
        "0105" to "41057B",
        "010C" to "410C0BB8",
        "010D" to "410D00",
        "0600" to "460080000000",
        "0601" to "4601010A0BB800000FA0",
    )

    private suspend fun TestScope.phoneIn(vin: Vin): CallPhone = CallPhone(this, FakeCar(vin, *readings)).also { phone ->
        phone.graph.garage.load()
        phone.graph.garage.update { it.add(accord, "Accord", accordVin).add(gti, "GTI", gtiVin) }
        phone.connect()
    }

    private fun <T> TestScope.watch(shown: StateFlow<T>) = launch { shown.collect {} }.also { advanceTimeBy(10.seconds) }

    @Test
    fun withNoCallAPageReadsTheCarsOwnTestsAndStopsReadingWhenItCloses() = runTest {
        val phone = phoneIn(gtiVin)
        val page = phone.graph.carChecks.testResults(gti, backgroundScope)
        val open = watch(page.shown)
        assertEquals(1, assertIs<TestResults.Reported>(assertIs<TestResultsShown.Shown>(page.shown.value).results).tests.size)
        open.cancelAndJoin()
        runCurrent()
        assertEquals(CallRead.NoAdapter, phone.graph.carWatch.reads.testsNow.value)
    }

    @Test
    fun theAdapterInAnotherGarageCarGivesThisPageNoneOfItsReadings() = runTest {
        val phone = phoneIn(accordVin)
        val results = phone.graph.carChecks.testResults(gti, backgroundScope)
        val facts = phone.graph.carChecks.codeFacts(gti, "P0171", backgroundScope)
        val pages = listOf(watch(results.shown), watch(facts.shown))
        assertContains(assertIs<TestResults.Unavailable>(assertIs<TestResultsShown.Shown>(results.shown.value).results).reason, "the Accord")
        val found = assertIs<PlaybookLookup.Found>(assertIs<CodeFactsShown.Shown>(facts.shown.value).lookup).playbook
        assertContains(assertIs<TestRun.CannotRun>(found.test?.outcome).reason, "the Accord")
        pages.forEach { it.cancelAndJoin() }
    }

    @Test
    fun aCodePageKeepsTheCarSampledUntilItClosesAndACallCarriesOn() = runTest {
        val phone = phoneIn(gtiVin)
        val facts = phone.graph.carChecks.codeFacts(gti, "P0171", backgroundScope)
        val open = watch(facts.shown)
        phone.call()
        open.cancelAndJoin()
        runCurrent()
        assertEquals(true, phone.graph.carWatch.live.value.samples.isNotEmpty())
        phone.graph.currentCall.end()
        advanceTimeBy(10.seconds)
        assertEquals(CallLive.Off, phone.graph.carWatch.live.value)
    }
}
