package app.otto.garage

import app.otto.model.CarId
import app.otto.sync.partKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class PartRemovalTest {
    @Test
    fun eachPartThatGoesLeavesAllTheOthers() = runTest {
        val before = SyncedPhone().holds(wholeGarage).parts()
        before.keys.filter { it.names.size != 2 }.forEach { key ->
            val phone = SyncedPhone().holds(wholeGarage)
            phone.take(remove = setOf(key))
            assertEquals(before - key, phone.parts(), key.toString())
        }
    }

    @Test
    fun aCarThatLosesEveryPartButItsOwnIsAnUnnamedCarWithItsVin() = runTest {
        val phone = SyncedPhone().holds(wholeGarage)
        phone.take(remove = phone.parts().keys.filter { it.names.size != 2 }.toSet())
        val (civic, bare, tesla) = phone.garage().cars
        assertEquals(SavedCar(CarId("civic"), "New car", civicVin, emptyList()), civic)
        assertEquals(bareCar, bare)
        assertEquals(bareCar.copy(id = CarId("tesla")), tesla)
        assertEquals(false, phone.garage().introduced)
    }

    @Test
    fun aRemovedCarTakesEverythingItOwnsAndAnotherCarIsSelected() = runTest {
        val phone = SyncedPhone().holds(wholeGarage.copy(cars = listOf(wholeCivic, bareCar)))
        phone.take(remove = setOf(carKey("civic")))
        assertEquals(parts(partKey("introduced") to "true", carKey("bare") to "{}"), phone.parts())
        assertEquals(SelectedCar.Own(CarId("bare")), phone.garage().selected)
    }

    @Test
    fun removingWhatIsNotHereChangesNothing() = runTest {
        val phone = SyncedPhone().holds(wholeGarage)
        val notHere = setOf(
            carKey("other"),
            carKey("other", "name"),
            carKey("civic", "told"),
            carKey("civic", "told", "colour"),
            carKey("civic", "notKnown", "Fuel"),
            carKey("civic", "interval", "BrakePads"),
            carKey("civic", "scan", "5"),
            carKey("civic", "somethingNew"),
            partKey("somethingNew"),
        )
        phone.take(remove = notHere, marks = null)
        assertEquals(wholeGarage, phone.garage())
        assertEquals(1, phone.file.writes)
    }
}
