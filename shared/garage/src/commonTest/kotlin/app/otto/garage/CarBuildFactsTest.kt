package app.otto.garage

import app.otto.model.Build
import app.otto.model.BuildFacts
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.DecodeWarning
import app.otto.model.Drive
import app.otto.model.Engine
import app.otto.model.EngineForm
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.model.Plant
import app.otto.model.Vin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class CarBuildFactsTest {
    private val dearborn = Plant("Dearborn", "Michigan", "United States")
    private val build = Build(plant = dearborn, horsepower = 365, engineForm = EngineForm.V)
    private val decoded = VinDecode.Decoded(CarDetails("Ford", "F-150", 2016, Engine.Combustion(3.5, 6), Fuel.Gasoline, build), warnings = emptySet())
    private val scanned = SavedCar(CarId("truck"), "Dad's truck", corollaVin, listOf(scan(1_700_000_000, carScan(vin = corollaVin))), decoded)

    private fun withBuild(build: Build) = scanned.copy(decode = decoded.copy(details = decoded.details.copy(build = build)))

    @Test
    fun aScannedCarWithAPlantOrAPowerHasFactsToTell() {
        assertEquals(BuildFacts("F-150", Engine.Combustion(3.5, 6), build), scanned.buildFactsToTell())
        listOf(Build(plant = dearborn), Build(horsepower = 365)).forEach { assertEquals(it, withBuild(it).buildFactsToTell()?.build) }
    }

    @Test
    fun factsWaitForAScanACertainDecodeAndSomethingWorthTelling() {
        val waiting = listOf(
            scanned.copy(scans = emptyList()),
            scanned.copy(decode = null),
            scanned.copy(decode = VinDecode.UnknownVin),
            scanned.copy(decode = decoded.copy(warnings = setOf(DecodeWarning.CheckDigitWrong))),
            withBuild(Build(drive = Drive.FourWheel)),
        )
        assertEquals(emptyList(), waiting.mapNotNull(SavedCar::buildFactsToTell))
    }

    @Test
    fun factsAreToldOnceForEachCarAndStayOnItsCard() {
        val told = Garage(listOf(scanned, scanned.copy(id = CarId("other")))).buildFactsTold(CarId("truck"), at(1_800_000_000))
        assertEquals(listOf(null, scanned.buildFacts()), told.cars.map(SavedCar::buildFactsToTell))
        assertEquals(scanned.buildFacts(), told.cars.first().buildFacts())
    }

    @Test
    fun theMarkComesBackAfterARestartAndAnOlderFileHasNone() = runTest {
        val file = MemoryFile()
        GarageStore(file, KeptCopies()).save(Garage(listOf(scanned)).buildFactsTold(CarId("truck"), at(1_800_000_000)))
        assertEquals(at(1_800_000_000), GarageStore(file, KeptCopies()).load().garage.cars.single().buildFactsToldAt)
        file.text = """{"cars":[{"id":"truck","name":"Dad's truck"}]}"""
        assertEquals(null, GarageStore(file, KeptCopies()).load().garage.cars.single().buildFactsToldAt)
    }

    @Test
    fun aDecodeThatSaysNothingAboutTheBuildGivesNoFacts() {
        assertEquals(null, scanned.copy(decode = VinDecode.Decoded(CarDetails("Ford", "F-150", 2016, null, null), emptySet())).buildFacts())
    }

    @Test
    fun theFactsAreTheVinsAndNotWhatTheUserToldAndTheyNameTheTurboTheVinGivesAway() {
        val truck = scanned.copy(vin = Vin.parse("1FTEW1EG0GZ000000"), told = CarDetails.None.copy(engine = Engine.Combustion(5.0, 8)))
        assertEquals(Engine.Combustion(3.5, 6, induction = Induction.Turbocharged), truck.buildFacts()?.engine)
    }

    @Test
    fun aCarWithNoModelIsCalledByItsMake() {
        assertEquals("Ford", scanned.copy(decode = decoded.copy(details = decoded.details.copy(model = null))).buildFacts()?.car)
    }
}
