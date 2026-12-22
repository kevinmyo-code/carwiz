package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import app.otto.obd.SinceClearedAsk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
internal class DriveRecordingTest : WatchedDriveTest() {
    private val civic = CarId("civic")
    override val wallClock: Instant = Instant.parse("2026-12-17T08:00:00Z")
    private val book = DriveBook(driveFiles)
    private val voltageSupported = arrayOf("0120" to "412000000001", "0140" to "414040000000", "0142" to "41423700")

    private suspend fun TestScope.drivingTheCivic(): CarWatch {
        garage.update { it.add(civic, "Civic") }
        val watch = watch()
        watch.scanning.read(obdLink, target = civic)
        runCurrent()
        return watch
    }

    private suspend fun drives() = book.drives(civic, Instant.DISTANT_PAST, Instant.DISTANT_FUTURE).drives

    @Test
    fun aDriveOfAGarageCarKeepsItsReadingsAndTheCodeSetOnTheWay() = runTest {
        carSays(movingAt60, *voltageSupported)
        val watch = drivingTheCivic()
        testScheduler.advanceTimeBy(3.minutes)
        carSays(misfireStored)
        testScheduler.advanceTimeBy(2.minutes)
        watch.disconnect()
        runCurrent()
        val drive = drives().single()
        assertEquals(setOf(LivePid.CoolantTemperature, LivePid.VehicleSpeed, LivePid.ControlModuleVoltage), drive.readings.keys)
        assertEquals(listOf(95.0), drive.readings.getValue(LivePid.CoolantTemperature).map { it.value }.distinct())
        assertEquals(listOf(14.08), drive.readings.getValue(LivePid.ControlModuleVoltage).map { it.value }.distinct())
        assertTrue(drive.readings.getValue(LivePid.VehicleSpeed).size >= 29)
        val set = drive.codesSet.single()
        assertEquals(DtcCode.parse("P0301"), set.code)
        assertTrue(set.at - drive.started in 3.minutes..4.minutes, "set ${set.at - drive.started} in")
    }

    @Test
    fun aCodeTheCarHadWhenTheDriveBeganIsNotACodeSet() = runTest {
        carSays(misfireStored)
        val watch = drivingTheCivic()
        testScheduler.advanceTimeBy(3.minutes)
        watch.disconnect()
        runCurrent()
        assertEquals(emptyList(), drives().single().codesSet)
    }

    @Test
    fun aLongDriveIsSavedEveryTwoMinutesIntoOneFile() = runTest {
        drivingTheCivic()
        testScheduler.advanceTimeBy(2.minutes + 5.seconds)
        assertEquals(1, driveFiles.texts.size)
        val firstSave = driveFiles.writes
        testScheduler.advanceTimeBy(4.minutes)
        assertEquals(1, driveFiles.texts.size)
        assertTrue(driveFiles.writes > firstSave)
        assertTrue(drives().single().ended - drives().single().started >= 6.minutes)
    }

    @Test
    fun aDriveEndsAfterTheCarGoesQuietAndKeepsItsLastAnswerAsTheEnd() = runTest {
        drivingTheCivic()
        testScheduler.advanceTimeBy(3.minutes)
        carSays(*carAsleep)
        testScheduler.advanceTimeBy(10.minutes)
        val drive = drives().single()
        assertTrue(drive.ended - drive.started in (3.minutes - 20.seconds)..3.minutes, "ended ${drive.ended - drive.started} in")
    }

    @Test
    fun aVinThatReadsLateKeepsTheDriveInOnePiece() = runTest {
        garage.update { it.add(civic, "Civic", civicVin) }
        carSays(movingAt60)
        watch().use(obdLink)
        testScheduler.advanceTimeBy(90.seconds)
        carSays(vinReply(civicVin))
        testScheduler.advanceTimeBy(5.minutes)
        val drive = drives().single()
        assertTrue(drive.ended - drive.started >= 6.minutes, "lasted ${drive.ended - drive.started}")
    }

    @Test
    fun aGuestCarRecordsNothing() = runTest {
        garage.update { it.add(civic, "Civic") }
        val watch = watch()
        watch.scanning.read(obdLink, ScanUse.Guest(SinceClearedAsk.Skip))
        testScheduler.advanceTimeBy(5.minutes)
        watch.disconnect()
        runCurrent()
        assertEquals(emptyMap(), driveFiles.texts)
    }

    @Test
    fun aCarNotInTheGarageRecordsNothing() = runTest {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(5.minutes)
        watch.disconnect()
        runCurrent()
        assertEquals(emptyMap(), driveFiles.texts)
    }

    @Test
    fun aDeletedCarsDriveStopsBeingSaved() = runTest {
        drivingTheCivic()
        testScheduler.advanceTimeBy(1.minutes)
        garage.update { it.delete(civic) }
        testScheduler.advanceTimeBy(5.minutes)
        assertEquals(emptyMap(), driveFiles.texts)
    }

    @Test
    fun drivesOlderThanThirtyDaysAreDeletedWhenADriveBegins() = runTest {
        book.save(RecordedDrive(civic, wallClock - 31.days, wallClock - 31.days + 20.minutes, mapOf(LivePid.VehicleSpeed to listOf(DriveSample(0, 30.0))), emptyList()))
        book.save(RecordedDrive(civic, wallClock - 29.days, wallClock - 29.days + 20.minutes, mapOf(LivePid.VehicleSpeed to listOf(DriveSample(0, 30.0))), emptyList()))
        drivingTheCivic()
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(listOf(wallClock - 29.days), book.startTimes(civic))
    }
}
