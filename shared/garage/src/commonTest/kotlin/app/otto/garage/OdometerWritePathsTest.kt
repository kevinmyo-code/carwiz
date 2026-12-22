package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.Vin
import app.otto.obd.CarOdometer
import kotlin.test.Test
import kotlin.test.assertEquals

class OdometerWritePathsTest {
    private val corolla = CarId("corolla")
    private val civic = CarId("civic")
    private val newCar = CarId("new")
    private val strangerVin = Vin.parse("WVWZZZ1KZAW000003")!!
    private val twoCars = Garage().add(civic, "Daily driver", civicVin).add(corolla, "Mum's Corolla")
    private val odometer = kilometres(160.9)

    private class Path(val name: String, val write: (Garage) -> Garage, val readingOn: CarId?, val vinsAfter: Map<CarId, Vin?>)

    private fun received(garage: Garage, scan: Scan, target: FilingTarget?): Garage =
        (garage.receive(scan, target) as? Received.Saved)?.garage ?: garage

    private val paths = listOf(
        Path("a user read whose VIN matches a car", { received(it, scan(10, carScan(civicVin, odometer = odometer)), null) }, civic, mapOf(civic to civicVin, corolla to null)),
        Path(
            "a user read the user picked a VIN-less car for",
            { received(it, scan(10, carScan(strangerVin, odometer = odometer)), FilingTarget.UserPicked(corolla)) },
            corolla,
            mapOf(civic to civicVin, corolla to strangerVin),
        ),
        Path("a user read with no VIN", { received(it, scan(10, carScan(odometer = odometer)), FilingTarget.UserPicked(corolla)) }, null, mapOf(corolla to null)),
        Path("a refresh whose VIN matches a car", { it.refresh(scan(10, carScan(civicVin, stored = codes("P0420"), odometer = odometer)), onAdapter = corolla) }, civic, mapOf(corolla to null)),
        Path("a refresh with no VIN", { it.refresh(scan(10, carScan(stored = codes("P0420"), odometer = odometer)), onAdapter = corolla) }, null, mapOf(corolla to null)),
        Path(
            "a refresh whose VIN matches no car, on a selected car with no VIN",
            { it.refresh(scan(10, carScan(strangerVin, stored = codes("P0420"), odometer = odometer)), onAdapter = null) },
            corolla,
            mapOf(civic to civicVin, corolla to strangerVin),
        ),
        Path(
            "a refresh whose VIN matches no car, on a selected car with a VIN",
            { it.select(civic).refresh(scan(10, carScan(strangerVin, stored = codes("P0420"), odometer = odometer)), onAdapter = corolla) },
            null,
            mapOf(civic to civicVin, corolla to null),
        ),
        Path(
            "a refresh with nothing new",
            { received(it, scan(5, carScan(civicVin)), null).refresh(scan(10, carScan(civicVin, odometer = odometer)), onAdapter = null) },
            civic,
            mapOf(civic to civicVin),
        ),
        Path("a car added from a scan", { it.add(newCar, "Corolla", strangerVin, listOf(scan(10, carScan(strangerVin, odometer = odometer)))) }, newCar, mapOf(newCar to strangerVin)),
        Path("a call-start read whose VIN matches a car", { it.readOdometerFromCar(OdometerFromCar(civicVin, CarOdometer.Kilometres(160.9)), at(10)) }, civic, mapOf(civic to civicVin)),
        Path("a call-start read whose VIN matches no car", { it.readOdometerFromCar(OdometerFromCar(strangerVin, CarOdometer.Kilometres(160.9)), at(10)) }, null, mapOf(corolla to null)),
    )

    @Test
    fun aCarReadingLandsOnlyOnACarThatHeldTheVinOrThatTheUserPickedOrSelected() {
        paths.forEach { path ->
            val after = path.write(twoCars)
            after.cars.forEach { car ->
                val expected = if (car.id == path.readingOn) OdometerReading(Miles(100), at(10), OdometerSource.Car) else null
                assertEquals(expected, car.odometers.car, "${path.name}: ${car.id.value}")
            }
            path.vinsAfter.forEach { (id, vin) -> assertEquals(vin, after.car(id)?.vin, "${path.name}: VIN of ${id.value}") }
        }
    }

    @Test
    fun aRefreshNeverGivesALastReadCarThatIsNotSelectedAnotherCarsVinOrMileage() {
        val filed = received(twoCars, scan(10, carScan(odometer = odometer)), FilingTarget.UserPicked(corolla)).select(civic)
        val refreshed = filed.refresh(scan(20, carScan(strangerVin, stored = codes("P0171"), odometer = kilometres(90_000.0))), onAdapter = corolla)
        assertEquals(null, refreshed.car(corolla)?.vin)
        assertEquals(null, refreshed.car(corolla)?.odometers?.car)
    }
}
