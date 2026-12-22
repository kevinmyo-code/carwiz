package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.DistanceUnit
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class SaveCarDetailsTest {
    private val book = RecordingBook()
    private val now = Instant.parse("2026-12-12T09:00:00Z")
    private val live = LiveWindow(secondsIn(0), LiveState.NoAdapter, emptyList())
    private val lastWeek = OdometerReading(Miles(64_000), now - 7.days, OdometerSource.Told)

    private suspend fun answer(vararg arguments: Pair<String, String>, into: CarDetailsBook = book, units: Units = Units.UsCustomary) =
        OttoTool.answer(ModelEvent.ToolCall("save_car_details", mapOf(*arguments)), toolPorts(FakeCarReadings(live), into), units, now, TimeZone.UTC)

    private suspend fun save(vararg arguments: Pair<String, String>, into: CarDetailsBook = book, units: Units = Units.UsCustomary) =
        answer(*arguments, into = into, units = units).told

    @Test
    fun aCleanSaveComesBackAsTheDetailsSavedInThePhonesUnit() = runTest {
        val answer = answer("year" to "2019", "engine_liters" to "2.0", "odometer_kilometres" to "48200", "not_known" to "fuel", units = Units.Metric)
        val details = CarDetails(null, null, 2019, Engine.Combustion(2.0, null), null)
        assertEquals(CleanSave.Details(false, details, SaidDistance(48_200, DistanceUnit.Kilometres), setOf(CriticalDetail.Fuel)), (answer as ToolAnswer.Saved).save)
    }

    @Test
    fun theFirstCarComesBackAsANewCar() = runTest {
        val answer = answer("make" to "Honda", into = RecordingBook(SavedOn.NewCar))
        assertEquals(CleanSave.Details(true, CarDetails("Honda", null, null, null, null), null, emptySet()), (answer as ToolAnswer.Saved).save)
    }

    @Test
    fun aSaveWithAnythingToAskTheUserIsNotClean() = runTest {
        val asks = listOf(
            answer("make" to "Toyota", "odometer_miles" to "6400", into = RecordingBook(last = lastWeek)),
            answer("make" to "Toyota", "year" to "soon"),
            answer("make" to "\u0007"),
            answer(),
        )
        assertEquals(emptyList(), asks.filterIsInstance<ToolAnswer.Saved>())
    }

    @Test
    fun everyDetailTheModelSendsIsSavedAsTheCarsDetailsAndConfirmed() = runTest {
        val result = save(
            "make" to "Toyota",
            "model" to "Corolla",
            "year" to "2018",
            "engine_liters" to "1.8",
            "cylinders" to "4",
            "fuel" to "Hybrid",
            "odometer_miles" to "64000",
        )
        assertEquals(listOf(SavedDetails(CarDetails("Toyota", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Hybrid), Miles(64_000))), book.saved)
        assertEquals("Saved make Toyota, model Corolla, year 2018, engine 1.8 L with 4 cylinders, fuel Hybrid, odometer 64000 miles.", result)
    }

    @Test
    fun aMetricPhoneTakesTheOdometerInKilometresAndSavesItInMiles() = runTest {
        val result = save("odometer_kilometres" to "100000", units = Units.Metric)
        assertEquals(listOf(SavedDetails(CarDetails.None, Miles(62_137))), book.saved)
        assertEquals("Saved odometer 100000 kilometres.", result)
    }

    @Test
    fun aMetricPhoneDoesNotReadAnOdometerSentInMiles() = runTest {
        save("make" to "Toyota", "odometer_miles" to "64000", units = Units.Metric)
        assertEquals(listOf(SavedDetails(CarDetails("Toyota", null, null, null, null), null)), book.saved)
    }

    @Test
    fun anOdometerFarBelowTheLastReadingIsHeldBackWhileTheOtherDetailsSave() = runTest {
        val book = RecordingBook(last = lastWeek)
        val result = save("make" to "Toyota", "odometer_miles" to "6400", into = book)
        assertEquals(listOf(SavedDetails(CarDetails("Toyota", null, null, null, null), null)), book.saved)
        assertEquals(
            "Saved make Toyota. The odometer was not saved: 6400 miles is far below the last reading, 64000 miles told by the user " +
                "on 2026-12-05. Check the number with the user. If they confirm it, send it again with odometer_confirmed true.",
            result,
        )
    }

    @Test
    fun anOdometerFurtherAboveThanTheCarCouldHaveDrivenIsHeldBackInThePhonesUnit() = runTest {
        val book = RecordingBook(last = lastWeek)
        val result = save("odometer_kilometres" to "1030000", into = book, units = Units.Metric)
        assertEquals(emptyList(), book.saved)
        assertEquals(
            "Nothing was saved. The odometer was not saved: 1030000 kilometres is more than the car could have driven since " +
                "the last reading, 102998 kilometres told by the user on 2026-12-05. Check the number with the user. If they confirm it, send it " +
                "again with odometer_confirmed true.",
            result,
        )
    }

    @Test
    fun aFirstOdometerAboveAMillionMilesIsHeldBack() = runTest {
        val result = save("make" to "Toyota", "odometer_miles" to "6400000")
        assertEquals(listOf(SavedDetails(CarDetails("Toyota", null, null, null, null), null)), book.saved)
        assertEquals(
            "Saved make Toyota. The odometer was not saved: 6400000 miles is more than a car's odometer is likely to show. " +
                "Check the number with the user. If they confirm it, send it again with odometer_confirmed true.",
            result,
        )
    }

    @Test
    fun aConfirmedFirstOdometerAboveAMillionMilesIsSaved() = runTest {
        assertEquals("Saved odometer 1200000 miles.", save("odometer_miles" to "1200000", "odometer_confirmed" to "true"))
    }

    @Test
    fun aConfirmedOdometerIsSavedEvenFarBelowTheLastReading() = runTest {
        val book = RecordingBook(last = lastWeek)
        assertEquals("Saved odometer 6400 miles.", save("odometer_miles" to "6400", "odometer_confirmed" to "true", into = book))
        assertEquals(listOf(SavedDetails(CarDetails.None, Miles(6_400))), book.saved)
    }

    @Test
    fun aPlausibleOdometerSavesWithoutConfirming() = runTest {
        val book = RecordingBook(last = lastWeek)
        assertEquals("Saved odometer 64300 miles.", save("odometer_miles" to "64300", into = book))
        assertEquals(listOf(SavedDetails(CarDetails.None, Miles(64_300))), book.saved)
    }

    @Test
    fun detailsTheUserDoesNotKnowAreSavedAsNotKnown() = runTest {
        val result = save("make" to "Toyota", "not_known" to "Engine, odometer")
        assertEquals(listOf(SavedDetails(CarDetails("Toyota", null, null, null, null), null, setOf(CriticalDetail.Engine, CriticalDetail.Odometer))), book.saved)
        assertEquals(
            "Saved make Toyota. Noted that the user does not know the engine, odometer. Do not ask for it again, and say so when it limits your answer.",
            result,
        )
    }

    @Test
    fun aDetailGivenAndNotKnownInOneCallIsSavedAsGiven() = runTest {
        save("year" to "2016", "odometer_miles" to "88000", "not_known" to "year, odometer, fuel")
        assertEquals(listOf(SavedDetails(CarDetails(null, null, 2016, null, null), Miles(88_000), setOf(CriticalDetail.Fuel))), book.saved)
    }

    @Test
    fun onlyNotKnownStillSavesAndCanStartTheFirstCar() = runTest {
        val book = RecordingBook(SavedOn.NewCar)
        val result = save("not_known" to "make", into = book)
        assertEquals(listOf(SavedDetails(CarDetails.None, null, setOf(CriticalDetail.Make))), book.saved)
        assertEquals(
            "Added the user's first car to the garage. Noted that the user does not know the make. Do not ask for it again, and say so when it limits your answer.",
            result,
        )
    }

    @Test
    fun everyDetailTheFactsSayOttoStillNeedsCanBeSentBackAsNotKnown() = runTest {
        val needed = OttoBrief.facts(CarSnapshot.NoCar, AdapterSeen.Never, issuesNotLookedUp, Recall.Known.Nothing, Units.UsCustomary, TimeZone.UTC)
            .lines().single { it.startsWith(STILL_NEED) }.removePrefix(STILL_NEED).removeSuffix(".")
        val result = save("not_known" to needed)
        assertEquals(CriticalDetail.entries.toSet(), book.saved.single().notKnown)
        assertTrue("Not understood" !in result, result)
    }

    @Test
    fun anUnknownNotKnownNameIsNamedAndTheRestSaved() = runTest {
        val result = save("not_known" to "colour, fuel")
        assertEquals(listOf(SavedDetails(CarDetails.None, null, setOf(CriticalDetail.Fuel))), book.saved)
        assertTrue(result.endsWith("Not understood, so not saved: not_known \"colour\"."), result)
    }

    @Test
    fun aMakeAndModelLoseControlCharactersAndStopAtFortyCharacters() = runTest {
        save("make" to "Toy\u0000ota\u202E\n", "model" to "Corolla " + "x".repeat(60))
        assertEquals(CarDetails("Toyota", "Corolla " + "x".repeat(32), null, null, null), book.saved.single().details)
    }

    @Test
    fun aMakeOfOnlyControlCharactersIsNotSaved() = runTest {
        assertEquals("Nothing was saved.", save("make" to "\u0007\u200B"))
        assertEquals(emptyList(), book.saved)
    }

    @Test
    fun aModelYearRunsFrom1981ToNextYearByTheClock() = runTest {
        save("year" to "1981")
        save("year" to "2027")
        assertEquals(listOf(1981, 2027), book.saved.map { it.details.year })
        assertEquals("Nothing was saved. Not understood, so not saved: year \"1980\" (send a model year from 1981 to 2027).", save("year" to "1980"))
        assertEquals("Nothing was saved. Not understood, so not saved: year \"2028\" (send a model year from 1981 to 2027).", save("year" to "2028"))
    }

    @Test
    fun anEngineSizeInCubicCentimetresIsSentBackAsLiters() = runTest {
        assertEquals(
            "Nothing was saved. Not understood, so not saved: engine_liters \"1998\" (send liters from 0.5 to 10.0, such as 2.0 for a 1998 cc engine).",
            save("engine_liters" to "1998"),
        )
        assertEquals(emptyList(), book.saved)
    }

    @Test
    fun anEngineFrom0Point5To10LitersWith1To16CylindersIsSaved() = runTest {
        save("engine_liters" to "0.5", "cylinders" to "1")
        save("engine_liters" to "10", "cylinders" to "16")
        assertEquals(listOf(Engine.Combustion(0.5, 1), Engine.Combustion(10.0, 16)), book.saved.map { it.details.engine })
    }

    @Test
    fun aCylinderCountOutsideOneToSixteenIsNotSaved() = runTest {
        assertEquals(
            "Saved engine 2.0 L. Not understood, so not saved: cylinders \"24\" (send 1 to 16).",
            save("engine_liters" to "2.0", "cylinders" to "24"),
        )
    }

    @Test
    fun aWholeNumberSentAsADecimalStillReads() = runTest {
        save("year" to "2018.0", "odometer_miles" to "64000.0")
        assertEquals(listOf(SavedDetails(CarDetails(null, null, 2018, null, null), Miles(64_000))), book.saved)
    }

    @Test
    fun anElectricMotorNeedsNoEngineSize() = runTest {
        assertEquals("Saved an electric motor.", save("electric_motor" to "true"))
        assertEquals(Engine.ElectricMotor, book.saved.single().details.engine)
    }

    @Test
    fun onlyTheDetailsSentAreSaved() = runTest {
        save("make" to "Subaru", "model" to " ")
        assertEquals(listOf(SavedDetails(CarDetails("Subaru", null, null, null, null), null)), book.saved)
    }

    @Test
    fun aValueOttoCannotReadIsNamedAndNotSaved() = runTest {
        val result = save("make" to "Toyota", "year" to "soon", "fuel" to "Steam", "odometer_miles" to "-5", "engine_liters" to "big", "electric_motor" to "maybe")
        assertEquals(listOf(SavedDetails(CarDetails("Toyota", null, null, null, null), null)), book.saved)
        assertEquals(
            "Saved make Toyota. Not understood, so not saved: year \"soon\" (send a model year from 1981 to 2027), engine_liters \"big\" " +
                "(send liters from 0.5 to 10.0, such as 2.0 for a 1998 cc engine), electric_motor \"maybe\", fuel \"Steam\", odometer_miles \"-5\".",
            result,
        )
    }

    @Test
    fun aTwinTurboEngineKeepsItsNameAndItsTurbo() = runTest {
        val result = save("engine_liters" to "3.5", "cylinders" to "6", "engine_name" to " twin turbo EcoBoost ")
        assertEquals(Engine.Combustion(3.5, 6, induction = Induction.Turbocharged, name = "twin turbo EcoBoost"), book.saved.single().details.engine)
        assertEquals("Saved engine 3.5 L with 6 cylinders twin turbo EcoBoost.", result)
    }

    @Test
    fun anEngineNameSaysWhichChargerItHas() = runTest {
        save("engine_liters" to "6.2", "engine_name" to "Supercharged Hellcat")
        save("engine_liters" to "1.4", "engine_name" to "TSI Twincharger")
        save("engine_liters" to "3.5", "engine_name" to "V6 Eco Boost")
        save("engine_liters" to "5.7", "engine_name" to "Hemi")
        assertEquals(
            listOf(Induction.Supercharged, Induction.Twincharged, Induction.Turbocharged, null),
            book.saved.map { (it.details.engine as Engine.Combustion).induction },
        )
    }

    @Test
    fun anEngineNameWithoutAnEngineSizeIsNotSaved() = runTest {
        assertEquals("Nothing was saved. Not understood, so not saved: engine_name without engine_liters.", save("engine_name" to "EcoBoost"))
    }

    @Test
    fun cylindersWithoutAnEngineSizeAreNotSaved() = runTest {
        assertEquals("Nothing was saved. Not understood, so not saved: cylinders without engine_liters.", save("cylinders" to "4"))
        assertEquals(emptyList(), book.saved)
    }

    @Test
    fun withNothingToSaveTheCarIsLeftAlone() = runTest {
        assertEquals("Nothing was saved.", save())
        assertEquals("Nothing was saved. Not understood, so not saved: year \"soon\" (send a model year from 1981 to 2027).", save("year" to "soon"))
        assertEquals(emptyList(), book.saved)
    }

    @Test
    fun ottoHearsWhenTheDetailsStartedTheUsersFirstCar() = runTest {
        assertEquals("Added the user's first car to the garage. Saved make Subaru.", save("make" to "Subaru", into = RecordingBook(SavedOn.NewCar)))
    }

    @Test
    fun theOdometerParameterNamesThePhonesDistanceUnit() {
        val metric = OttoTool.SaveCarDetails.parameters(Units.Metric)
        assertEquals("What the odometer shows now, in kilometres.", metric.single { it.name == "odometer_kilometres" }.description)
        assertTrue(metric.none { it.name == "odometer_miles" })
    }

    @Test
    fun theToolDeclaresEveryDetailItReadsAndRequiresNone() {
        val parameters = OttoTool.SaveCarDetails.parameters(Units.UsCustomary)
        assertEquals(
            listOf("make", "model", "year", "engine_liters", "cylinders", "electric_motor", "fuel", "odometer_miles", "odometer_confirmed", "not_known", "engine_name"),
            parameters.map { it.name },
        )
        assertEquals(emptyList(), parameters.filter { it.required })
        assertEquals(ParameterType.OneOf(Fuel.entries.map { it.name }), parameters.single { it.name == "fuel" }.type)
    }

    private companion object {
        const val STILL_NEED = "- Details you still need, after any safety problem: "
    }
}
