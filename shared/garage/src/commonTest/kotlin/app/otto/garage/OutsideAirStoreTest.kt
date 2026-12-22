package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.OutsideAir
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class OutsideAirStoreTest {
    private val file = MemoryFile()
    private val civic = CarId("civic")

    private fun scanIn(epochSeconds: Long, outside: OutsideAir?) = scan(epochSeconds, carScan().copy(outside = outside))

    @Test
    fun theOutsideAirOfEachScanComesBackAfterARestart() = runTest {
        val scans = listOf(OutsideAir(celsius = -4.0, pressureKpa = 101.0), OutsideAir(celsius = 21.0), OutsideAir(pressureKpa = 84.0), null)
        val garage = Garage().add(civic, "Civic", scans = scans.mapIndexed { n, outside -> scanIn(1_000L + n, outside) })
        GarageStore(file, KeptCopies()).save(garage)
        assertEquals(LoadedGarage(garage, problems = emptyList()), GarageStore(file, KeptCopies()).load())
    }

    @Test
    fun aRefreshThatDiffersOnlyInTheOutsideAirAddsNoScan() {
        val garage = Garage().add(civic, "Civic", scans = listOf(scanIn(1_000, OutsideAir(celsius = 4.0))))
        assertEquals(1, garage.refresh(scanIn(2_000, OutsideAir(celsius = 9.0)), onAdapter = civic).car(civic)!!.scans.size)
    }

    @Test
    fun aScanSavedBeforeTheOutsideAirWasReadLoadsWithoutIt() = runTest {
        file.text = """{"cars":[{"id":"civic","name":"Civic","scans":[{"at":1700000000000,"vin":{"failure":"NoData"},""" +
            """"stored":{"value":["P0011"]},"pending":{"value":[]},"permanent":{"value":[]},""" +
            """"readiness":{"value":{"checkEngineLightOn":true,"storedCodeCount":1,"monitors":{}}}}]}]}"""
        val loaded = GarageStore(file, KeptCopies()).load()
        assertEquals(emptyList(), loaded.problems)
        assertEquals(listOf(null), loaded.garage.car(civic)!!.scans.map { it.reads.outside })
    }
}
