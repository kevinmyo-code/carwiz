package app.otto.cartools

import app.otto.garage.Garage
import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.voice.KnowledgeLookup
import app.otto.voice.KnowledgePack
import app.otto.voice.OwnerReports
import app.otto.voice.RecallCampaign
import app.otto.voice.VehicleKey
import app.otto.voice.VehicleKnowledge
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class RecallsPageTest {
    private val m3 = VehicleKey("BMW", "M3", 2011)
    private val garage = MutableStateFlow<Garage?>(Garage().add(checkedCar, "M3").tell(checkedCar, CarDetails("BMW", "M3", 2011, null, null)))
    private val asked = mutableListOf<VehicleKey>()
    private var answer: KnowledgeLookup = KnowledgeLookup.Loading
    private val knowledge = VehicleKnowledge { vehicle -> answer.also { asked += vehicle } }

    private fun TestScope.open(): RecallsPage = RecallsPage(checkedCar, backgroundScope, garage, knowledge).also { page ->
        backgroundScope.launch { page.shown.collect {} }
        runCurrent()
    }

    private fun recall(campaign: String, on: String, parkIt: Boolean = false, parkOutside: Boolean = false) =
        RecallCampaign(campaign, "SERVICE BRAKES, HYDRAULIC:ABS", "", "", "", LocalDate.parse(on), parkIt, parkOutside, overTheAir = false, filedUnder = listOf("M3"))

    private fun found(vararg recalls: RecallCampaign) =
        KnowledgeLookup.Found(KnowledgePack(listOf("M3"), Instant.parse("2026-12-10T09:30:00Z"), stale = false, recalls.toList(), OwnerReports(0, emptyList())))

    @Test
    fun recallsThatSayParkItComeFirstThenTheNewest() = runTest {
        answer = found(recall("old", "2015-01-01"), recall("outside", "2016-01-01", parkOutside = true), recall("new", "2022-01-01"), recall("park", "2018-01-01", parkIt = true))
        val shown = assertIs<RecallsShown.Shown>(open().shown.value)
        assertEquals(m3, shown.vehicle)
        assertEquals(listOf("park", "outside", "new", "old"), shown.pack.recalls.map { it.campaignNumber })
    }

    @Test
    fun aCarWithoutItsYearAsksForItAndLooksUpOnceItIsKnown() = runTest {
        answer = KnowledgeLookup.NotMatched
        garage.value = Garage().add(checkedCar, "M3").tell(checkedCar, CarDetails("BMW", null, null, null, null))
        val page = open()
        assertEquals(RecallsShown.DetailsNeeded(listOf(CriticalDetail.Model, CriticalDetail.Year)), page.shown.value)
        assertEquals(emptyList(), asked)
        garage.value = garage.value!!.tell(checkedCar, CarDetails(null, "M3", 2011, null, null))
        runCurrent()
        assertEquals(RecallsShown.NotMatched(m3), page.shown.value)
    }

    @Test
    fun recordsStillLoadingAreAskedForAgainUntilTheyCome() = runTest {
        val page = open()
        assertEquals(RecallsShown.Loading, page.shown.value)
        advanceTimeBy(4.seconds)
        assertEquals(2, asked.size)
        assertEquals(RecallsShown.Loading, page.shown.value)
        answer = found()
        advanceTimeBy(5.seconds)
        assertIs<RecallsShown.Shown>(page.shown.value)
        advanceTimeBy(5.minutes)
        assertEquals(3, asked.size)
    }

    @Test
    fun recordsThatNeverFinishLoadingEndAsUnavailableAndCanBeTriedAgain() = runTest {
        val page = open()
        advanceTimeBy(5.minutes)
        assertEquals(RecallsShown.Unavailable(m3), page.shown.value)
        assertEquals(6, asked.size)
        page.tryAgain()
        runCurrent()
        assertEquals(RecallsShown.Loading, page.shown.value)
        page.tryAgain()
        runCurrent()
        assertEquals(7, asked.size)
    }

    @Test
    fun aFailedLookupIsUnavailableAtOnceAndATryAgainCanSucceed() = runTest {
        answer = KnowledgeLookup.Unavailable("the backend could not be reached")
        val page = open()
        assertEquals(RecallsShown.Unavailable(m3), page.shown.value)
        answer = found()
        page.tryAgain()
        runCurrent()
        assertIs<RecallsShown.Shown>(page.shown.value)
    }

    @Test
    fun aChangeToTheCarThatRecallsDoNotDependOnLooksNothingUpAgain() = runTest {
        answer = found()
        open()
        garage.value = garage.value!!.readOdometer(checkedCar, OdometerReading(Miles(90_000), Instant.parse("2026-12-10T09:30:00Z"), OdometerSource.Told))
        runCurrent()
        assertEquals(listOf(m3), asked)
    }
}
