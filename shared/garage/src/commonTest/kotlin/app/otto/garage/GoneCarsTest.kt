package app.otto.garage

import app.otto.model.CarId
import app.otto.sync.Arriving
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class GoneCarsTest {
    private val civic = CarId("civic")
    private val joined = bareCar.copy(syncedAs = AccountCarId("theirs"))

    @Test
    fun eachCarThatSyncRemovedIsToldOnceByItsIdHere() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic, joined)))
        phone.take(remove = setOf(carKey("civic"), carKey("civic", "details"), carKey("theirs")))
        assertEquals(listOf(civic, CarId("bare")), phone.gone)
        phone.take(remove = setOf(carKey("civic")))
        assertEquals(2, phone.gone.size)
    }

    @Test
    fun aCarTheUserDeletedOrThatStaysIsNotTold() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic, joined)))
        phone.saved.update { it.delete(civic) }
        phone.take(remove = setOf(carKey("civic"), carKey("theirs", "details")))
        assertEquals(emptyList(), phone.gone)
    }

    @Test
    fun aCarIsToldAfterTheSaveAndOutsideTheLock() = runTest {
        val file = MemoryFile()
        val seen = mutableListOf<List<CarId>>()
        lateinit var phone: SyncedPhone
        phone = SyncedPhone(file) {
            seen += GarageStore(file, KeptCopies()).load().garage.cars.map { it.id }
            phone.saved.update { it.introduce() }
        }
        phone.holds(Garage(listOf(wholeCivic, bareCar)))
        phone.take(remove = setOf(carKey("civic")))
        assertEquals(listOf(listOf(CarId("bare"))), seen)
        assertTrue(phone.garage().introduced)
    }

    @Test
    fun aFailureToForgetOneCarIsLoggedAndTheSyncAndTheOtherCarGoOn() = runTest {
        val phone = SyncedPhone { if (it == civic) error("the photo stayed") }.holds(Garage(listOf(wholeCivic, joined)))
        assertTrue(phone.take(remove = setOf(carKey("civic"), carKey("theirs"))))
        assertEquals(listOf(civic, CarId("bare")), phone.gone)
        assertTrue("the photo stayed" in phone.lines.single())
        phone.take()
        assertEquals(2, phone.gone.size)
    }

    @Test
    fun aCarWhoseRemovalWasNotWrittenIsToldOnlyOnceItIs() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic)))
        phone.file.full = true
        assertEquals(false, phone.take(remove = setOf(carKey("civic"))))
        assertEquals(emptyList(), phone.gone)
        phone.file.full = false
        assertTrue(phone.take())
        assertEquals(listOf(civic), phone.gone)
    }

    @Test
    fun aStopTellsNoCar() = runTest {
        val phone = SyncedPhone().holds(Garage(listOf(wholeCivic)))
        phone.synced.update(Arriving.Nothing) { null }
        assertEquals(emptyList(), phone.gone)
    }
}
