package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class FreezeFrameStoreTest {
    private val file = MemoryFile()
    private val store = GarageStore(file, KeptCopies())
    private val civic = CarId("civic")

    private val storedFrame = FreezeFrame.Stored(
        code = DtcCode.parse("P0171")!!,
        values = mapOf(
            LivePid.EngineLoad to Reading.Read(42.0),
            LivePid.CoolantTemperature to Reading.Read(88.0),
            LivePid.VehicleSpeed to Reading.NotRead.NoData,
            LivePid.OxygenSensor3 to Reading.NotRead.AdapterError("BUS ERROR"),
            LivePid.EngineSpeed to Reading.NotRead.TimedOut,
            LivePid.ThrottlePosition to Reading.NotRead.NotAsked,
        ),
        oxygenSensors = OxygenSensorLayout.TwoBanksOfFour,
    )

    private fun scanWith(epochSeconds: Long, frame: Reading<FreezeFrame>?) =
        scan(epochSeconds, carScan(stored = codes("P0420")).copy(freezeFrame = frame))

    @Test
    fun eachKindOfSavedFrameComesBackAfterARestart() = runTest {
        val scans = listOf(
            scanWith(1_000, Reading.Read(storedFrame)),
            scanWith(2_000, Reading.Read(FreezeFrame.NoneStored)),
            scanWith(3_000, Reading.NotRead.NoData),
            scanWith(4_000, Reading.NotRead.AdapterError("CAN ERROR")),
            scanWith(5_000, null),
        )
        val garage = Garage().add(civic, "Civic", scans = scans)
        store.save(garage)
        assertEquals(LoadedGarage(garage, problems = emptyList()), GarageStore(file, KeptCopies()).load())
    }

    @Test
    fun aScanSavedBeforeFramesWereKeptLoadsWithNoFrame() = runTest {
        file.text = """{"cars":[{"id":"civic","name":"Civic","scans":[{"at":1700000000000,"vin":{"failure":"NoData"},""" +
            """"stored":{"value":["P0420"]},"pending":{"value":[]},"permanent":{"value":[]},""" +
            """"readiness":{"value":{"checkEngineLightOn":true,"storedCodeCount":1,"monitors":{"Misfire":"Complete"}}},""" +
            """"odometer":{"value":{}}}]}]}"""
        val loaded = store.load()
        assertEquals(emptyList(), loaded.problems)
        val scan = loaded.garage.car(civic)!!.scans.single()
        assertEquals(codes("P0420"), scan.reads.stored)
        assertNull(scan.reads.freezeFrame)
    }

    @Test
    fun aSavedFrameThisVersionCannotReadLoadsAsGarbledNotAsNoFrame() = runTest {
        file.text = """{"cars":[{"id":"civic","name":"Civic","scans":[{"at":1700000000000,"vin":{"failure":"NoData"},""" +
            """"stored":{"value":["P0420"]},"pending":{"value":[]},"permanent":{"value":[]},""" +
            """"readiness":{"value":{"checkEngineLightOn":true,"storedCodeCount":1,"monitors":{}}},""" +
            """"freezeFrame":{"value":{"type":"stored","code":"P0420","values":{"BoostPressure":{"value":1.2}},"oxygenSensors":"Unknown"}}}]}]}"""
        val loaded = store.load()
        assertEquals(emptyList(), loaded.problems)
        assertEquals(Reading.NotRead.Garbled, loaded.garage.car(civic)!!.scans.single().reads.freezeFrame)
    }

    @Test
    fun aDeletedCarTakesItsSavedFramesWithIt() = runTest {
        val garage = Garage().add(civic, "Civic", scans = listOf(scanWith(1_000, Reading.Read(storedFrame)))).add(CarId("golf"), "Golf")
        store.save(garage)
        assertTrue(file.text!!.contains("P0171"))
        store.save(garage.delete(civic))
        assertFalse(file.text!!.contains("P0171"))
    }
}
