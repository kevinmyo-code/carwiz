package app.otto.cartools

import app.otto.garage.CodeSet
import app.otto.garage.DriveBook
import app.otto.garage.DriveFiles
import app.otto.garage.DriveSample
import app.otto.garage.RecordedDrive
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import app.otto.voice.CodeSetOn
import app.otto.voice.DrivenDay
import app.otto.voice.GaugeMeaning
import app.otto.voice.ReadingSpread
import app.otto.voice.RecordedDrives
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class GarageDriveHistoryTest {
    private val jeep = CarId("jeep")
    private val files = DriveTexts()
    private val drives = DriveBook(files)
    private var ownCar: CarId? = jeep
    private val history = GarageDriveHistory(drives, { ownCar }, { Units.UsCustomary }, { Instant.parse("2026-12-20T15:00:00Z") }, { TimeZone.UTC })
    private val p1281At = Instant.parse("2026-12-19T08:14:00Z")

    private fun drive(started: String, minutes: Int, readings: Map<LivePid, List<Double>>, codesSet: List<CodeSet> = emptyList()) = RecordedDrive(
        jeep,
        Instant.parse(started),
        Instant.parse(started) + minutes.minutes,
        readings.mapValues { (_, values) -> values.mapIndexed { index, value -> DriveSample(index * 10, value) } },
        codesSet,
    )

    private fun fahrenheit(celsius: Double) = celsius * 9 / 5 + 32

    private fun assertSpread(expected: ReadingSpread, actual: ReadingSpread) {
        assertEquals(expected.copy(low = 0.0, average = 0.0, high = 0.0), actual.copy(low = 0.0, average = 0.0, high = 0.0))
        assertEquals(expected.low, actual.low, 1e-9)
        assertEquals(expected.average, actual.average, 1e-9)
        assertEquals(expected.high, actual.high, 1e-9)
    }

    @Test
    fun eachDrivenDayGivesItsDrivesTimeCodesAndTheSpreadOfEachReadingInThePhonesUnitsNewestFirst() = runTest {
        drives.save(
            drive(
                "2026-12-19T08:00:00Z",
                20,
                mapOf(LivePid.CoolantTemperature to listOf(5.0, 40.0, 66.0), LivePid.LongTermFuelTrimBank1 to listOf(2.0, 6.0)),
                listOf(CodeSet(DtcCode.parse("P1281")!!, p1281At)),
            ),
        )
        drives.save(drive("2026-12-19T17:00:00Z", 14, mapOf(LivePid.CoolantTemperature to listOf(30.0, 60.0))))
        drives.save(drive("2026-12-17T09:00:00Z", 12, mapOf(LivePid.ControlModuleVoltage to listOf(12.5, 14.1))))
        drives.save(drive("2026-12-10T09:00:00Z", 30, mapOf(LivePid.CoolantTemperature to listOf(90.0))))

        val read = assertIs<RecordedDrives.Recorded>(history.lastDays(7))

        assertEquals(7, read.days)
        assertEquals(0, read.unreadable)
        assertEquals(listOf(LocalDate(2026, 12, 19), LocalDate(2026, 12, 17)), read.driven.map(DrivenDay::date))
        val yesterday = read.driven.first()
        assertEquals(2, yesterday.drives)
        assertEquals(34.minutes, yesterday.driven)
        assertEquals(listOf(CodeSetOn("P1281", p1281At)), yesterday.codesSet)
        assertEquals(2, yesterday.readings.size)
        assertSpread(ReadingSpread("long term fuel trim bank 1", "%", 1, 2.0, 4.0, 6.0, signed = true, averageMeans = GaugeMeaning.Normal), yesterday.readings[0])
        assertSpread(ReadingSpread("coolant temperature", "°F", 0, fahrenheit(5.0), fahrenheit(40.2), fahrenheit(66.0)), yesterday.readings[1])
        assertSpread(ReadingSpread("control module voltage", "V", 2, 12.5, 13.3, 14.1), read.driven[1].readings.single())
    }

    @Test
    fun theAverageOfEachFuelTrimSaysWhichWayTheEngineLeans() = runTest {
        val trims = mapOf(LivePid.LongTermFuelTrimBank1 to listOf(8.0, 10.0), LivePid.LongTermFuelTrimBank2 to listOf(-14.0, -12.0), LivePid.ControlModuleVoltage to listOf(14.0))
        drives.save(drive("2026-12-19T08:00:00Z", 20, trims))
        val readings = assertIs<RecordedDrives.Recorded>(history.lastDays(7)).driven.single().readings
        assertEquals(
            mapOf(
                "long term fuel trim bank 1" to GaugeMeaning.NormalOnTheLeanSide,
                "long term fuel trim bank 2" to GaugeMeaning.CuttingFuel,
                "control module voltage" to null,
            ),
            readings.associate { it.name to it.averageMeans },
        )
    }

    @Test
    fun noDriveInTheDaysAskedIsNoneRecorded() = runTest {
        drives.save(drive("2026-12-10T09:00:00Z", 30, mapOf(LivePid.CoolantTemperature to listOf(90.0))))
        assertEquals(RecordedDrives.NoneRecorded(3), history.lastDays(3))
    }

    @Test
    fun driveFilesThatCannotBeReadAreCountedNeverDropped() = runTest {
        drives.save(drive("2026-12-19T08:00:00Z", 20, mapOf(LivePid.CoolantTemperature to listOf(80.0))))
        files.breakAll()
        assertEquals(RecordedDrives.NoneReadable(7, unreadable = 1), history.lastDays(7))

        drives.save(drive("2026-12-18T08:00:00Z", 20, mapOf(LivePid.CoolantTemperature to listOf(80.0))))
        val read = assertIs<RecordedDrives.Recorded>(history.lastDays(7))
        assertEquals(1, read.unreadable)
        assertEquals(listOf(LocalDate(2026, 12, 18)), read.driven.map(DrivenDay::date))
    }

    @Test
    fun anotherCarsDrivesAreNotTheUsersHistory() = runTest {
        drives.save(drive("2026-12-19T08:00:00Z", 20, mapOf(LivePid.CoolantTemperature to listOf(80.0))).copy(car = CarId("friend")))
        assertEquals(RecordedDrives.NoneRecorded(7), history.lastDays(7))
    }

    @Test
    fun withNoCarInTheAppThereIsNoHistory() = runTest {
        ownCar = null
        assertEquals(RecordedDrives.NoCar, history.lastDays(7))
    }
}

private class DriveTexts : DriveFiles {
    private val texts = mutableMapOf<String, String>()

    fun breakAll() = texts.keys.forEach { texts[it] = "{" }

    override suspend fun names(): List<String> = texts.keys.toList()

    override suspend fun read(name: String): String? = texts[name]

    override suspend fun write(name: String, text: String) {
        texts[name] = text
    }

    override suspend fun delete(name: String) {
        texts.remove(name)
    }
}
