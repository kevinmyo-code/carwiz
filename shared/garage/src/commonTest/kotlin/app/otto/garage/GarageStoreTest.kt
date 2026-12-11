package app.otto.garage

import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

class MemoryFile(var text: String? = null) : TextFile {
    override suspend fun read(): String? = text

    override suspend fun write(text: String) {
        this.text = text
    }
}

class KeptCopies : SetAside {
    val texts = mutableListOf<String>()

    override suspend fun keep(text: String) {
        texts += text
    }
}

class CopyFailed : Exception()

class GarageStoreTest {
    private val file = MemoryFile()
    private val kept = KeptCopies()
    private val store = GarageStore(file, kept)

    @Test
    fun firstLaunchIsAnEmptyGarageWithNoProblem() = runTest {
        assertEquals(LoadedGarage(Garage(), problems = emptyList()), store.load())
    }

    @Test
    fun carsScansAndTheSelectionComeBackAfterARestart() = runTest {
        val reads = carScan(
            vin = corollaVin,
            stored = codes("P0420"),
            pending = Reading.NotRead.TimedOut,
            permanent = Reading.NotRead.AdapterError("CAN ERROR"),
            readiness = readiness(true, Monitor.Misfire to MonitorState.Complete, Monitor.Catalyst to MonitorState.Incomplete),
        )
        val garage = Garage()
            .add(CarId("corolla"), "Mum's \"Corolla\"", corollaVin, listOf(scan(1_700_000_000, reads)))
            .add(CarId("civic"), "Daily driver")
            .select(CarId("corolla"))
        store.save(garage)
        assertEquals(LoadedGarage(garage, problems = emptyList()), GarageStore(file, kept).load())
    }

    @Test
    fun adapterProfilesComeBackAfterARestart() = runTest {
        val garage = Garage().rememberAdapter("00:11", cloneProfile)
        store.save(garage)
        assertEquals(LoadedGarage(garage, problems = emptyList()), GarageStore(file, kept).load())
    }

    @Test
    fun anUnreadableFileIsKeptAsideAndNamedAsAProblem() = runTest {
        file.text = "{ not json"
        assertEquals(LoadedGarage(Garage(), listOf(GarageProblem.Unreadable)), store.load())
        assertEquals(listOf("{ not json"), kept.texts)
    }

    @Test
    fun anEmptyFileIsUnreadableTooAndEachBadFileIsKept() = runTest {
        file.text = "{ not json"
        store.load()
        file.text = ""
        assertEquals(LoadedGarage(Garage(), listOf(GarageProblem.Unreadable)), store.load())
        assertEquals(listOf("{ not json", ""), kept.texts)
    }

    @Test
    fun aCarVinThatNoLongerParsesIsNamedAndTheOldFileKept() = runTest {
        val text = """{"cars":[{"id":"a","name":"Mum's car","vin":"NOT-A-VIN"},{"id":"b","name":"Civic","vin":"${civicVin.value}"}]}"""
        file.text = text
        val load = store.load()
        assertEquals(listOf(GarageProblem.VinNotRead("Mum's car", "NOT-A-VIN")), load.problems)
        assertEquals(listOf(null, civicVin), load.garage.cars.map { it.vin })
        assertEquals(listOf(text), kept.texts)
    }

    @Test
    fun anUnreadableFileIsSetAsideOnceAndTheNextLaunchStartsClean() = runTest {
        file.text = "{ not json"
        store.load()
        assertEquals(LoadedGarage(Garage(), problems = emptyList()), GarageStore(file, kept).load())
        assertEquals(listOf("{ not json"), kept.texts)
    }

    @Test
    fun aCarVinProblemIsSetAsideOnceAndTheCarStaysOnTheNextLaunch() = runTest {
        val text = """{"cars":[{"id":"a","name":"Mum's car","vin":"NOT-A-VIN"}],"selected":"a"}"""
        file.text = text
        val first = store.load()
        assertEquals(LoadedGarage(first.garage, problems = emptyList()), GarageStore(file, kept).load())
        assertEquals(listOf("Mum's car"), first.garage.cars.map { it.name })
        assertEquals(listOf(text), kept.texts)
    }

    @Test
    fun aBadFileStaysInPlaceWhenItsCopyCannotBeKept() = runTest {
        file.text = "{ not json"
        val store = GarageStore(file) { throw CopyFailed() }
        assertFailsWith<CopyFailed> { store.load() }
        assertEquals("{ not json", file.text)
    }

    @Test
    fun aStoredCodeOrVinThatNoLongerParsesIsAGarbledRead() = runTest {
        file.text = """{"cars":[{"id":"a","name":"A","scans":[{"at":5,"vin":{"value":"short"},""" +
            """"stored":{"value":["P0420","X9999"]},"pending":{"value":[]},"permanent":{"failure":"NoData"},""" +
            """"readiness":{"failure":"SomethingNew"}}]}]}"""
        val reads = store.load().garage.cars.single().scans.single().reads
        assertEquals(Reading.NotRead.Garbled, reads.vin)
        assertEquals(Reading.NotRead.Garbled, reads.stored)
        assertEquals(Reading.NotRead.NoData, reads.permanent)
        assertEquals(Reading.NotRead.Garbled, reads.readiness)
    }
}
