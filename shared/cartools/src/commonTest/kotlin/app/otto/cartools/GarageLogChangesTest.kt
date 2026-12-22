package app.otto.cartools

import app.otto.garage.GarageStore
import app.otto.garage.SavedGarage
import app.otto.garage.TextFile
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceIntervals
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.voice.CarSnapshot
import app.otto.voice.LogChange
import app.otto.voice.Logged
import app.otto.voice.NumberedEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class GarageLogChangesTest {
    private val now = Instant.parse("2026-12-13T10:00:00Z")
    private val moose = CarId("moose")
    private val civic = CarId("civic")
    private val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse("2026-09-01")), Miles(61_500), EntrySource.Call)
    private val tires = ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.On(LocalDate.parse("2026-11-20")), null, EntrySource.App)
    private val file = object : TextFile {
        var text: String? = null

        override suspend fun read() = text

        override suspend fun write(text: String) {
            this.text = text
        }
    }
    private val garage = SavedGarage(GarageStore(file, setAside = {}))
    private val book = GarageMaintenanceBook(garage, now = { now }, zone = { TimeZone.UTC })

    private suspend fun savedLog(id: CarId) = GarageStore(file, setAside = {}).load().garage.car(id)!!.maintenance.entries

    private suspend fun twoLogged() {
        garage.update { it.add(civic, "Civic").add(moose, "Moose") }
        book.log(oil)
        book.log(tires)
    }

    @Test
    fun theCallSeesTheLogInTheOrderItWasSavedSoANumberNamesOnePlace() = runTest {
        twoLogged()
        val car = carSnapshot(garage.load(), now, Units.UsCustomary) as CarSnapshot.NotScanned
        assertEquals(listOf(NumberedEntry(0, oil), NumberedEntry(1, tires)), NumberedEntry.all(car.setup.log))
    }

    @Test
    fun anEditAndADeleteChangeOnlyTheirEntryOnTheOwnCar() = runTest {
        twoLogged()
        val corrected = tires.copy(mileage = Miles(63_000))
        assertEquals(LogChange.Saved, book.edit(NumberedEntry(1, tires), corrected))
        assertEquals(LogChange.Saved, book.delete(NumberedEntry(0, oil)))
        assertEquals(listOf(corrected), savedLog(moose))
        assertEquals(emptyList(), savedLog(civic))
    }

    @Test
    fun aServiceToldOnACallMovesTheOdometerAndACorrectionFollows() = runTest {
        garage.update { it.add(moose, "Moose") }
        val today = oil.copy(done = DoneWhen.On(LocalDate.parse("2026-12-13")))
        book.log(today)
        assertEquals(Miles(61_500), garage.load().car(moose)!!.odometers.current?.miles)
        book.edit(NumberedEntry(0, today), today.copy(mileage = Miles(61_300)))
        assertEquals(Miles(61_300), garage.load().car(moose)!!.odometers.current?.miles)
    }

    @Test
    fun aTargetThatNoLongerHoldsItsEntryChangesNothing() = runTest {
        twoLogged()
        assertEquals(LogChange.Moved, book.delete(NumberedEntry(0, tires)))
        assertEquals(LogChange.Moved, book.edit(NumberedEntry(2, oil), oil.copy(mileage = null)))
        assertEquals(listOf(oil, tires), savedLog(moose))
    }

    @Test
    fun aSetIntervalIsWhatTheIntervalsScreenAndTheNextCallReadOnTheOwnCarOnly() = runTest {
        twoLogged()
        val every7500 = ServiceInterval.of(Miles(7_500), 6)!!
        assertEquals(Logged.Saved, book.setInterval(ServiceItem.OilChange, every7500))
        val saved = GarageStore(file, setAside = {}).load().garage
        assertEquals(every7500, saved.car(moose)!!.maintenance.interval(ServiceItem.OilChange))
        assertEquals(ServiceIntervals.of(ServiceItem.OilChange), saved.car(civic)!!.maintenance.interval(ServiceItem.OilChange))
        val car = carSnapshot(garage.load(), now, Units.UsCustomary) as CarSnapshot.NotScanned
        assertEquals(ServiceItem.entries.associateWith { if (it == ServiceItem.OilChange) every7500 else ServiceIntervals.of(it) }, car.setup.intervals)
    }

    @Test
    fun withNoCarNothingChanges() = runTest {
        assertEquals(Logged.NoCar, book.setInterval(ServiceItem.OilChange, ServiceIntervals.of(ServiceItem.OilChange)))
        assertEquals(LogChange.NoCar, book.delete(NumberedEntry(0, oil)))
        assertEquals(LogChange.NoCar, book.edit(NumberedEntry(0, oil), tires))
    }
}
