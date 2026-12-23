package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ManageCarTest {
    private val garageList = "The garage holds: GTI (2015 Volkswagen Golf GTI), Accord (2018 Honda Accord), 2016 Ford F-150."

    @Test
    fun aGarageCarIsPickedByTheNameTheUserSays() = runTest {
        listOf(
            "Accord" to accord, "my accord" to accord, "the Honda" to accord, "2018 Honda Accord" to accord,
            "F150" to truck, "the Ford" to truck, "the 2016 F-150" to truck,
        ).forEach { (said, car) ->
            val call = ManageCarCall(this)
            assertContains(call.manage("action" to "switch", "car" to said), "This call is now about the ${car.name}", message = said)
            assertEquals(car.id, call.cars.picked, said)
        }
    }

    @Test
    fun aNameThatMatchesNoCarOrTwoCarsChangesNothingAndListsTheGarage() = runTest {
        val second = accord.copy(id = CarId("second"), name = "Old Honda")
        val call = ManageCarCall(this, FakeOwnCars(gti, accord, second))
        val none = call.manage("action" to "switch", "car" to "Civic")
        val two = call.manage("action" to "switch", "car" to "Honda")
        assertEquals("Nothing was changed: no car in the garage is called that. The garage holds: GTI (2015 Volkswagen Golf GTI), Accord (2018 Honda Accord), Old Honda (2018 Honda Accord). Ask the user which car they mean if it is not clear.", none)
        assertContains(two, "Nothing was changed: more than one car in the garage fits that. The garage holds: GTI")
        assertEquals(gti.id, call.cars.picked)
        listOf("rename", "delete", "set_vin").forEach { action ->
            assertContains(call.manage("action" to action, "car" to "Civic", "name" to "Bob", "vin" to "2T1BURHE0JC000001"), "Nothing was changed", message = action)
        }
        assertEquals(listOf(gti, accord, second), call.cars.cars)
    }

    @Test
    fun theExactNameWinsOverACarThatOnlyHoldsItsWords() = runTest {
        val golf = gti.copy(id = CarId("golf"), name = "Golf")
        val call = ManageCarCall(this, FakeOwnCars(gti, golf))
        call.manage("action" to "switch", "car" to "the Golf")
        assertEquals(golf.id, call.cars.picked)
    }

    @Test
    fun aSwitchWithNoCarNamedListsTheGarage() = runTest {
        assertEquals("Nothing was changed: say which car. $garageList Ask the user which car they mean if it is not clear.", ManageCarCall(this).manage("action" to "switch"))
    }

    @Test
    fun anEmptyGarageIsToldAsEmpty() = runTest {
        assertEquals("Nothing was changed: the garage has no cars yet.", ManageCarCall(this, FakeOwnCars()).manage("action" to "delete"))
    }

    @Test
    fun aSwitchSaysWhenTheAdapterIsStillInAnotherCar() = runTest {
        val call = ManageCarCall(this)
        call.adapter = AdapterSeen.ConnectedNow("OBDLink CX", AdapterReads.GarageCar("GTI"))
        assertContains(call.manage("action" to "switch", "car" to "Accord"), "But the adapter is plugged into another car from the garage, the GTI")
    }

    @Test
    fun aNewCarIsMadeAndPickedBeforeDetailsSentInTheSameTurnAreSaved() = runTest {
        val call = ManageCarCall(this)
        val details = ModelEvent.ToolCall(OttoTool.SaveCarDetails.toolName, mapOf("make" to "Mazda"))
        val told = call.says("I also have a Mazda, call it Zoom.", details, call.manageCar("action" to "add", "name" to "Zoom"))
        assertContains(told.last(), "Added the Zoom to the garage, and this call is now about it.")
        assertEquals(listOf<Pair<String?, ModelEvent.ToolCall>>("Zoom" to details), call.saves)
        assertEquals(listOf("GTI", "Accord", "2016 Ford F-150", "Zoom"), call.cars.cars.map { it.name })
    }

    @Test
    fun aNewCarWithNoNameIsLeftForTheAppToName() = runTest {
        val call = ManageCarCall(this)
        assertContains(call.manage("action" to "add"), "Added a new car with no name yet to the garage")
        assertEquals("New car", call.cars.cars.last().name)
    }

    @Test
    fun aNameAnotherCarHasIsRefusedSoVoiceCanStillTellThemApart() = runTest {
        val call = ManageCarCall(this)
        call.cars.found = foundPacifica
        listOf(arrayOf("action" to "add", "name" to "accord"), arrayOf("action" to "rename", "name" to "Accord"), arrayOf("action" to "name_found", "name" to "Accord")).forEach {
            assertContains(call.manage(*it), "Nothing was changed: another car in the garage is already called Accord.")
        }
        assertEquals(listOf(gti, accord, truck), call.cars.cars)
    }

    @Test
    fun aRenameChangesTheCarOfTheCallOrTheOneNamed() = runTest {
        val call = ManageCarCall(this)
        assertEquals("Renamed: the GTI is now called Rabbit.", call.manage("action" to "rename", "name" to "Rabbit"))
        assertEquals("Renamed: the Accord is now called Bob.", call.manage("action" to "rename", "car" to "Accord", "name" to "Bob"))
        assertEquals(listOf("Rabbit", "Bob", "2016 Ford F-150"), call.cars.cars.map { it.name })
        assertEquals("Nothing was changed: ask the user for the new name.", call.manage("action" to "rename"))
    }

    @Test
    fun theCarTheAdapterFoundIsSavedAsANewCarOrOnAGarageCar() = runTest {
        val call = ManageCarCall(this)
        call.cars.found = foundPacifica
        assertContains(call.manage("action" to "name_found", "name" to "Van"), "Saved what the adapter read on the Van, and this call is now about it.")
        call.cars.found = foundPacifica
        assertContains(call.manage("action" to "name_found", "car" to "Accord"), "Saved what the adapter read on the Accord")
        assertEquals(accord.id, call.cars.picked)
        assertContains(call.manage("action" to "name_found", "name" to "Van two"), "Nothing was saved: no new car from the adapter is waiting for a name.")
    }

    @Test
    fun aFoundCarThatIsNotTheGarageCarNamedIsNotSavedOnIt() = runTest {
        val call = ManageCarCall(this)
        call.cars.found = foundPacifica
        call.cars.onlyFits = truck.id
        assertContains(call.manage("action" to "name_found", "car" to "Accord"), "Nothing was saved: the car the adapter read is not the Accord")
        assertEquals(gti.id, call.cars.picked)
    }

    @Test
    fun aFoundCarThatIsNotTheUsersMovesTheCallToItAsAGuest() = runTest {
        val call = ManageCarCall(this)
        call.cars.found = foundPacifica
        val told = call.manage("action" to "not_mine")
        assertContains(told, "2019 Chrysler Pacifica")
        assertContains(told, "nothing from the read is saved")
        assertContains(told, "P0300")
        assertEquals(foundPacifica, (call.tools.car() as CarSnapshot.Guest).guest.scan)
        assertEquals(listOf("guest"), call.reads.moves)
        assertContains(call.manage("action" to "not_mine"), "Nothing was changed: no new car from the adapter is waiting")
    }

    @Test
    fun aFoundCarThatIsNotTheUsersKeepsWhatTheySaidAboutTheGuestOfTheCall() = runTest {
        val call = ManageCarCall(this, start = CallCar.Guest(GuestCar(CarDetails("Chrysler", null, null, null, null), GuestReason.Friend)))
        call.cars.found = foundPacifica
        call.manage("action" to "not_mine")
        assertEquals(GuestReason.Friend, (call.tools.car() as CarSnapshot.Guest).guest.reason)
        assertEquals(CardOwner.Guest(1), call.tools.cardOwner())
    }

    @Test
    fun anUnknownActionChangesNothing() = runTest {
        assertContains(ManageCarCall(this).manage("action" to "sell"), "Nothing was changed. Not understood: action must be one of switch, add,")
    }

    @Test
    fun aSwitchOrAnAddOutOfAGuestCarLeavesItTheWayUseGarageCarDoes() = runTest {
        listOf(arrayOf("action" to "switch", "car" to "Accord"), arrayOf("action" to "add", "name" to "Van")).forEach { action ->
            val call = ManageCarCall(this, start = CallCar.Guest(GuestCar.NoDetails))
            call.manage(*action)
            assertEquals(listOf("own car"), call.reads.moves)
            assertFalse(call.tools.car() is CarSnapshot.Guest)
            assertEquals(PastCallCar.Guest, call.tools.carToRemember())
        }
    }

    @Test
    fun aSwitchCutOffByTheUserStillLeavesTheGuestCarWhole() = runTest {
        val call = ManageCarCall(this, start = CallCar.Guest(GuestCar.NoDetails))
        val saving = CompletableDeferred<Unit>()
        call.cars.afterPick = { saving.await() }
        val cut = launch { call.tools.ownCars.pick(accord.id) }
        runCurrent()
        assertEquals(accord.id, call.cars.picked)
        cut.cancel()
        saving.complete(Unit)
        runCurrent()
        assertEquals(listOf("own car"), call.reads.moves)
        assertFalse(call.tools.car() is CarSnapshot.Guest)
    }

    @Test
    fun aCarChangedDuringAGuestCallLeavesTheCallOnTheGuest() = runTest {
        val call = ManageCarCall(this, start = CallCar.Guest(GuestCar.NoDetails))
        assertContains(call.manage("action" to "rename", "name" to "Rabbit"), "Nothing was changed: say which car.")
        call.manage("action" to "rename", "car" to "GTI", "name" to "Rabbit")
        call.manage("action" to "switch", "car" to "Civic")
        assertEquals(emptyList(), call.reads.moves)
        assertEquals("Rabbit", call.cars.cars.first().name)
        assertEquals(CarSnapshot.Guest(GuestCar.NoDetails), call.tools.car())
    }

    @Test
    fun aCallThatVisitedAnotherGarageCarIsRememberedForNeitherEvenAfterGoingBack() = runTest {
        val call = ManageCarCall(this)
        assertEquals(PastCallCar.Own(gti.id), call.tools.carToRemember())
        call.manage("action" to "switch", "car" to "Accord")
        assertEquals(PastCallCar.Changed, call.tools.carToRemember())
        call.manage("action" to "switch", "car" to "GTI")
        assertEquals(PastCallCar.Changed, call.tools.carToRemember())
    }

    @Test
    fun theLogHoldsTheActionButNoNameAndNoVin() = runTest {
        val call = ManageCarCall(this)
        call.manage("action" to "rename", "name" to "Rabbit")
        call.manage("action" to "set_vin", "vin" to "2T1BURHE0JC000001")
        assertEquals(listOf("manage_car rename outcome=Done", "manage_car set_vin asked"), call.log)
        val logged = ToolArguments.logged("manage_car", mapOf("action" to "set_vin", "car" to "GTI", "name" to "Rabbit", "vin" to "2T1BURHE0JC000001"))
        assertEquals("action:set_vin,car:given,name:given,vin:given", logged)
    }
}
