package app.otto.voice

import app.otto.ble.BluetoothRequest
import app.otto.garage.ActiveCode
import app.otto.garage.AdapterPlace
import app.otto.garage.Garage
import app.otto.garage.GuidedStep
import app.otto.garage.NearbyAdapter
import app.otto.garage.Scan
import app.otto.garage.ScanProblem
import app.otto.garage.VinDecode
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.model.Vin
import app.otto.obd.CarScan
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class GarageGuestReadsTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val pacifica = CarDetails("Chrysler", "Pacifica", 2019, null, null)
    private val p0300 = DtcCode.parse("P0300")!!
    private val reads = CarScan(
        Reading.Read(Vin.parse("2C4RC1BG0KR000001")!!),
        Reading.Read(listOf(p0300)),
        Reading.Read(emptyList()),
        Reading.Read(emptyList()),
        Reading.NotRead.NoData,
        odometer = null,
    )
    private val garage = Garage().add(CarId("accord"), "Accord")

    private suspend fun read(step: GuidedStep): GuestRead =
        GarageGuestReads(GarageAdapterSetup(BluetoothRequest()) { error("a guest read never connects the user's car") }, { garage }, Units.UsCustomary, { _, _ -> step }, {}, { AdapterPlace.NotInAGuestCar }).read()

    @Test
    fun aLookedScanBecomesTheGuestScanWithItsDecodedCar() = runTest {
        val scan = assertIs<GuestRead.Read>(read(GuidedStep.Looked(obdLink, Scan(Instant.parse("2026-12-14T15:00:00Z"), reads), VinDecode.Decoded(pacifica, emptySet())))).scan
        assertEquals(pacifica, scan.decoded)
        assertEquals(listOf("P0300"), scan.codes?.map { it.code })
        assertEquals(listOf("readiness monitors (the car's computer did not answer that request; it may not support it)"), scan.notRead)
    }

    @Test
    fun aGuestReadFiledOnAGarageCarNamesThatCar() = runTest {
        val step = GuidedStep.OwnCar(obdLink, CarId("accord"), listOf(ActiveCode(p0300, setOf(CodeKind.Stored))))
        assertEquals("Accord", assertIs<GuestRead.OwnCar>(read(step)).car)
    }

    @Test
    fun aGuestReadThatStopsGivesTheSameStopAsAConnect() = runTest {
        assertEquals(GuestRead.Stopped(SetupStop.CarSilent), read(GuidedStep.Stopped(ScanProblem.NoCar)))
    }
}
