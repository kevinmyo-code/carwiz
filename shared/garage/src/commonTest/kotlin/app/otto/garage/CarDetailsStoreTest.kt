package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class CarDetailsStoreTest {
    private val file = MemoryFile()
    private val kept = KeptCopies()
    private val store = GarageStore(file, kept)

    private suspend fun roundTrip(car: SavedCar): SavedCar? {
        store.save(Garage(listOf(car)))
        return GarageStore(file, kept).load().garage.cars.single()
    }

    private fun corolla(decode: VinDecode?, odometer: OdometerReading? = null) =
        SavedCar(CarId("corolla"), "Corolla", corollaVin, emptyList(), decode, odometer)

    @Test
    fun aFullDecodeAndAnOdometerReadingComeBackAfterARestart() = runTest {
        val car = corolla(
            VinDecode.Decoded(CarDetails("TOYOTA", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline), checkDigitWrong = false),
            OdometerReading(Miles(64_000), at(1_700_000_000)),
        )
        assertEquals(car, roundTrip(car))
    }

    @Test
    fun aPartialDecodeKeepsItsBlanks() = runTest {
        val car = corolla(VinDecode.Decoded(CarDetails("VOLKSWAGEN", null, 1999, null, null), checkDigitWrong = true))
        assertEquals(car, roundTrip(car))
    }

    @Test
    fun anElectricMotorComesBackAsAnElectricMotor() = runTest {
        val car = corolla(VinDecode.Decoded(CarDetails("TESLA", "Model 3", 2019, Engine.ElectricMotor, Fuel.Electric), checkDigitWrong = false))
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
            Garage(listOf(SavedCar(CarId("a"), "Corolla", corollaVin, emptyList()), SavedCar(CarId("b"), "Civic", null, emptyList())), CarId("a")),
            load.garage,
        )
        assertEquals(emptyList(), kept.texts)
    }

    @Test
    fun aGarbledDecodeIsDroppedSoTheVinIsDecodedAgainAndTheCarStays() = runTest {
        file.text = """{"cars":[{"id":"a","name":"Corolla","vin":"${corollaVin.value}","decode":{"outcome":"Decoded","year":"soon"},"odometer":"lots"}]}"""
        val load = store.load()
        assertEquals(emptyList(), load.problems)
        assertEquals(listOf(SavedCar(CarId("a"), "Corolla", corollaVin, emptyList())), load.garage.cars)
    }
}
