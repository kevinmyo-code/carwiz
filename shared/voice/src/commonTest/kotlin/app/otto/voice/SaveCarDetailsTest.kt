package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class SaveCarDetailsTest {
    private val book = RecordingBook()
    private val live = LiveWindow(secondsIn(0), LiveState.NoAdapter, emptyList())

    private suspend fun save(vararg arguments: Pair<String, String>, into: CarDetailsBook = book) =
        OttoTool.answer(ModelEvent.ToolCall("save_car_details", mapOf(*arguments)), live, into)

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
            "Saved make Toyota. Not understood, so not saved: year \"soon\", engine_liters \"big\", electric_motor \"maybe\", fuel \"Steam\", odometer_miles \"-5\".",
            result,
        )
    }

    @Test
    fun cylindersWithoutAnEngineSizeAreNotSaved() = runTest {
        assertEquals("Nothing was saved. Not understood, so not saved: cylinders without engine_liters.", save("cylinders" to "4"))
        assertEquals(emptyList(), book.saved)
    }

    @Test
    fun withNothingToSaveTheCarIsLeftAlone() = runTest {
        assertEquals("Nothing was saved.", save())
        assertEquals("Nothing was saved. Not understood, so not saved: year \"soon\".", save("year" to "soon"))
        assertEquals(emptyList(), book.saved)
    }

    @Test
    fun ottoHearsWhenTheDetailsStartedTheUsersFirstCar() = runTest {
        assertEquals("Added the user's first car to the garage and saved make Subaru.", save("make" to "Subaru", into = RecordingBook(SavedOn.NewCar)))
    }

    @Test
    fun theToolDeclaresEveryDetailItReadsAndRequiresNone() {
        val parameters = OttoTool.SaveCarDetails.parameters
        assertEquals(listOf("make", "model", "year", "engine_liters", "cylinders", "electric_motor", "fuel", "odometer_miles"), parameters.map { it.name })
        assertEquals(emptyList(), parameters.filter { it.required })
        assertEquals(ParameterType.OneOf(Fuel.entries.map { it.name }), parameters.single { it.name == "fuel" }.type)
    }
}
