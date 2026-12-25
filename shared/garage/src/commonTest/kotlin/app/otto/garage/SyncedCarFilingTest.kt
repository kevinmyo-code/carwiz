package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.DebugLog
import app.otto.obd.ScanOutcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest

class SyncedCarFilingTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val phone = SyncedPhone()
    private val lines = mutableListOf<String>()
    private var outcome = ScanOutcome.Scanned(cloneProfile, carScan(civicVin, stored = codes("P0420")))
    private val scanning = Scanning(
        FakeRadio(),
        phone.saved,
        now = { at(1_800_000_000) },
        newId = { CarId("new") },
        read = { _, _, _ -> Connection.Open(outcome) },
        readOpenLink = { _, _ -> Connection.Open(outcome) },
        decodeVin = { vinNeverDecodes.decode(it) },
        log = DebugLog { _, message -> lines += message },
    )

    private suspend fun syncBrings(vin: Vin) = phone.take(
        parts(
            carKey("theirs") to """{"vin":"${vin.value}"}""",
            carKey("theirs", "name") to """{"name":"Daily driver"}""",
            carKey("other") to "{}",
        ),
    )

    @Test
    fun aCarThatSyncBringsWhileItsNewCarSheetIsOpenGetsTheScan() = runTest {
        scanning.read(obdLink, target = null)
        assertIs<ScanState.NewCar>(scanning.state.value)
        syncBrings(civicVin)
        phone.saved.update { it.select(CarId("other")) }
        scanning.addCar("Civic")

        val theirs = CarId("theirs")
        assertEquals(listOf(theirs to "Daily driver", CarId("other") to "New car"), phone.garage().cars.map { it.id to it.name })
        assertEquals(listOf(Scan(at(1_800_000_000), outcome.scan)), phone.garage().car(theirs)?.scans)
        assertEquals(SelectedCar.Own(theirs), phone.garage().selected)
        assertEquals(ScanState.Found(theirs), scanning.state.value)
        assertEquals(theirs, scanning.onAdapter.garageCar())
        assertEquals("added car theirs", lines.last())
    }

    @Test
    fun aScannedCarIsStillAddedBesideAnotherThatSyncBrings() = runTest {
        scanning.read(obdLink, target = null)
        syncBrings(corollaVin)
        scanning.addCar("Civic")
        val added = phone.garage().car(CarId("new"))
        assertEquals("Civic" to civicVin, added?.name to added?.vin)
        assertEquals(3, phone.garage().cars.size)
        assertEquals(ScanState.Found(CarId("new")), scanning.state.value)
    }

    @Test
    fun aRefreshFromACarThatSyncRemovedIsNotFiledOnTheNextCar() = runTest {
        phone.holds(Garage().add(CarId("e36"), "E36").add(CarId("gti"), "GTI", civicVin))
        scanning.read(obdLink, target = null)
        assertEquals(CarId("gti"), scanning.onAdapter.garageCar())
        val e36 = phone.garage().car(CarId("e36"))
        phone.take(remove = setOf(carKey("gti")))
        assertEquals(CarId("e36"), phone.garage().ownCar)

        repeat(2) { scanning.refresh(obdLink) }
        assertEquals(listOf(e36), phone.garage().cars)
        assertIs<ScanState.NewCar>(scanning.state.value)
        assertEquals(AdapterPlace.UnknownCar(), scanning.onAdapter.place())
    }

    @Test
    fun aRefreshAfterTheLinkDroppedInACarThatSyncRemovedIsNotFiledOnTheNextCar() = runTest {
        phone.holds(Garage().add(CarId("e36"), "E36").add(CarId("gti"), "GTI", civicVin))
        scanning.read(obdLink, target = null)
        val e36 = phone.garage().car(CarId("e36"))
        phone.take(remove = setOf(carKey("gti")))
        scanning.onAdapter.linkDropped()
        scanning.refresh(obdLink)
        assertEquals(listOf(e36), phone.garage().cars)
        assertIs<ScanState.NewCar>(scanning.state.value)
    }

    @Test
    fun aRefreshStillFindsACarByItsVinWhenTheCarReadLastIsGone() = runTest {
        phone.holds(Garage().add(CarId("e36"), "E36").add(CarId("gti"), "GTI", civicVin))
        scanning.read(obdLink, target = null)
        phone.take(parts(carKey("theirs") to """{"vin":"${civicVin.value}"}"""), remove = setOf(carKey("gti")))
        scanning.refresh(obdLink)
        assertEquals(1, phone.garage().car(CarId("theirs"))?.scans?.size)
        assertEquals(CarId("theirs"), scanning.onAdapter.garageCar())
    }
}
