package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.DistanceUnit
import app.otto.model.DoneWhen
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

class SaveConfirmationsTest {
    private val firstWording = object : Random() {
        override fun nextBits(bitCount: Int) = 0
    }
    private val now = Instant.parse("2026-12-13T09:00:00Z")
    private val civic = CarDetails("Honda", "Civic", 2019, null, null)
    private val yearAndEngine = CarDetails(null, null, 2019, Engine.Combustion(2.0, null), null)
    private val miles = SaidDistance(48_200, DistanceUnit.Miles)
    private val today = LocalDate.parse("2026-12-13")
    private val needsFuel = CarSnapshot.NotScanned("Civic", CarSetup(civic, odometer = null, gaps = listOf(CriticalGap.Missing(CriticalDetail.Fuel))), id = CarId("Civic"))

    private val f150NotRead = CarSnapshot.NotScanned(
        "F-150",
        CarSetup(CarDetails("Ford", "F-150", 2016, null, null), odometer = null, gaps = listOf(CriticalGap.Missing(CriticalDetail.Odometer)), readFirst = listOf(CriticalDetail.Engine, CriticalDetail.Fuel)),
        id = CarId("F-150"),
    )

    private fun details(details: CarDetails = CarDetails.None, odometer: SaidDistance? = null, skipped: Set<CriticalDetail> = emptySet(), newCar: Boolean = false) =
        CleanSave.Details(newCar, details, odometer, skipped)

    private fun said(vararg saves: CleanSave, before: TurnWords = TurnWords.None) = SaveConfirmations(firstWording).line(saves.toList(), before)

    private fun after(car: CarSnapshot, carBefore: CarSnapshot = car) = SaveConfirmations(firstWording).followUp(carBefore, car)

    @Test
    fun eachLineFirstReadsAsKevinWroteIt() {
        assertEquals("Nice, your 2019 Honda Civic is in the garage.", said(details(civic, newCar = true)))
        assertEquals("Got it, 2019, 2 liter.", said(details(yearAndEngine)))
        assertEquals("Got it, 48,200 miles.", said(details(odometer = miles)))
        assertEquals("No problem, we'll skip the engine.", said(details(skipped = setOf(CriticalDetail.Engine))))
        assertEquals("Got it, oil change about 3 months ago, at 45,000 miles.", said(CleanSave.ServiceLogged(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.About(3, now), SaidDistance(45_000, DistanceUnit.Miles), today)))
        assertEquals("No problem, I'll skip the oil change.", said(CleanSave.ServiceSkipped(ServiceItem.OilChange)))
    }

    @Test
    fun otherWorkIsConfirmedInTheUsersOwnWords() {
        val belt = checkNotNull(ServiceWork.Described.of("Replaced the serpentine belt"))
        assertEquals("Got it, Replaced the serpentine belt on November 2nd.", said(CleanSave.ServiceLogged(belt, DoneWhen.On(LocalDate.parse("2026-11-02")), null, today)))
    }

    @Test
    fun readingsAreInThePhonesUnitAndADateIsSpokenInWords() {
        assertEquals("Got it, 77,600 kilometres.", said(details(odometer = SaidDistance(77_600, DistanceUnit.Kilometres))))
        assertEquals(
            "Got it, brake pad replacement on September 1st.",
            said(CleanSave.ServiceLogged(ServiceWork.Listed(ServiceItem.BrakePads), DoneWhen.On(LocalDate.parse("2026-09-01")), null, today)),
        )
    }

