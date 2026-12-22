package app.otto.car

import app.otto.cartools.GarageCarTools
import app.otto.cartools.GarageDetailsBook
import app.otto.cartools.carSnapshot
import app.otto.model.CarId
import app.otto.voice.NoAdapterSetup
import app.otto.voice.NoCodeClears
import app.otto.voice.NoDriveHistory
import app.otto.voice.NoMaintenance
import app.otto.voice.NoPortLocations
import app.otto.voice.AdapterSeen
import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.garage.GarageStore
import app.otto.garage.SavedGarage
import app.otto.garage.TextFile
import app.otto.garage.VinDecode
import app.otto.garage.criticalGaps
import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.Units
import app.otto.model.Vin
import app.otto.voice.CallCarTools
import app.otto.voice.CarSnapshot
import app.otto.voice.ModelEvent
import app.otto.voice.demo.NoOwnCars
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import app.otto.voice.KnownIssues
import app.otto.voice.NoKnowledge
import app.otto.voicetest.checkup
import kotlinx.datetime.TimeZone

class GarageDetailsBookTest {
    private val now = Instant.parse("2026-12-12T10:00:00Z")
    private val moose = CarId("moose")
    private val first = CarId("first")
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
        GarageDetailsBook(garage, now = { now }, newCarId = { first }),
        NoMaintenance,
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

    private fun save(vararg arguments: Pair<String, String>) = ModelEvent.ToolCall("save_car_details", mapOf(*arguments))

    private suspend fun savedCar(id: CarId) = GarageStore(file, setAside = {}).load().garage.car(id)!!

    @Test
    fun detailsOttoHearsAreSavedOnTheSelectedCarAndConfirmed() = runTest {
        garage.update { it.add(moose, "Moose") }
        val result = tools.run(save("make" to "Subaru", "model" to "Outback", "fuel" to "Gasoline", "odometer_miles" to "88000"), KnownIssues(NoKnowledge)).told
        assertEquals("Saved make Subaru, model Outback, fuel Gasoline, odometer 88000 miles.", result)
        assertEquals(CarDetails("Subaru", "Outback", null, null, Fuel.Gasoline), savedCar(moose).told)
        assertEquals(OdometerReading(Miles(88_000), now, OdometerSource.Told), savedCar(moose).odometers.told)
    }

    @Test
    fun ottoSeesASavedDetailAsKnownAsSoonAsTheSaveReturns() = runTest {
        tools.run(save("make" to "Subaru", "model" to "Outback", "not_known" to "engine"), KnownIssues(NoKnowledge)).told
        val setup = assertIs<CarSnapshot.NotScanned>(tools.car()).setup
        assertEquals(CarDetails("Subaru", "Outback", null, null, null), setup.details)
        assertEquals(listOf(CriticalDetail.Odometer), setup.gaps.map { it.detail })
        assertEquals(listOf(CriticalDetail.Year, CriticalDetail.Fuel), setup.readFirst)
        assertEquals(listOf(CriticalDetail.Engine), setup.notKnown)
    }

    @Test
    fun onAFirstInstallTheFirstAnswerAddsTheFirstCar() = runTest {
        val result = tools.run(save("make" to "Subaru", "model" to "Outback"), KnownIssues(NoKnowledge)).told
        assertEquals("Added the user's first car to the garage. Saved make Subaru, model Outback.", result)
        assertEquals("Subaru Outback", savedCar(first).name)
        assertEquals(first, garage.garage.value?.ownCar)
        assertEquals("Saved year 2016.", tools.run(save("year" to "2016"), KnownIssues(NoKnowledge)).told)
        assertEquals(CarDetails("Subaru", "Outback", 2016, null, null), savedCar(first).told)
    }

    @Test
    fun withAnotherCarPickedDetailsAreSavedOnNoGarageCarAndOttoIsTold() = runTest {
        garage.update { it.add(moose, "Moose").selectAnotherCar() }
        val before = file.text
        val result = tools.run(save("make" to "Subaru", "odometer_miles" to "88000"), KnownIssues(NoKnowledge)).told
        assertEquals(CallCarTools.NOT_SAVED, result)
        assertEquals(before, file.text)
    }

    @Test
    fun anOdometerFarBelowTheSelectedCarsLastReadingIsNotSaved() = runTest {
        garage.update { it.add(moose, "Moose") }
        tools.run(save("odometer_miles" to "88000"), KnownIssues(NoKnowledge)).told
        val result = tools.run(save("odometer_miles" to "8800"), KnownIssues(NoKnowledge)).told
        assertTrue(result.startsWith("Nothing was saved. The odometer was not saved: 8800 miles is far below the last reading, 88000 miles"), result)
        assertEquals(OdometerReading(Miles(88_000), now, OdometerSource.Told), savedCar(moose).odometers.told)
    }

    @Test
    fun inAConflictATellingIsCheckedAgainstTheCarsReading() = runTest {
        val fromCar = OdometerReading(Miles(30_000), now - 2.days, OdometerSource.Car)
        val told = OdometerReading(Miles(80_000), now - 1.days, OdometerSource.Told)
        garage.update { it.add(moose, "Moose").readOdometer(moose, fromCar).readOdometer(moose, told) }
        assertEquals("Saved odometer 30500 miles.", tools.run(save("odometer_miles" to "30500"), KnownIssues(NoKnowledge)).told)
        assertEquals(Miles(30_500), savedCar(moose).odometers.told?.miles)
    }

    @Test
    fun aDetailTheUserDoesNotKnowIsMarkedAndNoLongerAskedFor() = runTest {
        garage.update { it.add(moose, "Moose") }
        tools.run(save("not_known" to "engine"), KnownIssues(NoKnowledge)).told
        assertEquals(mapOf(CriticalDetail.Engine to now), savedCar(moose).notKnown)
        assertTrue(savedCar(moose).criticalGaps(now).none { it.detail == CriticalDetail.Engine })
    }

    @Test
    fun aCorrectionToADetailFromTheVinChangesTheCar() = runTest {
        val decoded = CarDetails("SUBARU", "Outback", 2016, null, Fuel.Gasoline)
        val vin = Vin.parse("4S4BSANC0G3000001")!!
        garage.update { it.add(moose, "Moose", vin).decoded(moose, vin, VinDecode.Decoded(decoded, emptySet())) }
        assertEquals("Saved year 2017.", tools.run(save("year" to "2017"), KnownIssues(NoKnowledge)).told)
        assertEquals(2017, savedCar(moose).details.year)
    }
}
