package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class DriveHistoryToolTest {
    private val now = Instant.parse("2026-12-20T15:00:00Z")
    private val trim = ReadingSpread("long term fuel trim bank 1", "%", 1, low = -2.3, average = 4.0, high = 7.5, signed = true)
    private val coolant = ReadingSpread("coolant temperature", "°F", 0, low = 41.0, average = 118.4, high = 152.0)
    private val voltage = ReadingSpread("control module voltage", "V", 1, low = 12.14, average = 13.6, high = 14.2)
    private val yesterday = DrivenDay(
        LocalDate(2026, 12, 19),
        drives = 2,
        driven = 34.minutes,
        readings = listOf(trim, coolant, voltage),
        codesSet = listOf(CodeSetOn("P1281", Instant.parse("2026-12-19T08:14:00Z"))),
    )
    private val threeDaysAgo = DrivenDay(LocalDate(2026, 12, 17), drives = 1, driven = 12.minutes, readings = listOf(coolant.copy(low = 40.0, average = 120.0, high = 160.0)), codesSet = emptyList())

    private suspend fun answer(history: DriveHistoryBook, days: String? = null): String {
        val call = ModelEvent.ToolCall("read_drive_history", listOfNotNull(days?.let { "days" to it }).toMap())
        return OttoTool.answer(call, toolPorts(history = history), Units.UsCustomary, now, TimeZone.UTC).told
    }

    @Test
    fun recordedDaysAreSaidNewestFirstWithEachReadingsLowHighAndAverageAndTheCodesThatSet() = runTest {
        val said = answer(FakeDriveHistory(RecordedDrives.Recorded(7, listOf(yesterday, threeDaysAgo), unreadable = 0)))
        assertEquals(
            listOf(
                "Recorded drives of the user's car over the last 7 days, newest first. These are readings saved during past drives, not live data, and they need no adapter.",
                "- 2026-12-19, yesterday: 2 drives, 34 min. long term fuel trim bank 1 -2.3 to +7.5 %, average +4.0 %; " +
                    "coolant temperature 41 to 152 °F, average 118 °F; control module voltage 12.1 to 14.2 V, average 13.6 V. Codes set: P1281 at 08:14.",
                "- 2026-12-17, 3 days ago: 1 drive, 12 min. coolant temperature 40 to 160 °F, average 120 °F.",
                "Say what the readings mean for the user's question, such as whether the engine warmed up fully, and that they come from recorded drives.",
            ),
            said.lines(),
        )
    }

    @Test
    fun aReadingWhoseAverageWasJudgedSaysWhatItMeansBesideTheNumber() = runTest {
        val leaning = yesterday.copy(readings = listOf(trim.copy(average = 9.0, high = 12.5, averageMeans = GaugeMeaning.NormalOnTheLeanSide)))
        val said = answer(FakeDriveHistory(RecordedDrives.Recorded(7, listOf(leaning), unreadable = 0)))
        assertTrue("long term fuel trim bank 1 -2.3 to +12.5 %, average +9.0 % (normal, on the lean side)." in said, said)
    }

    @Test
    fun theDaysAskedForAreKeptBetweenOneAndThirtyAndAWeekWhenNotGiven() = runTest {
        val history = FakeDriveHistory(RecordedDrives.NoneRecorded(7))
        listOf(null, "3", "90", "0", "2.0").forEach { answer(history, it) }
        assertEquals(listOf(7, 3, 30, 1, 2), history.asked)
    }

    @Test
    fun daysThatAreNotANumberReadNothing() = runTest {
        val history = FakeDriveHistory(RecordedDrives.NoneRecorded(7))
        assertEquals("No history read: days must be a whole number from 1 to 30.", answer(history, "last week"))
        assertEquals(emptyList(), history.asked)
    }

    @Test
    fun noRecordedDriveIsSaidAsNoneRecordedNeverAsNormalReadings() = runTest {
        val said = answer(FakeDriveHistory(RecordedDrives.NoneRecorded(7)))
        assertTrue(said.startsWith("No drives of the user's car were recorded in the last 7 days."), said)
        assertTrue("only while the adapter is plugged in and linked to the phone" in said, said)
    }

    @Test
    fun driveFilesThatCannotBeReadAreSaidAndNeverTakenAsNoDrives() = runTest {
        val none = answer(FakeDriveHistory(RecordedDrives.NoneReadable(7, unreadable = 2)))
        assertTrue(none.startsWith("The app has 2 recorded drives from the last 7 days, but none could be read."), none)
        val some = answer(FakeDriveHistory(RecordedDrives.Recorded(7, listOf(yesterday), unreadable = 1)))
        assertTrue("1 more recorded drive could not be read, so this history is missing it." in some, some)
    }

    @Test
    fun onlyTheNewestWeekOfDrivenDaysIsListedAndTheRestAreCounted() = runTest {
        val days = (1..10).map { yesterday.copy(date = LocalDate(2026, 12, 20 - it), codesSet = emptyList()) }
        val said = answer(FakeDriveHistory(RecordedDrives.Recorded(30, days, unreadable = 0)), "30")
        assertEquals(7, said.lines().count { it.startsWith("- ") }, said)
        assertTrue("- 2026-12-13, 7 days ago:" in said && "2026-12-12" !in said, said)
        assertTrue("3 older days with drives are not listed." in said, said)
    }

    @Test
    fun aCallWithNoCarInTheAppHasNoHistory() = runTest {
        assertEquals(DriveHistoryReport.NO_CAR, answer(FakeDriveHistory(RecordedDrives.NoCar)))
    }

    @Test
    fun aCallWithNoAdapterGetsTheDriveHistoryOfTheUsersOwnCar() = runTest {
        val history = FakeDriveHistory(RecordedDrives.Recorded(7, listOf(yesterday), unreadable = 0))
        val garage = object : CarTools by FakeCarTools(snapshot = gtiWithACatalystCode, adapter = AdapterSeen.Before) {
            override suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer =
                OttoTool.answer(call, toolPorts(car = gtiWithACatalystCode, history = history), Units.UsCustomary, now, TimeZone.UTC)
        }
        val said = CallCarTools(garage, FakeGuestReads(GuestRead.Stopped(SetupStop.BluetoothOff)), { TimeZone.UTC }, now = { now })
            .run(ModelEvent.ToolCall("read_drive_history", mapOf("days" to "7")), KnownIssues(FakeVehicleKnowledge())).told
        assertTrue("- 2026-12-19, yesterday: 2 drives, 34 min." in said, said)
        assertEquals(listOf(7), history.asked)
    }
}
