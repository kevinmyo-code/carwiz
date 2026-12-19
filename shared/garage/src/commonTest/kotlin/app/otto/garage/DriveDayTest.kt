package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class DriveDayTest {
    private val book = DriveBook(MemoryDriveFiles())
    private val daily = CarId("daily")
    private val berlin = TimeZone.of("Europe/Berlin")

    private fun drive(started: String, readings: Map<LivePid, List<DriveSample>> = mapOf(LivePid.VehicleSpeed to listOf(DriveSample(0, 30.0))), codes: List<CodeSet> = emptyList()): RecordedDrive {
        val at = Instant.parse(started)
        return RecordedDrive(daily, at, at + 20.minutes, readings, codes)
    }

    @Test
    fun theDaysWithDrivesFollowThePhonesTimeZone() = runTest {
        book.save(drive("2026-12-16T23:30:00Z"))
        book.save(drive("2026-12-17T07:58:00Z"))
        assertEquals(setOf(LocalDate(2026, 12, 17)), book.daysWithDrives(daily, berlin))
        assertEquals(setOf(LocalDate(2026, 12, 16), LocalDate(2026, 12, 17)), book.daysWithDrives(daily, TimeZone.UTC))
    }

    @Test
    fun aDayHoldsTheDrivesThatStartedOnItInOrder() = runTest {
        book.save(drive("2026-12-17T16:45:00Z"))
        book.save(drive("2026-12-16T23:30:00Z"))
        book.save(drive("2026-12-17T07:58:00Z"))
        book.save(drive("2026-12-17T23:30:00Z"))
        val day = book.day(daily, LocalDate(2026, 12, 17), berlin)
        assertEquals(listOf("2026-12-16T23:30:00Z", "2026-12-17T07:58:00Z", "2026-12-17T16:45:00Z").map(Instant::parse), day.drives.map(RecordedDrive::started))
    }

    @Test
    fun aDayShowsOnlyTheReadingsItHasInTheSameOrderEveryDay() {
        val day = DriveDay(
            LocalDate(2026, 12, 17),
            listOf(
                drive("2026-12-17T07:58:00Z", mapOf(LivePid.VehicleSpeed to listOf(DriveSample(0, 30.0)), LivePid.CoolantTemperature to emptyList())),
                drive("2026-12-17T12:10:00Z", mapOf(LivePid.LongTermFuelTrimBank1 to listOf(DriveSample(0, 3.1)))),
            ),
            unreadable = 0,
        )
        assertEquals(listOf(LivePid.LongTermFuelTrimBank1, LivePid.VehicleSpeed), day.readings)
    }

    @Test
    fun theAverageSpansEverySampleOfTheDay() {
        val day = DriveDay(
            LocalDate(2026, 12, 17),
            listOf(
                drive("2026-12-17T07:58:00Z", mapOf(LivePid.CoolantTemperature to listOf(DriveSample(0, 80.0), DriveSample(10, 90.0)))),
                drive("2026-12-17T12:10:00Z", mapOf(LivePid.CoolantTemperature to listOf(DriveSample(0, 100.0)))),
            ),
            unreadable = 0,
        )
        assertEquals(90.0, day.average(LivePid.CoolantTemperature))
        assertEquals(null, day.average(LivePid.VehicleSpeed))
    }

    @Test
    fun distanceAddsUpTheSpeedOverTime() {
        val steady = (0..360).map { DriveSample(it * 10, 60.0) }
        assertEquals(60.0, drive("2026-12-17T07:58:00Z", mapOf(LivePid.VehicleSpeed to steady)).kilometres, 0.001)
    }

    @Test
    fun distanceSkipsAGapWhenTheCarDidNotAnswer() {
        val speeds = listOf(DriveSample(0, 36.0), DriveSample(10, 36.0), DriveSample(610, 36.0), DriveSample(620, 36.0))
        assertEquals(0.2, drive("2026-12-17T07:58:00Z", mapOf(LivePid.VehicleSpeed to speeds)).kilometres, 0.001)
    }

    @Test
    fun aDriveWithNoSpeedHasNoDistance() {
        assertEquals(0.0, drive("2026-12-17T07:58:00Z", mapOf(LivePid.CoolantTemperature to listOf(DriveSample(0, 80.0)))).kilometres)
    }

    @Test
    fun theChartGivesEachDriveItsShareOfTheWidthWithAGapBetween() {
        val p0171 = CodeSet(checkNotNull(DtcCode.parse("P0171")), Instant.parse("2026-12-17T12:15:00Z"))
        val day = DriveDay(
            LocalDate(2026, 12, 17),
            listOf(
                drive("2026-12-17T08:00:00Z", mapOf(LivePid.LongTermFuelTrimBank1 to listOf(DriveSample(0, -2.0), DriveSample(1200, 8.0)))),
                drive("2026-12-17T12:00:00Z", mapOf(LivePid.LongTermFuelTrimBank1 to listOf(DriveSample(600, 3.0))), listOf(p0171)),
            ),
            unreadable = 0,
        )
        val chart = DriveChart(day, LivePid.LongTermFuelTrimBank1)
        assertEquals(listOf(listOf(ChartPoint(0.0, 0.0), ChartPoint(0.48, 1.0)), listOf(ChartPoint(0.76, 0.5))), chart.lines.map { line -> line.map { ChartPoint(it.x.rounded(), it.y.rounded()) } })
        assertEquals(listOf(0.88), chart.marks.map { it.x.rounded() })
        assertEquals(listOf("08:00", "12:00", "12:20").map { Instant.parse("2026-12-17T$it:00Z") }, chart.ticks)
    }

    @Test
    fun aSmallSwingIsDrawnSmallNotStretchedToTheFullHeight() {
        val day = DriveDay(LocalDate(2026, 12, 17), listOf(drive("2026-12-17T08:10:00Z", mapOf(LivePid.ControlModuleVoltage to listOf(DriveSample(0, 14.0), DriveSample(10, 14.2))))), 0)
        assertEquals(listOf(0.4, 0.6), DriveChart(day, LivePid.ControlModuleVoltage).lines.single().map { it.y.rounded() })
    }

    private fun Double.rounded(): Double = kotlin.math.round(this * 10_000) / 10_000

    @Test
    fun aFlatReadingSitsInTheMiddleOfTheChart() {
        val day = DriveDay(LocalDate(2026, 12, 17), listOf(drive("2026-12-17T08:10:00Z", mapOf(LivePid.CoolantTemperature to listOf(DriveSample(0, 90.0), DriveSample(10, 90.0))))), 0)
        assertEquals(listOf(0.5, 0.5), DriveChart(day, LivePid.CoolantTemperature).lines.single().map(ChartPoint::y))
    }
}
