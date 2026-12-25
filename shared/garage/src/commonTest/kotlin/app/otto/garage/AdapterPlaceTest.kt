package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.Reading
import app.otto.obd.SinceClearedAsk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class AdapterPlaceTest {
    private val accord = CarId("accord")
    private val gti = CarId("gti")
    private val wagon = CarId("wagon")
    private val strangersVin = Vin.parse("1HGCM82633A004352")!!
    private val damaged = Reading.NotRead.Garbled
    private val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))
    private var timesMoved = 0
    private val onAdapter = CarOnAdapter(saved) { timesMoved++ }

    private suspend fun picked(car: CarId) = saved.update {
        it.add(accord, "Accord", civicVin).add(gti, "GTI", corollaVin).add(wagon, "Wagon").select(car)
    }

    private suspend fun inTheGarageCar(car: CarId) = AdapterPlace.GarageCar(saved.load().car(car)!!)

    private fun gives(vin: Vin) = onAdapter.answered(Reading.Read(vin))

    private fun givesNoVin() = onAdapter.answered(Reading.NotRead.NoData)

    private fun reconnects() {
        onAdapter.linkDropped()
        onAdapter.linkOpened(adapter = null)
    }

    @Test
    fun theVinSaysWhichGarageCarItIsIn() = runTest {
        picked(gti)
        gives(corollaVin)
        assertEquals(AdapterPlace.PickedCar, onAdapter.place())
        saved.update { it.select(accord) }
        assertEquals(inTheGarageCar(gti), onAdapter.place())
    }

    @Test
    fun aVinOfNoGarageCarIsAnUnknownCarThatMayBeThePickedCarWhenThatOneHasNoVin() = runTest {
        picked(gti)
        gives(strangersVin)
        assertEquals(AdapterPlace.UnknownCar(), onAdapter.place())
        saved.update { it.select(wagon) }
        assertEquals(AdapterPlace.NotReadYet, onAdapter.place())
        onAdapter.lookedUp(strangersVin, VinDecode.Failed(LookupProblem.Unreachable))
        assertEquals(AdapterPlace.UnknownCar(mayBePicked = true), onAdapter.place())
    }

    @Test
    fun aVinWithNoCarInTheGarageIsANewCar() = runTest {
        saved.load()
        gives(strangersVin)
        assertEquals(AdapterPlace.NewCar, onAdapter.place())
    }

    @Test
    fun aCarWithNoVinIsThePickedCarThatGivesNone() = runTest {
        picked(wagon)
        givesNoVin()
        assertEquals(AdapterPlace.PickedCar, onAdapter.place())
    }

    @Test
    fun aCarWithNoVinWhileThePickedCarGivesItsIsTheLastReadCarThatGivesNone() = runTest {
        picked(gti)
        givesNoVin()
        assertEquals(AdapterPlace.CarWithoutVin, onAdapter.place())
        onAdapter.filed(wagon)
        assertEquals(inTheGarageCar(wagon), onAdapter.place())
    }

    @Test
    fun aDamagedVinIsThePickedCarOnlyWhenThatWasReadLast() = runTest {
        picked(gti)
        onAdapter.filed(gti)
        onAdapter.answered(damaged)
        assertEquals(AdapterPlace.PickedCar, onAdapter.place())
        onAdapter.filed(accord)
        assertEquals(AdapterPlace.CarWithoutVin, onAdapter.place())
    }

    @Test
    fun aGuestCarIsTheGuestCarOnceTheUserIsBackOnTheirOwn() = runTest {
        picked(gti)
        onAdapter.callOnGuest()
        saved.update(Garage::selectAnotherCar)
        onAdapter.reading(ScanUse.Guest(SinceClearedAsk.Skip), onAdapter.callMark)
        gives(strangersVin)
        assertEquals(AdapterPlace.PickedCar, onAdapter.place())
        onAdapter.callOnOwnCar()
        saved.update(Garage::returnToOwnCar)
        assertEquals(AdapterPlace.GuestCar, onAdapter.place())
    }

    @Test
    fun aGarageCarIsAnotherCarWhileTheUserIsOnAGuestCar() = runTest {
        picked(gti)
        gives(corollaVin)
        saved.update(Garage::selectAnotherCar)
        assertEquals(inTheGarageCar(gti), onAdapter.place())
    }

    @Test
    fun aNewLinkIsStillInThePickedCarUntilTheCarAnswers() = runTest {
        picked(gti)
        assertEquals(AdapterPlace.PickedCar, onAdapter.place())
        gives(corollaVin)
        reconnects()
        assertEquals(AdapterPlace.PickedCar, onAdapter.place())
    }

    @Test
    fun aNewLinkAfterAnotherCarIsNotReadYetUntilTheCarAnswers() = runTest {
        picked(gti)
        gives(civicVin)
        reconnects()
        assertEquals(AdapterPlace.NotReadYet, onAdapter.place())
        reconnects()
        onAdapter.reading(ScanUse.Own(gti), onAdapter.callMark)
        assertEquals(AdapterPlace.NotReadYet, onAdapter.place())
        gives(corollaVin)
        assertEquals(AdapterPlace.PickedCar, onAdapter.place())
    }

    @Test
    fun theSameCarAfterAReconnectHasNotMoved() = runTest {
        picked(gti)
        gives(corollaVin)
        reconnects()
        gives(corollaVin)
        reconnects()
        saved.update { it.select(wagon) }
        gives(corollaVin)
        assertEquals(0, timesMoved)
    }

    @Test
    fun theSameCarWithNoVinAfterAReconnectHasNotMoved() = runTest {
        picked(wagon)
        onAdapter.reading(ScanUse.Own(wagon), onAdapter.callMark)
        givesNoVin()
        reconnects()
        givesNoVin()
        assertEquals(0, timesMoved)
    }

    @Test
    fun aCarThatNobodyClaimedHasNotMovedWhenItGivesNoVinAgain() = runTest {
        picked(gti)
        givesNoVin()
        onAdapter.unclaimed()
        reconnects()
        givesNoVin()
        assertEquals(0, timesMoved)
    }

    @Test
    fun anotherCarAfterAReconnectHasMovedOnce() = runTest {
        picked(gti)
        gives(civicVin)
        reconnects()
        gives(corollaVin)
        gives(corollaVin)
        assertEquals(1, timesMoved)
        reconnects()
        givesNoVin()
        assertEquals(2, timesMoved)
        reconnects()
        gives(strangersVin)
        assertEquals(3, timesMoved)
    }

    private suspend fun placeFor(page: CarId) = onAdapter.placesFor(page).first()

    @Test
    fun aPageOfACarThatIsNotPickedSeesTheAdapterFromItsOwnCar() = runTest {
        picked(gti)
        gives(civicVin)
        assertEquals(AdapterPlace.PickedCar, placeFor(accord))
        assertEquals(inTheGarageCar(accord), placeFor(gti))
        gives(corollaVin)
        assertEquals(inTheGarageCar(gti), placeFor(accord))
        gives(strangersVin)
        assertEquals(AdapterPlace.UnknownCar(), placeFor(accord))
    }

    @Test
    fun aPageOfAnotherCarNeverTakesAReadThatOnlyThePickedCarMayClaim() = runTest {
        picked(gti)
        assertEquals(AdapterPlace.PickedCar, placeFor(gti))
        assertEquals(AdapterPlace.NotReadYet, placeFor(wagon))
        gives(strangersVin)
        assertEquals(AdapterPlace.UnknownCar(), placeFor(wagon))
    }

    @Test
    fun aGuestsCarIsAGuestOnEveryPage() = runTest {
        picked(gti)
        gives(strangersVin)
        onAdapter.readAsGuest(strangersVin)
        assertEquals(AdapterPlace.GuestCar, placeFor(gti))
        assertEquals(AdapterPlace.GuestCar, placeFor(accord))
    }
}
