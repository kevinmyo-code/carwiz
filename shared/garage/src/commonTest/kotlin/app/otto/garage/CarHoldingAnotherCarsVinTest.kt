package app.otto.garage

import app.otto.model.CarDetails
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CarHoldingAnotherCarsVinTest {
    private val ford = VinDecode.Decoded(CarDetails("Ford", "F-150", 2016, engine = null, fuel = null), emptySet())
    private val jeep = CarDetails("Jeep", "Cherokee", 1998, engine = null, fuel = null)

    private fun Garage.mooseHoldsTheTrucksVin(told: CarDetails = jeep): Garage {
        val scan = Scan(Instant.fromEpochMilliseconds(-5), carScan(civicVin, stored = codes("P0300")))
        return add(moose, "Moose", civicVin, listOf(scan)).tell(moose, told).decoded(moose, civicVin, ford)
    }

    @Test
    fun aScanFromItsPageIsSavedOnIt() = runTest {
        val garage = DongleGarage(this) { mooseHoldsTheTrucksVin() }
        garage.plug(dongle, carWithoutVin)
        val watch = garage.watch()
        watch.use(dongle)
        advanceTimeBy(1.minutes)
        assertEquals(ScanNow.Filed(moose), watch.scanNow(moose))
        assertEquals(setOf("P0300", "P0133"), garage.codes(moose))
    }

    @Test
    fun aCallConnectsToIt() = runTest {
        val garage = DongleGarage(this) { mooseHoldsTheTrucksVin() }
        garage.plug(dongle, carWithoutVin)
        garage.radio.seen = listOf(dongle)
        assertEquals(moose, assertIs<GuidedStep.FirstRead>(garage.watch().guided.connect(40.seconds)).car)
    }

    @Test
    fun itTakesItsCodesAndDrivesWhilePickedAlsoWhenItsYearIsNotKnown() = runTest {
        val garage = DongleGarage(this) { mooseHoldsTheTrucksVin(told = jeep.copy(year = null)) }
        garage.plug(dongle, carWithoutVin + moving)
        val watch = garage.watch()
        watch.use(dongle)
        advanceTimeBy(20.minutes)
        assertEquals(setOf("P0300", "P0133"), garage.codes(moose))
        assertEquals(1, garage.drives(moose).size)
    }

    @Test
    fun theCarOfTheVinIsStillAskedAboutAndTakesTheVinAndItsScans() = runTest {
        val garage = DongleGarage(this) { mooseHoldsTheTrucksVin().add(truck, "Truck").select(moose) }
        garage.plug(dongle, truckAnswers)
        val watch = garage.watch()
        watch.use(dongle)
        assertEquals(moose, assertIs<ScanState.NewCar>(watch.scanning.state.value).clashes?.id)
        assertEquals(setOf("P0300"), garage.codes(moose))
        watch.scanning.claim(truck)
        assertEquals(setOf("P0300", "P0420"), garage.codes(truck))
        assertEquals(emptySet(), garage.codes(moose))
        assertEquals(listOf(null, civicVin), garage.saved.load().cars.map { it.vin })
    }
}
