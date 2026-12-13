package app.otto.garage

import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class MaintenanceStoreTest {
    private val file = MemoryFile()
    private val kept = KeptCopies()
    private val store = GarageStore(file, kept)
    private val civic = CarId("civic")

    private val fileFromBeforeTheLog = """
        {"cars":[{"id":"civic","name":"Dad's Civic","vin":"${civicVin.value}",
        "scans":[{"at":1700000000000,"vin":{"value":"${civicVin.value}"},"stored":{"value":["P0420"]},"pending":{"failure":"TimedOut"},
        "permanent":{"value":[]},"readiness":{"value":{"checkEngineLightOn":true,"storedCodeCount":1,"monitors":{"Catalyst":"Incomplete"}}}}],
        "decode":{"outcome":"Decoded","make":"HONDA","model":"Civic","year":2016},
        "odometer":{"miles":64000,"at":1700000000000},
        "told":{"liters":2.0,"cylinders":4,"fuel":"Gasoline"},
        "notKnown":{"Engine":1700000000000}}],
        "selected":"civic",
        "adapters":{"00:11":{"identity":"ELM327 v2.1","stnIdentity":null,"replies":{"EchoOff":"Accepted"}}}}
    """.trimIndent()

    @Test
    fun aGarageFileSavedBeforeTheLogLoadsWithNoProblemAndAnEmptyLog() = runTest {
        file.text = fileFromBeforeTheLog
        val load = store.load()
        assertEquals(emptyList(), load.problems)
        assertEquals(MaintenanceLog(), load.garage.cars.single().maintenance)
        assertEquals("Dad's Civic", load.garage.cars.single().name)
        assertEquals(emptyList(), kept.texts)
    }

    @Test
    fun theLogAndTheSkippedItemsComeBackAfterARestart() = runTest {
        val garage = Garage().add(civic, "Civic")
            .logService(civic, ServiceEntry(ServiceItem.OilChange, DoneWhen.On(at(1_790_000_000)), Miles(61_500), EntrySource.Call))
            .logService(civic, ServiceEntry(ServiceItem.TireRotation, DoneWhen.About(4, at(1_800_000_000)), mileage = null, EntrySource.App))
            .serviceNotKnown(civic, ServiceItem.BrakePads, at(1_800_000_000))
            .quickCheckOffered(civic, at(1_800_000_100))
        store.save(garage)
        assertEquals(LoadedGarage(garage, problems = emptyList()), GarageStore(file, kept).load())
    }

    @Test
    fun aGarbledLogEntryIsNamedAsAProblemAndTheOldFileKept() = runTest {
        val text = """{"cars":[{"id":"a","name":"Civic","maintenance":{"entries":[{"item":"Wiper blades","doneOn":1790000000000,"source":"Call"}]}}]}"""
        file.text = text
        val load = store.load()
        assertEquals(
            listOf(GarageProblem.DetailsNotRead("Civic", """{"entries":[{"item":"Wiper blades","doneOn":1790000000000,"source":"Call"}]}""")),
            load.problems,
        )
        assertEquals(MaintenanceLog(), load.garage.cars.single().maintenance)
        assertEquals(listOf(text), kept.texts)
    }

    @Test
    fun aQuickCheckOfferAloneIsSavedAndComesBack() = runTest {
        val garage = Garage().add(civic, "Civic").quickCheckOffered(civic, at(1_800_000_100))
        store.save(garage)
        assertEquals(LoadedGarage(garage, problems = emptyList()), GarageStore(file, kept).load())
    }
}
