package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.CarOdometer
import app.otto.obd.DebugLog
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

private class CopyFailed : Exception()

class GarageStoreTest {
    private val file = MemoryFile()
    private val kept = KeptCopies()
    private val lines = mutableListOf<String>()
    private val store = GarageStore(file, kept, DebugLog { topic, message -> lines += "${topic.tag} $message" })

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
        val store = GarageStore(file, setAside = { throw CopyFailed() })
        assertFailsWith<CopyFailed> { store.load() }
        assertEquals("{ not json", file.text)
    }

    @Test
    fun anAdapterThatCannotBeReadIsDroppedAndLoggedAndTheCarsStillLoad() = runTest {
        file.text = """{"cars":[{"id":"civic","name":"Daily driver"}],"adapters":{""" +
            """"00:11":{"identity":"ELM327 v1.5","stnIdentity":null},""" +
            """"00:22":{"identity":"ELM327 v2.1","stnIdentity":null,"replies":{}}}}"""
        val load = store.load()
        assertEquals(emptyList(), load.problems)
        assertEquals(listOf("Daily driver"), load.garage.cars.map { it.name })
        assertEquals(setOf("00:22"), load.garage.adapters.keys)
        assertEquals(emptyList(), kept.texts)
        assertTrue(lines.single().let { it.startsWith("Otto/Garage") && "00:11" in it })
    }

    @Test
    fun aDroppedPartIsLoggedByWhatItIsAndNotByWhatItHeld() = runTest {
        file.text = """{"cars":[{"id":"a","name":"Corolla","decode":{"outcome":"Maybe","make":"Toyota"}}],""" +
            """"adapters":{"00:11":{"identity":"Mum's adapter"}}}"""
        store.load()
        assertEquals(listOf("Otto/Garage dropped unreadable adapter 00:11", "Otto/Garage dropped unreadable VIN decode of car a"), lines)
    }

    @Test
    fun optionalPartsOfTheWrongShapeAreDroppedAndLoggedAndTheCarsStillLoad() = runTest {
        file.text = """{"cars":[{"id":"civic","name":"Daily driver"}],"selected":5,"adapters":[]}"""
        val civic = SavedCar(CarId("civic"), "Daily driver", vin = null, scans = emptyList())
        assertEquals(LoadedGarage(Garage(listOf(civic), introduced = true), problems = emptyList()), store.load())
        assertEquals(2, lines.size)
    }

    @Test
    fun theIntroductionMarkIsWrittenEvenWhenOttoHasNotIntroducedHimselfYet() = runTest {
        store.save(Garage().add(CarId("civic"), "Civic"))
        assertTrue(""""introduced":false""" in file.text.orEmpty(), file.text)
        assertEquals(false, GarageStore(file, kept).load().garage.introduced)
    }

    @Test
    fun aFileFromBeforeTheIntroductionMarkIsIntroducedExactlyWhenItHoldsACar() = runTest {
        file.text = """{"cars":[{"id":"civic","name":"Daily driver"}]}"""
        assertEquals(true, store.load().garage.introduced)
        file.text = """{"cars":[]}"""
        assertEquals(false, store.load().garage.introduced)
    }

    @Test
    fun anUnreadableIntroductionMarkIsDroppedAndLoggedAndACarCountsAsIntroduced() = runTest {
        file.text = """{"cars":[{"id":"civic","name":"Daily driver"}],"introduced":"yes"}"""
        assertEquals(true, store.load().garage.introduced)
        assertEquals(listOf("Otto/Garage dropped unreadable introduction"), lines)
    }

    @Test
    fun aCarThatCannotBeReadStillMakesTheGarageUnreadable() = runTest {
        file.text = """{"cars":[{"id":"civic"}]}"""
        assertEquals(listOf(GarageProblem.Unreadable), store.load().problems)
    }

    @Test
    fun theOdometerEachScanReadComesBackAfterARestart() = runTest {
        listOf(kilometres(123_456.7), Reading.Read(CarOdometer.NotSupported), Reading.NotRead.NoData).forEach { odometer ->
            val garage = Garage().add(CarId("corolla"), "Corolla", corollaVin, listOf(scan(1_700_000_000, carScan(corollaVin, odometer = odometer))))
            store.save(garage)
            assertEquals(odometer, GarageStore(file, kept).load().garage.cars.single().scans.single().reads.odometer)
        }
    }

    @Test
    fun aScanSavedBeforeOdometerReadsSaysTheOdometerWasNotAsked() = runTest {
        file.text = """{"cars":[{"id":"a","name":"A","scans":[{"at":5,"vin":{"failure":"NoData"},""" +
            """"stored":{"value":[]},"pending":{"value":[]},"permanent":{"value":[]},"readiness":{"failure":"NoData"}}]}]}"""
        assertEquals(null, store.load().garage.cars.single().scans.single().reads.odometer)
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

    @Test
    fun aSavedGarageFileWritesBackByteForByte() = runTest {
        val text = """{"cars":[{"id":"corolla","name":"Corolla","nameByOtto":false},{"id":"new","name":"New car"},{"id":"civic","name":"Honda","told":{"make":"Honda"},"nameByOtto":true}],"selected":"civic","introduced":true}"""
        file.text = text
        store.save(store.load().garage)
        assertEquals(text, file.text)
    }

    @Test
    fun drivesToMoveThatDoNotLoadAreDroppedAndTheCarsStay() = runTest {
        file.text = """{"cars":[{"id":"a","name":"A"}],"introduced":true,"handovers":[{"from":"a"}]}"""
        val loaded = store.load()
        assertEquals(listOf("A"), loaded.garage.cars.map { it.name })
        assertEquals(emptyList(), loaded.garage.handovers)
        assertEquals(emptyList(), loaded.problems)
    }
}
