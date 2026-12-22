package app.otto.car

import app.otto.cartools.GarageCarTools
import app.otto.cartools.GarageMaintenanceBook
import app.otto.cartools.carSnapshot
import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.garage.GarageStore
import app.otto.garage.SavedGarage
import app.otto.garage.TextFile
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.voice.AdapterSeen
import app.otto.voice.KnownIssues
import app.otto.voice.ModelEvent
import app.otto.voice.NoAdapterSetup
import app.otto.voice.NoCodeClears
import app.otto.voice.NoDriveHistory
import app.otto.voice.NoDetailsBook
import app.otto.voice.NoKnowledge
import app.otto.voice.NoPortLocations
import app.otto.voice.demo.NoOwnCars
import app.otto.voicetest.checkup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class GarageMaintenanceBookTest {
    private val now = Instant.parse("2026-12-13T10:00:00Z")
    private val moose = CarId("moose")
    private val civic = CarId("civic")
    private val file = object : TextFile {
        var text: String? = null

        override suspend fun read() = text

        override suspend fun write(text: String) {
            this.text = text
        }
    }
    private val garage = SavedGarage(GarageStore(file, setAside = {}))
    private val tools = GarageCarTools(
        { carSnapshot(garage.garage.value, now, Units.UsCustomary) },
        { AdapterSeen.Never },
        MutableStateFlow(CallLive.Off),
        NoDetailsBook,
        GarageMaintenanceBook(garage, now = { now }, zone = { TimeZone.UTC }),
        NoAdapterSetup,
        NoPortLocations,
        { Units.UsCustomary },
        TimeSource.Monotonic,
        frame = { CallRead.NoAdapter },
        tests = { _, _ -> CallRead.NoAdapter },
        now = { now },
        { TimeZone.UTC },
        ownCar = { garage.garage.value?.ownCar },
        clearing = NoCodeClears,
        history = NoDriveHistory,
        ownCars = NoOwnCars,
        checkup = checkup(),
    )

    private fun log(vararg arguments: Pair<String, String>) = ModelEvent.ToolCall("log_service", mapOf(*arguments))

    private suspend fun savedLog(id: CarId) = GarageStore(file, setAside = {}).load().garage.car(id)!!.maintenance

    @Test
    fun aConfirmedServiceIsSavedOnTheSelectedCarOnly() = runTest {
        garage.update { it.add(civic, "Civic").add(moose, "Moose") }
        val result = tools.run(log("item" to "oil_change", "done_on" to "2026-09-01", "mileage_miles" to "61500", "confirmed" to "true"), KnownIssues(NoKnowledge)).told
        assertEquals("Saved to the maintenance log: oil change on 2026-09-01, at 61500 miles.", result)
        val entry = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse("2026-09-01")), Miles(61_500), EntrySource.Call)
        assertEquals(listOf(entry), savedLog(moose).entries)
        assertEquals(emptyList(), savedLog(civic).entries)
    }

    @Test
    fun aSkippedItemIsSavedWithWhenTheUserSkippedIt() = runTest {
        garage.update { it.add(moose, "Moose") }
        tools.run(log("item" to "brake_pads", "not_known" to "true"), KnownIssues(NoKnowledge)).told
        assertEquals(mapOf(ServiceItem.BrakePads to now), savedLog(moose).notKnown)
    }

    @Test
    fun withAnotherCarPickedNoServiceIsSavedOnTheCarItReturnsTo() = runTest {
        garage.update { it.add(moose, "Moose").selectAnotherCar() }
        tools.run(log("item" to "oil_change", "months_ago" to "2", "confirmed" to "true"), KnownIssues(NoKnowledge))
        assertEquals(emptyList(), savedLog(moose).entries)
    }

    @Test
    fun withNoCarInTheGarageNothingIsSavedAndOttoIsTold() = runTest {
        val result = tools.run(log("item" to "oil_change", "months_ago" to "2", "confirmed" to "true"), KnownIssues(NoKnowledge)).told
        assertEquals("Not saved: the user has no car in the garage yet. Save the car's details first.", result)
        assertEquals(emptyList(), GarageStore(file, setAside = {}).load().garage.cars)
    }
}
