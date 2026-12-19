package app.otto.cartools

import app.otto.garage.Garage
import app.otto.garage.SavedCar
import app.otto.garage.Scan
import app.otto.garage.SelectedCar
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import app.otto.voice.CarSnapshot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant

class SavedFrameMeaningTest {
    private val readinessNotDone = DtcCode.parse("P1000")!!
    private val scannedAt = Instant.parse("2026-12-18T09:00:00Z")

    private fun savedFrameMeaning(make: String?): String? {
        val frame = FreezeFrame.Stored(readinessNotDone, mapOf(LivePid.EngineSpeed to Reading.Read(780.0)), OxygenSensorLayout.Unknown)
        val reads = CarScan(Reading.NotRead.NoData, Reading.Read(listOf(readinessNotDone)), Reading.Read(emptyList()), Reading.Read(emptyList()), Reading.NotRead.NoData, null, Reading.Read(frame))
        val car = SavedCar(CarId("truck"), "Truck", null, listOf(Scan(scannedAt, reads)), told = CarDetails.None.copy(make = make))
        val snapshot = carSnapshot(Garage(listOf(car), SelectedCar.Own(car.id)), scannedAt, Units.UsCustomary)
        return assertIs<CarSnapshot.Scanned>(snapshot).savedFrame?.frame?.meaning
    }

    @Test
    fun aFordsSavedFrameCarriesTheFordListedMeaning() {
        assertEquals("OBD System Readiness Test Not Complete (Ford maker code, from a public list)", savedFrameMeaning("Ford"))
    }

    @Test
    fun aCarWithNoMakeGivesTheMakerCodeNoMeaning() {
        assertNull(savedFrameMeaning(null))
    }
}
