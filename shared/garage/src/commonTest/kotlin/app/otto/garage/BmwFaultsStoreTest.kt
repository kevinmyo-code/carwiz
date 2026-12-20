package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.BmwCode
import app.otto.obd.BmwFault
import app.otto.obd.BmwFaultService
import app.otto.obd.BmwFaults
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class BmwFaultsStoreTest {
    private val file = MemoryFile()
    private val store = GarageStore(file, KeptCopies())
    private val e90 = CarId("e90")

    private fun scanWith(epochSeconds: Long, faults: Reading<BmwFaults>?) = scan(epochSeconds, carScan().copy(bmwEngine = faults))

    private fun fault(code: String, status: Int) = BmwFault(BmwCode.parse(code)!!, status)

    @Test
    fun eachKindOfBmwReadComesBackAfterARestart() = runTest {
        val scans = listOf(
            scanWith(1_000, Reading.Read(BmwFaults.Read(BmwFaultService.Kwp2000, listOf(fault("2A82", 0x24), fault("2D5A", 0x20))))),
            scanWith(2_000, Reading.Read(BmwFaults.Read(BmwFaultService.Uds, listOf(fault("130104", 0x2F))))),
            scanWith(3_000, Reading.Read(BmwFaults.AdapterCannotAddress)),
            scanWith(4_000, Reading.Read(BmwFaults.DmeSilent)),
            scanWith(5_000, Reading.Read(BmwFaults.DmeRefused)),
            scanWith(6_000, Reading.NotRead.Garbled),
            scanWith(7_000, null),
        )
        val garage = Garage().add(e90, "E90", scans = scans)
        store.save(garage)
        assertEquals(LoadedGarage(garage, problems = emptyList()), GarageStore(file, KeptCopies()).load())
    }

    @Test
    fun aScanSavedBeforeBmwReadsLoadsWithNoBmwRead() = runTest {
        file.text = """{"cars":[{"id":"e90","name":"E90","scans":[{"at":1700000000000,"vin":{"failure":"NoData"},""" +
            """"stored":{"value":["P0011"]},"pending":{"value":[]},"permanent":{"value":[]},""" +
            """"readiness":{"value":{"checkEngineLightOn":true,"storedCodeCount":1,"monitors":{}}}}]}]}"""
        val loaded = store.load()
        assertEquals(emptyList(), loaded.problems)
        assertNull(loaded.garage.car(e90)!!.scans.single().reads.bmwEngine)
    }

    @Test
    fun aSavedBmwCodeThisVersionCannotReadLoadsAsGarbled() = runTest {
        file.text = """{"cars":[{"id":"e90","name":"E90","scans":[{"at":1700000000000,"vin":{"failure":"NoData"},""" +
            """"stored":{"value":[]},"pending":{"value":[]},"permanent":{"value":[]},""" +
            """"readiness":{"value":{"checkEngineLightOn":false,"storedCodeCount":0,"monitors":{}}},""" +
            """"bmwEngine":{"value":{"type":"read","service":"Kwp2000","faults":[{"code":"2A8","status":36}]}}}]}]}"""
        val loaded = store.load()
        assertEquals(emptyList(), loaded.problems)
        assertEquals(Reading.NotRead.Garbled, loaded.garage.car(e90)!!.scans.single().reads.bmwEngine)
    }
}
