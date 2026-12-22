package app.otto.garage

import app.otto.model.BodyStyle
import app.otto.model.Build
import app.otto.model.Cab
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.DecodeWarning
import app.otto.model.Drive
import app.otto.model.Engine
import app.otto.model.EngineForm
import app.otto.model.Fuel
import app.otto.model.Gearbox
import app.otto.model.Induction
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.Plant
import app.otto.model.Transmission
import app.otto.obd.DebugLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ExactCarStoreTest {
    private val file = MemoryFile()
    private val kept = KeptCopies()
    private val store = GarageStore(file, kept)
    private val lines = mutableListOf<String>()
    private val loggedStore = GarageStore(file, kept, DebugLog { topic, message -> lines += "${topic.tag} $message" })

    private val wrxBuild = Build(
        trim = "Premium",
        series = "VA",
        body = BodyStyle.Sedan,
        drive = Drive.AllWheel,
        transmission = Transmission(Gearbox.Manual, 6),
        plant = Plant("Ota", "Gunma", "Japan"),
        horsepower = 268,
        cab = Cab.Crew,
        engineForm = EngineForm.Flat,
    )
    private val wrx = CarDetails("SUBARU", "WRX", 2015, Engine.Combustion(2.0, 4, code = "FA20DIT", induction = Induction.Turbocharged), Fuel.Gasoline, wrxBuild)

    private val garageFileBeforeTheExactCar =
        """{"cars":[{"id":"a","name":"Corolla","vin":"${corollaVin.value}","scans":[],""" +
            """"decode":{"outcome":"Decoded","make":"TOYOTA","model":"Corolla","year":2018,"liters":1.8,"cylinders":4,"fuel":"Gasoline","warnings":["CheckDigitWrong"]},""" +
            """"odometer":{"miles":64000,"at":1700000000000},""" +
            """"told":{"make":"Toyota","liters":1.8,"fuel":"Hybrid"},""" +
            """"notKnown":{"Odometer":1700000000000}},""" +
            """{"id":"b","name":"Model 3","decode":{"outcome":"Decoded","make":"TESLA","electricMotor":true,"fuel":"Electric"}}],"selected":"a"}"""

    private suspend fun roundTrip(car: SavedCar): SavedCar? {
        store.save(Garage(listOf(car)))
        return GarageStore(file, kept).load().garage.cars.single()
    }

    private fun car(decode: VinDecode?, told: CarDetails = CarDetails.None) =
        SavedCar(CarId("wrx"), "WRX", corollaVin, emptyList(), decode, told = told)

    @Test
    fun theEngineCodeInductionAndBuildFromTheVinComeBackAfterARestart() = runTest {
        val car = car(VinDecode.Decoded(wrx, warnings = emptySet()))
        assertEquals(car, roundTrip(car))
    }

    @Test
    fun aBuildTheUserToldComesBackAfterARestart() = runTest {
        val car = car(null, told = CarDetails.None.copy(engine = Engine.Combustion(3.0, 6, induction = Induction.Supercharged), build = Build(transmission = Transmission(Gearbox.Cvt, null))))
        assertEquals(car, roundTrip(car))
    }

    @Test
    fun aGarageFileFromBeforeTheExactCarLoadsWithEveryOldDetailAndNoBuild() = runTest {
        file.text = garageFileBeforeTheExactCar
        val load = loggedStore.load()
        assertEquals(emptyList(), load.problems)
        assertEquals(emptyList(), lines)
        assertEquals(emptyList(), kept.texts)
        val (corolla, tesla) = load.garage.cars
        assertEquals(
            VinDecode.Decoded(CarDetails("TOYOTA", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline), setOf(DecodeWarning.CheckDigitWrong), factoryAsked = false),
            corolla.decode,
        )
        assertEquals(CarDetails("Toyota", null, null, Engine.Combustion(1.8, null), Fuel.Hybrid), corolla.told)
        assertEquals(OdometerReadings.of(OdometerReading(Miles(64_000), at(1_700_000_000), OdometerSource.Told)), corolla.odometers)
        assertEquals(mapOf(CriticalDetail.Odometer to at(1_700_000_000)), corolla.notKnown)
        assertEquals(CarDetails("TESLA", null, null, Engine.ElectricMotor, Fuel.Electric), (tesla.decode as VinDecode.Decoded).details)
    }

    @Test
    fun aDecodeWithAnInductionOttoDoesNotKnowIsDroppedAndLoggedSoTheVinIsDecodedAgain() = runTest {
        file.text = """{"cars":[{"id":"a","name":"WRX","decode":{"outcome":"Decoded","make":"SUBARU","liters":2.0,"induction":"Electric turbo"}}]}"""
        assertEquals(null, loggedStore.load().garage.cars.single().decode)
        assertEquals("Otto/Garage dropped unreadable VIN decode of car a", lines.single())
    }

    @Test
    fun aDecodeWithABodyOttoDoesNotKnowIsDroppedAndLogged() = runTest {
        file.text = """{"cars":[{"id":"a","name":"WRX","decode":{"outcome":"Decoded","make":"SUBARU","build":{"body":"Hovercraft"}}}]}"""
        assertEquals(null, loggedStore.load().garage.cars.single().decode)
        assertEquals("Otto/Garage dropped unreadable VIN decode of car a", lines.single())
    }

    @Test
    fun aToldGearboxOttoDoesNotKnowIsNamedAsAProblemAndTheOldFileKept() = runTest {
        val text = """{"cars":[{"id":"a","name":"WRX","told":{"make":"Subaru","build":{"gearbox":"Sequential"}}}]}"""
        file.text = text
        val load = store.load()
        assertEquals(listOf(GarageProblem.DetailsNotRead("WRX", "{\"make\":\"Subaru\",\"build\":{\"gearbox\":\"Sequential\"}}")), load.problems)
        assertEquals(CarDetails.None, load.garage.cars.single().told)
        assertEquals(listOf(text), kept.texts)
    }
}
