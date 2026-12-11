package app.otto.car

import app.otto.garage.CarId
import app.otto.garage.Garage
import app.otto.garage.Scan
import app.otto.obd.Reading
import app.otto.ui.car
import app.otto.ui.codes
import app.otto.ui.reads
import app.otto.voice.CarCode
import app.otto.voice.CarSnapshot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class CarSnapshotsTest {
    private val at = Instant.parse("2026-12-11T08:00:00Z")

    @Test
    fun noGarageOrNoSelectedCarIsNoCar() {
        assertEquals(CarSnapshot.NoCar, carSnapshot(null))
        assertEquals(CarSnapshot.NoCar, carSnapshot(Garage(cars = listOf(car("GTI")))))
    }

    @Test
    fun aSelectedCarWithNoScanIsNotScanned() {
        assertEquals(CarSnapshot.NotScanned("GTI"), carSnapshot(Garage(cars = listOf(car("GTI")), selected = CarId("GTI"))))
    }

    @Test
    fun theLatestScanGivesEachActiveCodeWithItsMeaningAndWhatWasNotRead() {
        val older = Scan(at, reads(stored = codes("P0171")))
        val latest = Scan(at, reads(stored = codes("P0420"), pending = codes("P0420", "P1234"), permanent = Reading.NotRead.NoData))
        val gti = car("GTI").copy(scans = listOf(older, latest))
        assertEquals(
            CarSnapshot.Scanned(
                car = "GTI",
                at = at,
                codes = listOf(
                    CarCode("P0420", "Catalyst System Efficiency Below Threshold Bank 1"),
                    CarCode("P1234", "Meaning not known"),
                ),
                notRead = listOf("permanent codes"),
            ),
            carSnapshot(Garage(cars = listOf(gti), selected = gti.id)),
        )
    }

    @Test
    fun everyReadingThatFailedIsNamed() {
        val nothing = reads(stored = Reading.NotRead.TimedOut, pending = Reading.NotRead.TimedOut, permanent = Reading.NotRead.TimedOut)
            .copy(vin = Reading.NotRead.NoData, readiness = Reading.NotRead.Garbled)
        val gti = car("GTI").copy(scans = listOf(Scan(at, nothing)))
        val snapshot = carSnapshot(Garage(cars = listOf(gti), selected = gti.id)) as CarSnapshot.Scanned
        assertEquals(listOf("VIN", "stored codes", "pending codes", "permanent codes", "readiness monitors"), snapshot.notRead)
    }
}
