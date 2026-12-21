package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.LivePid
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class DriveHistoryPageTest {
    private val book = DriveBook(MemoryDriveFiles())
    private val daily = CarId("daily")

    private suspend fun drove(started: String, vararg readings: LivePid) {
        val at = Instant.parse(started)
        book.save(RecordedDrive(daily, at, at + 20.minutes, readings.associateWith { listOf(DriveSample(0, 1.0)) }, emptyList()))
    }

    private fun TestScope.page(picked: LocalDate? = null) = DriveHistoryPage(book, daily, { TimeZone.UTC }, backgroundScope, picked).also { runCurrent() }

    private fun DriveHistoryPage.shown() = assertIs<DriveHistory.Shown>(state.value)

    @Test
    fun aCarWithNoDrivesSaysSo() = runTest {
        assertEquals(DriveHistory.NoDrives, page().state.value)
    }

    @Test
    fun thePageOpensOnTheLatestDayWithItsFirstReading() = runTest {
        drove("2026-12-16T08:00:00Z", LivePid.VehicleSpeed)
        drove("2026-12-17T08:00:00Z", LivePid.CoolantTemperature, LivePid.VehicleSpeed)
        val shown = page().shown()
        assertEquals(setOf(LocalDate(2026, 12, 16), LocalDate(2026, 12, 17)), shown.days)
        assertEquals(LocalDate(2026, 12, 17), shown.day.date)
        assertEquals(LivePid.CoolantTemperature, shown.reading)
    }

    @Test
    fun pickingADayKeepsTheReadingWhenThatDayHasIt() = runTest {
        drove("2026-12-15T08:00:00Z", LivePid.VehicleSpeed)
        drove("2026-12-16T08:00:00Z", LivePid.CoolantTemperature, LivePid.VehicleSpeed)
        drove("2026-12-17T08:00:00Z", LivePid.CoolantTemperature, LivePid.VehicleSpeed)
        val page = page()
        page.pick(LivePid.VehicleSpeed)
        page.pick(LocalDate(2026, 12, 16))
        runCurrent()
        assertEquals(LocalDate(2026, 12, 16), page.shown().day.date)
        assertEquals(LivePid.VehicleSpeed, page.shown().reading)
        page.pick(LivePid.CoolantTemperature)
        page.pick(LocalDate(2026, 12, 15))
        runCurrent()
        assertEquals(LivePid.VehicleSpeed, page.shown().reading)
    }

    @Test
    fun aPageReopenedOnAPickedDayShowsThatDay() = runTest {
        drove("2026-12-16T08:00:00Z", LivePid.VehicleSpeed)
        drove("2026-12-17T08:00:00Z", LivePid.VehicleSpeed)
        assertEquals(LocalDate(2026, 12, 16), page(picked = LocalDate(2026, 12, 16)).shown().day.date)
    }

    @Test
    fun aPickedDayThatNoLongerHasDrivesOpensOnTheLatestDay() = runTest {
        drove("2026-12-17T08:00:00Z", LivePid.VehicleSpeed)
        assertEquals(LocalDate(2026, 12, 17), page(picked = LocalDate(2026, 12, 10)).shown().day.date)
    }

    @Test
    fun aDayWithNoDrivesCannotBePicked() = runTest {
        drove("2026-12-17T08:00:00Z", LivePid.VehicleSpeed)
        val page = page()
        page.pick(LocalDate(2026, 12, 16))
        runCurrent()
        assertEquals(LocalDate(2026, 12, 17), page.shown().day.date)
    }
}
