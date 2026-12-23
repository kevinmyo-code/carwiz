package app.otto.cartools

import app.otto.garage.Garage
import app.otto.garage.Scan
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.obd.CarScan
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Readiness
import app.otto.obd.Reading
import app.otto.voice.CarSnapshot
import app.otto.voice.SmogMonitors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class SmogMonitorsTest {
    private val now = Instant.parse("2026-12-20T09:00:00Z")
    private val gti = CarId("gti")

    private fun scan(readiness: Reading<Readiness>) = CarScan(Reading.NotRead.NoData, Reading.Read(emptyList()), Reading.Read(emptyList()), Reading.Read(emptyList()), readiness, null)

    private fun monitorsAfter(vararg readings: Reading<Readiness>): SmogMonitors? {
        val scans = readings.mapIndexed { at, readiness -> Scan(now - (readings.size - at).hours, scan(readiness)) }
        return (carSnapshot(Garage().add(gti, "GTI", scans = scans), now, Units.UsCustomary) as CarSnapshot.Scanned).monitors
    }

    private val twoWaiting = Reading.Read(
        Readiness(
            checkEngineLightOn = true,
            storedCodeCount = 0,
            monitors = mapOf(Monitor.Misfire to MonitorState.Complete, Monitor.Catalyst to MonitorState.Incomplete, Monitor.EvaporativeSystem to MonitorState.Incomplete),
        ),
    )

    @Test
    fun theLastScansMonitorsReachOttoWithTheNamesOfThoseNotComplete() {
        assertEquals(SmogMonitors(supported = 3, notComplete = listOf("catalyst", "evaporative system"), engineLightOn = true), monitorsAfter(twoWaiting))
    }

    @Test
    fun aLastScanThatDidNotReadThemGivesNoneEvenWhenAnEarlierOneDid() {
        assertNull(monitorsAfter(twoWaiting, Reading.NotRead.NoData))
    }
}
