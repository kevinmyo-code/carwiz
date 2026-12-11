package app.otto.garage

import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class MemoryFile(var text: String? = null) : TextFile {
    override suspend fun read(): String? = text

    override suspend fun write(text: String) {
        this.text = text
    }
}

class GarageStoreTest {
    private val file = MemoryFile()
    private val unreadable = MemoryFile()
    private val store = GarageStore(file, unreadable)

    @Test
    fun firstLaunchIsAnEmptyGarage() = runTest {
        assertEquals(Garage(), store.load())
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
        assertEquals(garage, GarageStore(file, unreadable).load())
    }

    @Test
    fun anUnreadableFileIsKeptAsideAndTheGarageStartsEmpty() = runTest {
        file.text = "{ not json"
        assertEquals(Garage(), store.load())
        assertEquals("{ not json", unreadable.text)
    }

    @Test
    fun aStoredCodeOrVinThatNoLongerParsesIsAGarbledRead() = runTest {
        file.text = """{"cars":[{"id":"a","name":"A","scans":[{"at":5,"vin":{"value":"short"},""" +
            """"stored":{"value":["P0420","X9999"]},"pending":{"value":[]},"permanent":{"failure":"NoData"},""" +
            """"readiness":{"failure":"SomethingNew"}}]}]}"""
        val reads = store.load().cars.single().scans.single().reads
        assertEquals(Reading.NotRead.Garbled, reads.vin)
        assertEquals(Reading.NotRead.Garbled, reads.stored)
        assertEquals(Reading.NotRead.NoData, reads.permanent)
        assertEquals(Reading.NotRead.Garbled, reads.readiness)
    }
}
