package app.otto.garage

import app.otto.model.CarId
import app.otto.model.DoneBy
import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import app.otto.model.EntryNote
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.Money
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceIntervals
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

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

    private val fileFromBeforeDaysWereWrittenAsDays = """{"cars":[{"id":"civic","name":"Civic","maintenance":{"entries":[{"item":"OilChange","source":"Call","doneOn":1788220800000,"miles":61500},{"item":"BrakePads","source":"Call","doneOn":1767139200000},{"item":"TireRotation","source":"App","monthsAgo":4,"toldAt":1796965200000}]}}],"selected":"civic"}"""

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
            .logService(civic, ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 9, 21)), Miles(61_500), EntrySource.Call))
            .logService(civic, ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.About(4, at(1_800_000_000)), mileage = null, EntrySource.App))
            .serviceNotKnown(civic, ServiceItem.BrakePads, at(1_800_000_000))
            .quickCheckOffered(civic, at(1_800_000_100))
        store.save(garage)
        assertEquals(LoadedGarage(garage, problems = emptyList()), GarageStore(file, kept).load())
    }

    @Test
    fun aDescribedEntryComesBackAfterARestart() = runTest {
        val belt = ServiceEntry(checkNotNull(ServiceWork.Described.of("Replaced the serpentine belt")), DoneWhen.On(LocalDate(2026, 11, 2)), Miles(63_000), EntrySource.App)
        val garage = Garage().add(civic, "Civic").logService(civic, belt)
        store.save(garage)
        assertEquals(LoadedGarage(garage, problems = emptyList()), GarageStore(file, kept).load())
    }

    @Test
    fun anEntrysCostWhoDidItAndNoteComeBackAfterARestart() = runTest {
        val details = EntryDetails(Money.ofCents(14_850), DoneBy.of("Midas"), EntryNote.of("Gates belt, kept the old one"))
        val belt = ServiceEntry(checkNotNull(ServiceWork.Described.of("New belt")), DoneWhen.On(LocalDate(2026, 11, 2)), null, EntrySource.App, details)
        val garage = Garage().add(civic, "Civic").logService(civic, belt)
        store.save(garage)
        assertEquals(LoadedGarage(garage, problems = emptyList()), GarageStore(file, kept).load())
    }

    @Test
    fun anEntryWithANegativeCostIsNamedAsAProblem() = runTest {
        file.text = """{"cars":[{"id":"a","name":"Civic","maintenance":{"entries":[{"description":"New belt","doneOn":"2026-09-01","source":"App","cost":-5}]}}]}"""
        assertEquals(1, store.load().problems.size)
    }

    @Test
    fun anEntryWithBothAnItemAndADescriptionIsNamedAsAProblem() = runTest {
        val text = """{"cars":[{"id":"a","name":"Civic","maintenance":{"entries":[{"item":"OilChange","description":"New belt","doneOn":"2026-09-01","source":"Call"}]}}]}"""
        file.text = text
        val load = store.load()
        assertEquals(1, load.problems.size)
        assertEquals(listOf(text), kept.texts)
    }

    @Test
    fun aGivenDayIsWrittenAsThatDay() = runTest {
        store.save(Garage().add(civic, "Civic").logService(civic, ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 9, 1)), null, EntrySource.Call)))
        assertTrue(""""doneOn":"2026-09-01"""" in file.text.orEmpty(), file.text)
    }

    @Test
    fun aFileFromBeforeDaysWereWrittenAsDaysReadsEachGivenDayAsTheSameDay() = runTest {
        file.text = fileFromBeforeDaysWereWrittenAsDays
        val load = store.load()
        assertEquals(emptyList(), load.problems)
        assertEquals(
            listOf(
                ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 9, 1)), Miles(61_500), EntrySource.Call),
                ServiceEntry(ServiceWork.Listed(ServiceItem.BrakePads), DoneWhen.On(LocalDate(2025, 12, 31)), null, EntrySource.Call),
                ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.About(4, Instant.parse("2026-12-11T05:00:00Z")), null, EntrySource.App),
            ),
            load.garage.cars.single().maintenance.entries,
        )
        assertEquals(emptyList(), kept.texts)
    }

    @Test
    fun aDayThatIsNoDayIsNamedAsAProblemAndTheOldFileKept() = runTest {
        val text = """{"cars":[{"id":"a","name":"Civic","maintenance":{"entries":[{"item":"OilChange","doneOn":"2026-02-30","source":"Call"}]}}]}"""
        file.text = text
        val load = store.load()
        assertEquals(
            listOf(GarageProblem.DetailsNotRead("Civic", """{"entries":[{"item":"OilChange","doneOn":"2026-02-30","source":"Call"}]}""")),
            load.problems,
        )
        assertEquals(listOf(text), kept.texts)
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

    @Test
    fun aCarsOwnIntervalsComeBackAfterARestart() = runTest {
        val milesOnly = checkNotNull(ServiceInterval.of(Miles(10_000), months = null))
        val monthsOnly = checkNotNull(ServiceInterval.of(null, months = 12))
        val garage = Garage().add(civic, "Civic").setIntervals(civic, mapOf(ServiceItem.OilChange to milesOnly, ServiceItem.TireRotation to monthsOnly))
        store.save(garage)
        assertEquals(LoadedGarage(garage, problems = emptyList()), GarageStore(file, kept).load())
    }

    @Test
    fun aFileFromBeforeIntervalsLoadsWithTheDefaults() = runTest {
        file.text = fileFromBeforeDaysWereWrittenAsDays
        val log = store.load().garage.cars.single().maintenance
        assertEquals(emptyMap(), log.intervals)
        assertEquals(ServiceIntervals.of(ServiceItem.OilChange), log.interval(ServiceItem.OilChange))
    }

    @Test
    fun anIntervalWithNoBoundIsNamedAsAProblemAndTheOldFileKept() = runTest {
        val text = """{"cars":[{"id":"a","name":"Civic","maintenance":{"intervals":{"OilChange":{}}}}]}"""
        file.text = text
        val load = store.load()
        assertEquals(listOf(GarageProblem.DetailsNotRead("Civic", """{"intervals":{"OilChange":{}}}""")), load.problems)
        assertEquals(listOf(text), kept.texts)
    }

    @Test
    fun anIntervalOutOfRangeIsNamedAsAProblem() = runTest {
        file.text = """{"cars":[{"id":"a","name":"Civic","maintenance":{"intervals":{"OilChange":{"miles":5000,"months":0}}}}]}"""
        assertEquals(1, store.load().problems.size)
    }
}
