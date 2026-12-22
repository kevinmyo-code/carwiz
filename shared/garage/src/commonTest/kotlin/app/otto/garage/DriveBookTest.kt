package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class DriveBookTest {
    private val files = MemoryDriveFiles()
    private val book = DriveBook(files)
    private val daily = CarId("daily")
    private val truck = CarId("truck")
    private val morning = Instant.parse("2026-12-17T07:58:00Z")

    private fun drive(car: CarId = daily, started: Instant = morning, minutes: Int = 23) = RecordedDrive(
        car,
        started,
        started + minutes.minutes,
        mapOf(LivePid.CoolantTemperature to listOf(DriveSample(0, 41.0), DriveSample(10, 44.0)), LivePid.VehicleSpeed to listOf(DriveSample(0, 0.0), DriveSample(10, 32.0))),
        listOf(CodeSet(checkNotNull(DtcCode.parse("P0171")), started + 5.minutes)),
    )

    @Test
    fun aSavedDriveReadsBackTheSame() = runTest {
        book.save(drive())
        assertEquals(DrivesRead(listOf(drive()), unreadable = 0), book.drives(daily, morning, morning + 1.days))
    }

    @Test
    fun aCheckpointAndTheEndOfOneDriveLeaveOneFile() = runTest {
        book.save(drive(minutes = 2))
        book.save(drive(minutes = 23))
        assertEquals(1, files.texts.size)
        assertEquals(listOf(drive(minutes = 23)), book.drives(daily, morning, morning + 1.days).drives)
    }

    @Test
    fun startTimesComeFromTheNamesOfOneCarsDrives() = runTest {
        book.save(drive(started = morning + 4.hours))
        book.save(drive())
        book.save(drive(car = truck, started = morning + 1.hours))
        assertEquals(listOf(morning, morning + 4.hours), book.startTimes(daily))
    }

    @Test
    fun drivesOlderThanTheCutAreDeleted() = runTest {
        book.save(drive(started = morning - 31.days))
        book.save(drive())
        book.prune(keepFrom = morning - DriveBook.KEPT_FOR)
        assertEquals(listOf(morning), book.startTimes(daily))
    }

    @Test
    fun forgettingACarDeletesItsDrivesAndKeepsTheOthers() = runTest {
        book.save(drive())
        book.save(drive(car = truck))
        book.forget(daily)
        assertEquals(emptyList(), book.startTimes(daily))
        assertEquals(listOf(morning), book.startTimes(truck))
    }

    @Test
    fun aDriveOfACarThatWentWhileTheSaveWaitedIsNotSaved() = runTest {
        val deletes = CompletableDeferred<Unit>()
        val slow = object : DriveFiles by files {
            override suspend fun delete(name: String) {
                deletes.await()
                files.delete(name)
            }
        }
        val book = DriveBook(slow)
        var kept = true
        book.save(drive())
        launch { book.forget(daily) }
        runCurrent()
        launch { book.save(drive(started = morning + 4.hours)) { kept } }
        runCurrent()
        kept = false
        deletes.complete(Unit)
        runCurrent()
        assertEquals(emptyList(), book.startTimes(daily))
    }

    @Test
    fun aCarThatCameBackKeepsItsNewDrives() = runTest {
        book.save(drive())
        book.forget(daily)
        book.save(drive(started = morning + 4.hours)) { true }
        assertEquals(listOf(morning + 4.hours), book.startTimes(daily))
    }

    @Test
    fun forgettingAllDeletesEveryFile() = runTest {
        book.save(drive())
        book.save(drive(car = truck))
        files.texts["stray.json"] = "{}"
        book.forgetAll()
        assertEquals(emptyMap(), files.texts)
    }

    @Test
    fun anUnreadableFileIsCountedAndTheOthersStillRead() = runTest {
        book.save(drive())
        files.texts[files.texts.keys.single().replace("1797494280", "1797497880")] = "{ not a drive"
        val read = book.drives(daily, morning, morning + 1.days)
        assertEquals(listOf(drive()), read.drives)
        assertEquals(1, read.unreadable)
    }

    @Test
    fun anHourOfDrivingTakesUnderFortyKilobytes() = runTest {
        val sweeps = 0 until 3600 step 10
        val readings = DriveRecorder.RECORDED.associateWith { pid -> sweeps.map { second -> DriveSample(second, typical(pid, second)) } }
        book.save(RecordedDrive(daily, morning, morning + 1.hours, readings, emptyList()))
        val bytes = files.texts.values.single().encodeToByteArray().size
        println("drive history: ${readings.size} readings, ${sweeps.count()} sweeps, $bytes bytes for one hour")
        assertTrue(bytes < 40_000, "an hour took $bytes bytes")
    }

    private fun typical(pid: LivePid, second: Int): Double {
        val wave = sin(second / 60.0)
        return when (pid) {
            LivePid.CoolantTemperature -> 88.0 + (wave * 4).toInt()
            LivePid.VehicleSpeed -> (60 + wave * 40).toInt().toDouble()
            LivePid.ControlModuleVoltage -> 14.1 + wave * 0.2
            else -> ((wave * 10 * 128 / 100).toInt()) * 100.0 / 128
        }
    }
}
