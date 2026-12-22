package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.DecodeWarning
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.obd.DebugLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class CarDetailsStoreTest {
    private val file = MemoryFile()
    private val kept = KeptCopies()
    private val store = GarageStore(file, kept)
    private val lines = mutableListOf<String>()
    private val loggedStore = GarageStore(file, kept, DebugLog { topic, message -> lines += "${topic.tag} $message" })

    private suspend fun roundTrip(car: SavedCar): SavedCar? {
        store.save(Garage(listOf(car)))
        return GarageStore(file, kept).load().garage.cars.single()
    }

    private fun corolla(decode: VinDecode?, odometers: OdometerReadings = OdometerReadings.None) =
        SavedCar(CarId("corolla"), "Corolla", corollaVin, emptyList(), decode, odometers)

    @Test
    fun aFullDecodeAndAnOdometerReadingComeBackAfterARestart() = runTest {
        val car = corolla(
            VinDecode.Decoded(CarDetails("TOYOTA", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline), warnings = emptySet()),
            OdometerReadings.of(OdometerReading(Miles(64_000), at(1_700_000_000), OdometerSource.Told)),
        )
        assertEquals(car, roundTrip(car))
    }

    @Test
    fun whatTheUserToldComesBackAfterARestart() = runTest {
        val car = corolla(VinDecode.UnknownVin).copy(told = CarDetails("Toyota", "Corolla", 2018, Engine.Combustion(1.8, null), Fuel.Hybrid))
        assertEquals(car, roundTrip(car))
        val electric = corolla(null).copy(told = CarDetails(null, null, null, Engine.ElectricMotor, Fuel.Electric))
        assertEquals(electric, roundTrip(electric))
    }

    @Test
    fun aToldTurboAndEngineNameComeBackAfterARestart() = runTest {
        val engine = Engine.Combustion(3.5, 6, induction = Induction.Turbocharged, name = "twin turbo EcoBoost")
        val car = corolla(null).copy(told = CarDetails("Ford", "F-150", 2016, engine, Fuel.Gasoline))
        assertEquals(car, roundTrip(car))
    }

    @Test
    fun aGarbledToldDetailIsNamedAsAProblemAndTheOldFileKept() = runTest {
        val text = """{"cars":[{"id":"a","name":"Corolla","told":{"make":"Toyota","fuel":"Steam"}}]}"""
        file.text = text
        val load = store.load()
        assertEquals(listOf(GarageProblem.DetailsNotRead("Corolla", "{\"make\":\"Toyota\",\"fuel\":\"Steam\"}")), load.problems)
        assertEquals(CarDetails.None, load.garage.cars.single().told)
        assertEquals(listOf(text), kept.texts)
    }

    @Test
    fun aPartialDecodeKeepsItsBlanks() = runTest {
        val car = corolla(VinDecode.Decoded(CarDetails("VOLKSWAGEN", null, 1999, null, null), warnings = setOf(DecodeWarning.CheckDigitWrong)))
        assertEquals(car, roundTrip(car))
    }

    @Test
    fun everyDecodeWarningComesBack() = runTest {
        val car = corolla(VinDecode.Decoded(CarDetails("FORD", "Focus", 2012, null, null), setOf(DecodeWarning.CheckDigitWrong, DecodeWarning.ModelYearWrong)))
        assertEquals(car, roundTrip(car))
    }

    @Test
    fun aDecodeSavedBeforeWarningsKeepsItsWrongCheckDigit() = runTest {
        file.text = """{"cars":[{"id":"a","name":"Golf","decode":{"outcome":"Decoded","make":"VOLKSWAGEN","checkDigitWrong":true}}]}"""
        val decode = store.load().garage.cars.single().decode
        assertEquals(VinDecode.Decoded(CarDetails("VOLKSWAGEN", null, null, null, null), setOf(DecodeWarning.CheckDigitWrong), factoryAsked = false), decode)
    }

    @Test
    fun aDecodeWithAWarningOttoDoesNotKnowIsDroppedAndLogged() = runTest {
        file.text = """{"cars":[{"id":"a","name":"Golf","decode":{"outcome":"Decoded","make":"VOLKSWAGEN","warnings":["Haunted"]}}]}"""
        assertEquals(null, loggedStore.load().garage.cars.single().decode)
        assertEquals("Otto/Garage dropped unreadable VIN decode of car a", lines.single())
    }

    @Test
    fun anElectricMotorComesBackAsAnElectricMotor() = runTest {
        val car = corolla(VinDecode.Decoded(CarDetails("TESLA", "Model 3", 2019, Engine.ElectricMotor, Fuel.Electric), warnings = emptySet()))
        assertEquals(car, roundTrip(car))
    }

    @Test
    fun anUnknownVinAndAFailedLookupComeBack() = runTest {
        assertEquals(corolla(VinDecode.UnknownVin), roundTrip(corolla(VinDecode.UnknownVin)))
        val failed = corolla(VinDecode.Failed(LookupProblem.Unreachable))
        assertEquals(failed, roundTrip(failed))
    }

    @Test
    fun aGarageFileFromBeforeDecodingStillLoadsEveryCar() = runTest {
        file.text = """{"cars":[{"id":"a","name":"Corolla","vin":"${corollaVin.value}","scans":[]},{"id":"b","name":"Civic"}],"selected":"a"}"""
        val load = store.load()
        assertEquals(emptyList(), load.problems)
        assertEquals(
            Garage(listOf(SavedCar(CarId("a"), "Corolla", corollaVin, emptyList()), SavedCar(CarId("b"), "Civic", null, emptyList())), SelectedCar.Own(CarId("a")), introduced = true),
            load.garage,
        )
        assertEquals(emptyList(), kept.texts)
    }

    @Test
    fun aGarbledDecodeIsDroppedAndLoggedSoTheVinIsDecodedAgain() = runTest {
        file.text = """{"cars":[{"id":"a","name":"Corolla","vin":"${corollaVin.value}","decode":{"outcome":"Decoded","year":"soon"}}]}"""
        val load = loggedStore.load()
        assertEquals(emptyList(), load.problems)
        assertEquals(listOf(SavedCar(CarId("a"), "Corolla", corollaVin, emptyList())), load.garage.cars)
        assertEquals("Otto/Garage dropped unreadable VIN decode of car a", lines.single())
    }

    @Test
    fun aDroppedDecodeIsLoggedByCarIdNotByTheNameTheUserGaveIt() = runTest {
        file.text = """{"cars":[{"id":"a","name":"Mum's Corolla","vin":"${corollaVin.value}","decode":{"outcome":"Maybe"}}]}"""
        loggedStore.load()
        assertTrue(lines.single().let { "car a" in it && "Mum's Corolla" !in it }, lines.joinToString("\n"))
    }

    @Test
    fun aDecodeWithAnOutcomeOttoDoesNotKnowIsDroppedAndLogged() = runTest {
        file.text = """{"cars":[{"id":"a","name":"Corolla","vin":"${corollaVin.value}","decode":{"outcome":"Maybe"}}]}"""
        assertEquals(null, loggedStore.load().garage.cars.single().decode)
        assertEquals("Otto/Garage dropped unreadable VIN decode of car a", lines.single())
    }

    @Test
    fun aReadingFromTheCarComesBackBesideTheToldOneAfterARestart() = runTest {
        val told = OdometerReading(Miles(64_000), at(1_700_000_000), OdometerSource.Told)
        val fromCar = OdometerReading(Miles(30_000), at(1_700_000_500), OdometerSource.Car)
        val car = corolla(null, OdometerReadings.of(told, fromCar))
        assertEquals(car, roundTrip(car))
    }

    @Test
    fun aConflictTheUserConfirmedStaysConfirmedAfterARestart() = runTest {
        val fromCar = OdometerReading(Miles(30_000), at(1_700_000_000), OdometerSource.Car)
        val told = OdometerReading(Miles(80_000), at(1_700_000_500), OdometerSource.Told)
        val car = corolla(null, OdometerReadings.of(fromCar, told))
        assertEquals(true, roundTrip(car)?.odometers?.conflict?.confirmed)
    }

    @Test
    fun anOdometerReadingSavedBeforeReadingsHadASourceComesBackAsTold() = runTest {
        file.text = """{"cars":[{"id":"a","name":"Corolla","odometer":{"miles":64000,"at":1700000000000}}]}"""
        val odometers = store.load().garage.cars.single().odometers
        assertEquals(OdometerReadings.of(OdometerReading(Miles(64_000), at(1_700_000_000), OdometerSource.Told)), odometers)
    }

    @Test
    fun aGarbledReadingFromTheCarIsNamedAsAProblem() = runTest {
        file.text = """{"cars":[{"id":"a","name":"Corolla","carOdometer":"lots"}]}"""
        assertEquals(listOf(GarageProblem.DetailsNotRead("Corolla", "\"lots\"")), store.load().problems)
    }

    @Test
    fun aGarbledOdometerReadingIsNamedAsAProblemAndTheOldFileKept() = runTest {
        val text = """{"cars":[{"id":"a","name":"Corolla","vin":"${corollaVin.value}","odometer":"lots"}]}"""
        file.text = text
        val load = store.load()
        assertEquals(listOf(GarageProblem.DetailsNotRead("Corolla", "\"lots\"")), load.problems)
        assertEquals(listOf(SavedCar(CarId("a"), "Corolla", corollaVin, emptyList())), load.garage.cars)
        assertEquals(listOf(text), kept.texts)
    }

    @Test
    fun detailsTheUserDidNotKnowComeBackAfterARestartWithWhenTheySaidSo() = runTest {
        val car = corolla(null).copy(notKnown = mapOf(CriticalDetail.Engine to at(1_700_000_000), CriticalDetail.Odometer to at(1_700_000_500)))
        assertEquals(car, roundTrip(car))
    }

    @Test
    fun aGarbledNotKnownMarkIsNamedAsAProblemAndTheOldFileKept() = runTest {
        val text = """{"cars":[{"id":"a","name":"Corolla","notKnown":{"Colour":1700000000000}}]}"""
        file.text = text
        val load = store.load()
        assertEquals(listOf(GarageProblem.DetailsNotRead("Corolla", "{\"Colour\":1700000000000}")), load.problems)
        assertEquals(emptyMap(), load.garage.cars.single().notKnown)
        assertEquals(listOf(text), kept.texts)
    }
}
