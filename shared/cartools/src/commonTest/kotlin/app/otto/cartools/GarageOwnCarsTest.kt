package app.otto.cartools

import app.otto.garage.AdapterRadio
import app.otto.garage.CarDeletion
import app.otto.garage.CarLeftover
import app.otto.garage.Connection
import app.otto.garage.DriveBook
import app.otto.garage.DriveFiles
import app.otto.garage.GarageStore
import app.otto.garage.NearbyAdapter
import app.otto.garage.RadioReadiness
import app.otto.garage.SavedGarage
import app.otto.garage.Scan
import app.otto.garage.Scanning
import app.otto.garage.TextFile
import app.otto.garage.VinDecode
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.model.Vin
import app.otto.obd.ByteLink
import app.otto.obd.CarScan
import app.otto.obd.Reading
import app.otto.voice.CarChange
import app.otto.voice.CarDeleted
import app.otto.voice.CarLeftBehind
import app.otto.voice.FoundCar
import app.otto.voice.OwnCar
import app.otto.voice.OwnVinCheck
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest

class GarageOwnCarsTest {
    private val gti = CarId("gti")
    private val accord = CarId("accord")
    private val gone = CarId("gone")
    private val gtiVin = Vin.parse("2T1BURHE0JC000001")!!
    private val accordVin = Vin.parse("19XFC2F59GE000002")!!
    private val otherVin = Vin.parse("1HGCM82633A004352")!!
    private val at = Instant.fromEpochSeconds(1_000)

    private val file = object : TextFile {
        var text: String? = null

        override suspend fun read(): String? = text

        override suspend fun write(text: String) {
            this.text = text
        }
    }

    private val noDrives = object : DriveFiles {
        override suspend fun names(): List<String> = emptyList()

        override suspend fun read(name: String): String? = null

        override suspend fun write(name: String, text: String) = Unit

        override suspend fun delete(name: String) = Unit
    }

    private val noRadio = object : AdapterRadio {
        override fun readiness(): RadioReadiness = RadioReadiness.Off

        override fun sightings(): Flow<NearbyAdapter> = emptyFlow()

        override suspend fun <T> connect(adapter: NearbyAdapter, use: suspend (ByteLink) -> T): Connection<T> = error("these tests connect no adapter")
    }

    private val garage = SavedGarage(GarageStore(file, setAside = {}))
    private var notesForgotten = true

    private val scanning = Scanning(
        noRadio, garage, { at }, { CarId("new") },
        read = { _, _, _ -> error("these tests read no car") }, readOpenLink = { _, _ -> error("these tests read no car") }, decodeVin = { VinDecode.UnknownVin },
    )

    private val cars = GarageOwnCars(
        garage,
        CarDeletion(garage, DriveBook(noDrives), forgetNotes = { notesForgotten }, appFiles = mapOf(CarLeftover.Photo to { error("the photo is locked") })),
        scanning,
        { CarId("new") },
        { Units.Metric },
    )

    private fun scanOf(vin: Vin) =
        Scan(at, CarScan(Reading.Read(vin), Reading.Read(emptyList()), Reading.Read(emptyList()), Reading.Read(emptyList()), Reading.NotRead.NoData, null))

    private suspend fun filled() = garage.update { it.add(accord, "Accord", accordVin, listOf(scanOf(accordVin))).add(gti, "GTI") }

    @Test
    fun aChangeToACarThatIsGoneIsToldAndChangesNothing() = runTest {
        filled()
        val before = garage.load()
        assertEquals(CarChange.NoCar, cars.pick(gone))
        assertEquals(CarChange.NoCar, cars.rename(gone, "Ghost"))
        assertEquals(CarDeleted.NoCar, cars.delete(gone))
        assertEquals(OwnVinCheck.Refused.NoCar, cars.saveVin(gone, otherVin))
        assertEquals(before, garage.load())
    }

    @Test
    fun aCarAddedWithNoNameGetsTheAppsOwnNameAndIsPicked() = runTest {
        filled()
        assertEquals(CarId("new"), cars.add(null))
        assertEquals(OwnCar(CarId("new"), "New car", CarDetails.None), cars.all().last())
        assertEquals(CarId("new"), garage.load().ownCar)
        assertEquals(true, garage.load().car(CarId("new"))?.nameByOtto)
    }

    @Test
    fun whatStaysBehindADeletedCarIsNamed() = runTest {
        filled()
        notesForgotten = false
        assertEquals(CarDeleted.Done(setOf(CarLeftBehind.Notes, CarLeftBehind.Photo)), cars.delete(gti))
        assertNull(garage.load().car(gti))
    }

    @Test
    fun aVinIsSavedOnlyWhereItFitsAndNeverOverOneTheCarGave() = runTest {
        filled()
        assertEquals(OwnVinCheck.Refused.NotAVin, cars.checkVin(gti, "2T1BURHE0JC"))
        assertEquals(OwnVinCheck.Refused.OnAnotherCar, cars.saveVin(gti, accordVin))
        assertEquals(OwnVinCheck.Refused.ReadFromCar, cars.saveVin(accord, otherVin))
        assertEquals(OwnVinCheck.Refused.AlreadySet, cars.saveVin(accord, accordVin))
        assertEquals(OwnVinCheck.Fits(gtiVin), cars.checkVin(gti, gtiVin.value.lowercase()))
        assertNull(garage.load().car(gti)?.vin)
        assertEquals(OwnVinCheck.Fits(gtiVin), cars.saveVin(gti, gtiVin))
        assertEquals(gtiVin, garage.load().car(gti)?.vin)
        assertEquals(OwnVinCheck.Fits(otherVin), cars.saveVin(gti, otherVin))
        assertEquals(accordVin, garage.load().car(accord)?.vin)
    }

    @Test
    fun withNoCarFoundThereIsNothingToSaveOrKeepOut() = runTest {
        filled()
        assertEquals(FoundCar.NothingWaiting, cars.saveFoundAsNew("Van"))
        assertEquals(FoundCar.NothingWaiting, cars.saveFoundOn(gti))
        assertNull(cars.foundIsNotMine())
        assertEquals(gti, garage.load().ownCar)
    }
}
