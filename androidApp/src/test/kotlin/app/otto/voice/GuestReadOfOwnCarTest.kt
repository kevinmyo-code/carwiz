package app.otto.voice

import app.otto.cartools.BluetoothRequest
import app.otto.cartools.GarageAdapterSetup
import app.otto.cartools.GarageCarChoice
import app.otto.cartools.GarageCarTools
import app.otto.cartools.GarageDetailsBook
import app.otto.cartools.GarageGuestReads
import app.otto.cartools.carSnapshot
import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.garage.GarageStore
import app.otto.garage.GuidedStep
import app.otto.garage.NearbyAdapter
import app.otto.garage.Received
import app.otto.garage.SavedGarage
import app.otto.garage.Scan
import app.otto.garage.TextFile
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.model.Vin
import app.otto.obd.CarScan
import app.otto.obd.Reading
import app.otto.voice.demo.NoOwnCars
import app.otto.voicetest.checkup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class GuestReadOfOwnCarTest {
    private val now = Instant.parse("2026-12-15T10:00:00Z")
    private val accord = CarId("accord")
    private val civic = CarId("civic")
    private val civicVin = Vin.parse("19XFC2F59GE000002")!!
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val file = object : TextFile {
        var text: String? = null

        override suspend fun read() = text

        override suspend fun write(text: String) {
            this.text = text
        }
    }
    private val garage = SavedGarage(GarageStore(file, setAside = {}))
    private val civicScan = Scan(
        now,
        CarScan(Reading.Read(civicVin), Reading.Read(emptyList()), Reading.Read(emptyList()), Reading.Read(emptyList()), Reading.NotRead.NoData, odometer = null),
    )
    private val garageTools = GarageCarTools(
        { carSnapshot(garage.garage.value, now, Units.UsCustomary) },
        { AdapterSeen.Never },
        MutableStateFlow(CallLive.Off),
        GarageDetailsBook(garage, now = { now }, newCarId = { CarId("new") }),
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
    private val guestReads = GarageGuestReads(
        GarageAdapterSetup(BluetoothRequest(), PhoneKind.Android, { null }) { error("a guest read never connects the user's car") },
        { garage.garage.value },
        { Units.UsCustomary },
        { _, _ ->
            val filed = garage.edit { before -> (before.receive(civicScan, null) as Received.Saved).let { it.garage to it.car } }
            GuidedStep.OwnCar(obdLink, filed, emptyList())
        },
        {},
        {},
        { false },
        { false },
        { error("this test looks up no VIN") },
    )

    @Test
    fun aGuestReadOfAGarageCarsVinThenUseGarageCarPutsTheCallAndTheSaveOnThatCar() = runTest {
        garage.update { it.add(civic, "Civic", civicVin).add(accord, "Accord").selectAnotherCar() }
        val tools = CallCarTools(garageTools, guestReads, { TimeZone.UTC }, now = { now }, start = CallCar.Guest(GuestCar.NoDetails), choice = GarageCarChoice(garage))
        val issues = KnownIssues(NoKnowledge)
        tools.run(ModelEvent.ToolCall("connect_adapter", emptyMap()), issues)
        assertEquals("This call is about the user's own car again: Civic.", tools.run(ModelEvent.ToolCall("use_garage_car", emptyMap()), issues).told)
        tools.run(ModelEvent.ToolCall("save_car_details", mapOf("make" to "Honda")), issues)
        val saved = GarageStore(file, setAside = {}).load().garage
        assertEquals(CarDetails("Honda", null, null, null, null), saved.car(civic)!!.told)
        assertEquals(CarDetails.None, saved.car(accord)!!.told)
    }
}