    @Test
    fun aDayInAnotherYearIsReadBackWithItsYear() {
        val lastYear = CleanSave.ServiceLogged(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse("2025-12-03")), SaidDistance(120_000, DistanceUnit.Miles), today)
        assertEquals("Got it, oil change on December 3rd, 2025, at 120,000 miles.", said(lastYear))
        assertEquals("Got it, oil change on December 3rd, at 120,000 miles.", said(lastYear.copy(done = DoneWhen.On(LocalDate.parse("2026-12-03")))))
    }

    @Test
    fun aWholeCarIsReadBackAsValuesWithNoFieldNames() {
        val cherokee = CarDetails("Jeep", "Cherokee", 1998, Engine.Combustion(4.0, 6), Fuel.Gasoline)
        assertEquals("Got it, 1998 Jeep Cherokee, 4 liter 6-cylinder, gasoline, 170,000 miles.", said(details(cherokee, SaidDistance(170_000, DistanceUnit.Miles))))
    }

    @Test
    fun oneCallThatSavesSeveralThingsGivesOneLine() {
        assertEquals("Got it, 2019, 48,200 miles.", said(details(CarDetails(null, null, 2019, null, null), miles)))
        assertEquals(
            "Nice, your 2019 Honda Civic is in the garage. Got the rest too: 1.5 liter 4-cylinder, 48,200 miles. We'll skip the fuel.",
            said(details(civic.copy(engine = Engine.Combustion(1.5, 4)), miles, setOf(CriticalDetail.Fuel), newCar = true)),
        )
        assertEquals("Got it, 2019. We'll skip the engine and fuel.", said(details(CarDetails(null, null, 2019, null, null), skipped = setOf(CriticalDetail.Fuel, CriticalDetail.Engine))))
    }

    @Test
    fun inSetupTheNextGapIsAskedAndOutsideItOttoWaits() {
        assertEquals(FollowUp("What does it run on, gas, diesel, or something else?", ConfirmNext.GapQuestion), after(needsFuel))
        assertEquals(FollowUp(null, ConfirmNext.Wait), after(gtiWithACatalystCode))
    }

    @Test
    fun anyWordsFromTheModelBeforeTheSaveDropTheOpener() {
        assertEquals("48,200 miles, all saved.", said(details(odometer = miles), before = TurnWords.Said))
        assertEquals("Your 2019 Honda Civic is in the garage.", said(details(civic, newCar = true), before = TurnWords.Said))
        assertEquals("We'll skip the engine.", said(details(skipped = setOf(CriticalDetail.Engine)), before = TurnWords.Said))
        assertEquals(TurnWords.Said, TurnWords.of(modelSpoke = true))
        assertEquals(TurnWords.None, TurnWords.of(modelSpoke = false))
    }

    @Test
    fun aSaveThatFillsTheLastGapClosesSetUpWithAnOpenQuestion() {
        assertEquals(FollowUp("That's all I need. What's going on with the car?", ConfirmNext.CloseOut), after(gtiWithACatalystCode, carBefore = needsFuel))
    }

    @Test
    fun aFirstCarSetUpInOneAnswerClosesSetUp() {
        val setUp = CarSnapshot.NotScanned("Civic", CarSetup(civic, odometer = null, gaps = emptyList()), id = CarId("Civic"))
        assertEquals(ConfirmNext.CloseOut, after(setUp, carBefore = CarSnapshot.NoCar).next)
    }

    @Test
    fun anEngineSizeIsSpokenToOneDecimalAndAWholeSizeWithNone() {
        assertEquals("Got it, 1.6 liter 4-cylinder.", said(details(CarDetails(null, null, null, Engine.Combustion(1.598, 4), null))))
        assertEquals("Got it, 2 liter.", said(details(CarDetails(null, null, null, Engine.Combustion(2.0, null), null))))
    }

    @Test
    fun everyLineUsesEachOfItsWordings() {
        val confirmations = SaveConfirmations(Random(11))
        val saves = listOf(details(civic, newCar = true), details(yearAndEngine), details(skipped = setOf(CriticalDetail.Engine)), CleanSave.ServiceSkipped(ServiceItem.OilChange), CleanSave.ServiceLogged(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.About(3, now), null, today))
        for (save in saves) {
            val lines = List(40) { confirmations.line(listOf(save), TurnWords.None) }.toSet()
            assertEquals(3, lines.size, "$lines")
        }
    }

    @Test
    fun aLineNeverRepeatsItsLastWordingAndUsesEveryWording() {
        val confirmations = SaveConfirmations(Random(7))
        val lines = List(30) { confirmations.line(listOf(details(odometer = miles)), TurnWords.None) }
        assertEquals(emptyList(), lines.zipWithNext().filter { (before, after) -> before == after })
        assertEquals(SaveLine.Details.wordings.size, lines.toSet().size)
    }

    @Test
    fun aNewCarNotReadYetAsksForTheAdapterBeforeTheEngine() {
        assertEquals(FollowUp("Is your adapter plugged in? I can read the rest from your car.", ConfirmNext.GapQuestion), after(f150NotRead, carBefore = CarSnapshot.NoCar))
    }

    @Test
    fun aSaveOnACarStillWaitingForItsReadNeitherRepeatsTheAdapterQuestionNorClosesSetup() {
        val odometerSaved = f150NotRead.copy(setup = f150NotRead.setup.copy(gaps = emptyList()))
        assertEquals(FollowUp(null, ConfirmNext.Wait), after(odometerSaved, carBefore = f150NotRead))
    }
}
