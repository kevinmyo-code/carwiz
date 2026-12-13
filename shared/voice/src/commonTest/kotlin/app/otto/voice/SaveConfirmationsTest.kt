package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.DistanceUnit
import app.otto.model.DoneWhen
import app.otto.model.Engine
import app.otto.model.ServiceItem
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class SaveConfirmationsTest {
    private val firstWording = object : Random() {
        override fun nextBits(bitCount: Int) = 0
    }
    private val now = Instant.parse("2026-12-13T09:00:00Z")
    private val civic = CarDetails("Honda", "Civic", 2019, null, null)
    private val yearAndEngine = CarDetails(null, null, 2019, Engine.Combustion(2.0, null), null)
    private val miles = SaidDistance(48_200, DistanceUnit.Miles)
    private val needsFuel = CarSnapshot.NotScanned("Civic", CarSetup(civic, odometer = null, gaps = listOf(CriticalGap.Missing(CriticalDetail.Fuel))))

    private fun details(details: CarDetails = CarDetails.None, odometer: SaidDistance? = null, skipped: Set<CriticalDetail> = emptySet(), newCar: Boolean = false) =
        CleanSave.Details(newCar, details, odometer, skipped)

    private fun said(vararg saves: CleanSave, car: CarSnapshot = gtiWithACatalystCode, carBefore: CarSnapshot = car, before: TurnWords = TurnWords.None) =
        SaveConfirmations(firstWording).confirm(saves.toList(), carBefore, car, before)

    @Test
    fun eachLineFirstReadsAsKevinWroteIt() {
        assertEquals("Added your 2019 Honda Civic to your garage.", said(details(civic, newCar = true)).words)
        assertEquals("Got it, saved your year, 2019, and engine, 2.0 litre.", said(details(yearAndEngine)).words)
        assertEquals("Got it, 48,200 miles.", said(details(odometer = miles)).words)
        assertEquals("No problem, we'll skip the engine.", said(details(skipped = setOf(CriticalDetail.Engine))).words)
        assertEquals("Logged your oil change, about 3 months ago, at 45,000 miles.", said(CleanSave.ServiceLogged(ServiceItem.OilChange, DoneWhen.About(3, now), SaidDistance(45_000, DistanceUnit.Miles))).words)
        assertEquals("No problem, I'll skip the oil change.", said(CleanSave.ServiceSkipped(ServiceItem.OilChange)).words)
    }

    @Test
    fun readingsAreInThePhonesUnitAndADateIsSpokenInWords() {
        assertEquals("Got it, 77,600 kilometres.", said(details(odometer = SaidDistance(77_600, DistanceUnit.Kilometres))).words)
        assertEquals(
            "Logged your brake pad replacement, on September 1, 2026.",
            said(CleanSave.ServiceLogged(ServiceItem.BrakePads, DoneWhen.On(Instant.parse("2026-09-01T00:00:00Z")), null)).words,
        )
    }

    @Test
    fun oneCallThatSavesSeveralThingsGivesOneLine() {
        assertEquals("Got it, saved your year, 2019, and odometer, 48,200 miles.", said(details(CarDetails(null, null, 2019, null, null), miles)).words)
        assertEquals(
            "Added your 2019 Honda Civic to your garage. Also saved your engine, 1.5 litre 4-cylinder, and odometer, 48,200 miles. We'll skip the fuel.",
            said(details(civic.copy(engine = Engine.Combustion(1.5, 4)), miles, setOf(CriticalDetail.Fuel), newCar = true)).words,
        )
        assertEquals("Got it, saved your year, 2019. We'll skip the engine and fuel.", said(details(CarDetails(null, null, 2019, null, null), skipped = setOf(CriticalDetail.Fuel, CriticalDetail.Engine))).words)
    }

    @Test
    fun inSetupTheNextGapIsAskedAndOutsideItOttoWaits() {
        assertEquals(Confirmation("Got it, 48,200 miles. What fuel does your car take?", ConfirmNext.GapQuestion), said(details(odometer = miles), car = needsFuel))
        assertEquals(Confirmation("Got it, 48,200 miles.", ConfirmNext.Wait), said(details(odometer = miles)))
    }

    @Test
    fun anyWordsFromTheModelBeforeTheSaveDropTheOpenerAndEveryQuestion() {
        assertEquals(Confirmation("48,200 miles.", ConfirmNext.Wait), said(details(odometer = miles), car = needsFuel, before = TurnWords.Said))
        assertEquals(Confirmation("We'll skip the engine.", ConfirmNext.Wait), said(details(skipped = setOf(CriticalDetail.Engine)), car = needsFuel, before = TurnWords.Said))
        assertEquals(Confirmation("48,200 miles.", ConfirmNext.Wait), said(details(odometer = miles), carBefore = needsFuel, before = TurnWords.Said))
        assertEquals(TurnWords.Said, TurnWords.of(modelSpoke = true))
        assertEquals(TurnWords.Said, TurnWords.of(modelSpoke = true))
        assertEquals(TurnWords.None, TurnWords.of(modelSpoke = false))
    }

    @Test
    fun aSaveThatFillsTheLastGapClosesSetUpWithAnOpenQuestion() {
        assertEquals(Confirmation("Got it, 48,200 miles. That's all I need. What can I help you with?", ConfirmNext.CloseOut), said(details(odometer = miles), carBefore = needsFuel))
        assertEquals(Confirmation("Got it, 48,200 miles.", ConfirmNext.Wait), said(details(odometer = miles)))
    }

    @Test
    fun aFirstCarSetUpInOneAnswerClosesSetUp() {
        val setUp = CarSnapshot.NotScanned("Civic", CarSetup(civic, odometer = null, gaps = emptyList()))
        assertEquals(ConfirmNext.CloseOut, said(details(civic, miles, newCar = true), car = setUp, carBefore = CarSnapshot.NoCar).next)
    }

    @Test
    fun anEngineSizeIsSpokenToOneDecimal() {
        assertEquals("Got it, saved your engine, 1.6 litre 4-cylinder.", said(details(CarDetails(null, null, null, Engine.Combustion(1.598, 4), null))).words)
        assertEquals("Got it, saved your engine, 2.0 litre.", said(details(CarDetails(null, null, null, Engine.Combustion(2.0, null), null))).words)
    }

    @Test
    fun everyLineUsesEachOfItsWordings() {
        val confirmations = SaveConfirmations(Random(11))
        val saves = listOf(details(civic, newCar = true), details(yearAndEngine), details(skipped = setOf(CriticalDetail.Engine)), CleanSave.ServiceSkipped(ServiceItem.OilChange))
        for (save in saves) {
            val lines = List(40) { confirmations.confirm(listOf(save), gtiWithACatalystCode, gtiWithACatalystCode, TurnWords.None).words }.toSet()
            assertEquals(3, lines.size, "$lines")
        }
    }

    @Test
    fun aLineNeverRepeatsItsLastWordingAndUsesEveryWording() {
        val confirmations = SaveConfirmations(Random(7))
        val lines = List(30) { confirmations.confirm(listOf(details(odometer = miles)), gtiWithACatalystCode, gtiWithACatalystCode, TurnWords.None).words }
        assertEquals(emptyList(), lines.zipWithNext().filter { (before, after) -> before == after })
        assertEquals(SaveLine.Odometer.wordings.size, lines.toSet().size)
    }
}
