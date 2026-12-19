package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class DriveTrendTest {
    private val book = DriveBook(MemoryDriveFiles())
    private val daily = CarId("daily")
    private val lean = DtcCode.parse("P0171")!!
    private val today = LocalDate(2026, 12, 19)
    private val trim = LivePid.LongTermFuelTrimBank1

    private fun car(vararg scans: Scan) = SavedCar(daily, "Daily", null, scans.toList())

    private fun seen(at: String, vararg codes: String) = Scan(Instant.parse(at), carScan(stored = codes(*codes)))

    private fun drive(started: String, vararg values: Double, pid: LivePid = trim, codes: List<CodeSet> = emptyList()): RecordedDrive {
        val at = Instant.parse(started)
        return RecordedDrive(daily, at, at + 20.minutes, mapOf(pid to values.mapIndexed { index, value -> DriveSample(index * 10, value) }), codes)
    }

    private suspend fun trend(car: SavedCar = car()) = book.trend(car, lean, trim, today, TimeZone.UTC)

    @Test
    fun eachDayWithDrivesIsOnePointAtTheAverageOfItsSamples() = runTest {
        book.save(drive("2026-12-09T08:00:00Z", 2.0, 4.0))
        book.save(drive("2026-12-19T08:00:00Z", 8.0))
        book.save(drive("2026-12-19T17:00:00Z", 11.0, 11.0))
        val shown = trend()!!
        assertEquals(LocalDate(2026, 11, 29), shown.from)
        assertEquals(listOf(ChartPoint(0.5, 0.15), ChartPoint(1.0, 0.85)), shown.line)
    }

    @Test
    fun drivesBeforeTheThreeWeeksAreLeftOut() = runTest {
        book.save(drive("2026-11-28T23:00:00Z", 2.0))
        book.save(drive("2026-12-19T08:00:00Z", 8.0))
        assertNull(trend())
    }

    @Test
    fun aDayWithDrivesButNotThisReadingDoesNotCount() = runTest {
        book.save(drive("2026-12-09T08:00:00Z", 90.0, pid = LivePid.CoolantTemperature))
        book.save(drive("2026-12-19T08:00:00Z", 8.0))
        assertNull(trend())
    }

    @Test
    fun theMarkerSitsOnTheDayADriveRecordedTheCodeSetting() = runTest {
        book.save(drive("2026-12-09T08:00:00Z", 2.0, codes = listOf(CodeSet(lean, Instant.parse("2026-12-09T08:10:00Z")))))
        book.save(drive("2026-12-19T08:00:00Z", 8.0))
        assertEquals(0.5, trend(car(seen("2026-12-01T08:00:00Z", "P0171")))!!.codeSet)
    }

    @Test
    fun withNoDriveRecordingItTheMarkerSitsOnTheFirstScanThatSawTheCode() = runTest {
        book.save(drive("2026-12-09T08:00:00Z", 2.0, codes = listOf(CodeSet(DtcCode.parse("P0420")!!, Instant.parse("2026-12-09T08:10:00Z")))))
        book.save(drive("2026-12-19T08:00:00Z", 8.0))
        val scans = car(seen("2026-11-30T08:00:00Z"), seen("2026-12-03T08:00:00Z", "P0171"), seen("2026-12-05T08:00:00Z", "P0171"))
        assertEquals(0.2, trend(scans)!!.codeSet)
    }

    @Test
    fun aCodeFirstSeenBeforeTheThreeWeeksOrNeverHasNoMarker() = runTest {
        book.save(drive("2026-12-09T08:00:00Z", 2.0))
        book.save(drive("2026-12-19T08:00:00Z", 8.0))
        assertNull(trend(car(seen("2026-11-01T08:00:00Z", "P0171")))!!.codeSet)
        assertNull(trend(car(seen("2026-12-10T08:00:00Z", "P0420")))!!.codeSet)
    }
}
