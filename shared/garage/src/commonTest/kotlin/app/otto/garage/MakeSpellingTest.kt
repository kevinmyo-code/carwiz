package app.otto.garage

import app.otto.model.CarDetails
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class MakeSpellingTest {
    private val differentMakes = listOf(
        "Acura", "Alfa Romeo", "AMC", "Aston Martin", "Audi", "Austin", "BMW", "Buick", "BYD", "Cadillac", "Chery", "Chevrolet", "Chrysler", "Dacia",
        "Daewoo", "Daihatsu", "Dodge", "Eagle", "Ferrari", "Fiat", "Ford", "Geely", "GMC", "Honda", "Hyundai", "Infiniti", "Isuzu", "Jaguar",
        "Jeep", "Kia", "Lada", "Lamborghini", "Lexus", "Lincoln", "Lotus", "Maserati", "Mazda", "McLaren", "Mercedes-Benz", "Mercury", "MG", "Mitsubishi",
        "Morgan", "Morris", "Nissan", "Opel", "Peugeot", "Plymouth", "Polestar", "Pontiac", "Porsche", "Renault", "Rivian", "Rolls-Royce", "Rover", "Saab",
        "Saturn", "Seat", "Skoda", "Smart", "Subaru", "Suzuki", "Tesla", "Toyota", "Volkswagen", "Volvo",
    )

    private fun details(make: String, model: String? = null, year: Int? = null) = CarDetails(make, model, year, engine = null, fuel = null)

    private fun scannedCar(told: CarDetails, read: CarDetails) = Garage()
        .add(truck, "My car", civicVin, listOf(Scan(at(0), carScan(civicVin))))
        .tell(truck, told)
        .decoded(truck, civicVin, VinDecode.Decoded(read, emptySet()))

    private fun Garage.isTheCarOfItsVin() = carWith(civicVin) != null

    @Test
    fun aMisspelledMakeIsTheUsersOwnCar() {
        val spellings = listOf(
            "Infinity" to "Infiniti", "Mercedes-AMG" to "Mercedes-Benz", "Mercedez" to "Mercedes-Benz", "Volkswagon" to "Volkswagen", "Volkswaggon" to "Volkswagen",
            "Porche" to "Porsche", "Hundai" to "Hyundai", "Huyndai" to "Hyundai", "Mitsubushi" to "Mitsubishi", "Nisan" to "Nissan", "Suburu" to "Subaru",
            "Chevorlet" to "Chevrolet", "Lexis" to "Lexus", "Frod" to "Ford", "Chevy" to "Chevrolet",
        )
        assertEquals(emptyList(), spellings.filterNot { (told, read) -> scannedCar(details(told), details(read)).isTheCarOfItsVin() })
    }

    @Test
    fun aDifferentMakeIsAnotherCarHoweverCloseItsNameIs() {
        val pairs = differentMakes.flatMap { told -> differentMakes.filter { it != told }.map { told to it } } + ("Chevy" to "Chery") + ("Hundai" to "Honda")
        assertEquals(emptyList(), pairs.filter { (told, read) -> scannedCar(details(told), details(read)).isTheCarOfItsVin() })
    }

    @Test
    fun aMakeThatIsNotKnownIsTheUsersOwnCarOnlyWhenTheModelAndTheYearFit() {
        val read = details("Cadillac", "Escalade", 2015)
        assertEquals(true, scannedCar(details("Caddy", "escalade", 2015), read).isTheCarOfItsVin())
        assertEquals(false, scannedCar(details("Caddy", "Escalade"), read).isTheCarOfItsVin())
        assertEquals(false, scannedCar(details("Jeep", "Cherokee", 2015), read).isTheCarOfItsVin())
        assertEquals(false, scannedCar(details("Jeep"), details("Ford")).isTheCarOfItsVin())
    }

    private suspend fun TestScope.scannedAndDrivenOn(told: String, read: String): Pair<DongleGarage, CarWatch> {
        val garage = DongleGarage(this) {
            add(truck, "My car", civicVin).tell(truck, details(told)).decoded(truck, civicVin, VinDecode.Decoded(details(read, "G37", 2012), emptySet()))
        }
        garage.plug(dongle, truckAnswers + moving)
        val watch = garage.watch()
        watch.scanning.read(dongle, truck)
        advanceTimeBy(1.minutes)
        garage.radio.at(dongle).links.last().let { it.replies += "03" to "43010301" }
        advanceTimeBy(12.minutes)
        return garage to watch
    }

    @Test
    fun aCarWithAMisspelledMakeKeepsTakingItsCodesAndDrives() = runTest {
        val (garage, watch) = scannedAndDrivenOn("Infinity", "Infiniti")
        assertEquals(setOf("P0420", "P0301"), garage.codes(truck))
        assertEquals(1, garage.drives(truck).size)
        assertEquals(truck, watch.carOnAdapter()?.id)
        assertEquals(ScanState.Found(truck), watch.scanning.state.value)
    }

    @Test
    fun aCarWhoseVinIsOfAnotherMakeTakesNothingMoreAndTheAppAsks() = runTest {
        val (garage, watch) = scannedAndDrivenOn("Jeep", "Infiniti")
        assertEquals(setOf("P0420"), garage.codes(truck))
        assertEquals(emptyList(), garage.drives(truck))
        assertNull(watch.carOnAdapter())
        assertEquals(truck, assertIs<ScanState.NewCar>(watch.scanning.state.value).clashes?.id)
    }
}
