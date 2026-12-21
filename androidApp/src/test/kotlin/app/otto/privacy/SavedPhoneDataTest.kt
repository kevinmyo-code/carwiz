package app.otto.privacy

import app.otto.cartools.GarageDiagnosisBook
import app.otto.garage.DriveBook
import app.otto.garage.DriveSample
import app.otto.garage.Garage
import app.otto.garage.GarageStore
import app.otto.garage.NearbyAdapter
import app.otto.garage.RecordedDrive
import app.otto.garage.SavedGarage
import app.otto.garage.SavedHold
import app.otto.garage.TextFile
import app.otto.garage.logService
import app.otto.log.AndroidDebugLog
import app.otto.log.RollingLogFile
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Vin
import app.otto.obd.LivePid
import app.otto.obd.LogTopic
import app.otto.storage.CarPhotoFolder
import app.otto.storage.DriveFolder
import app.otto.storage.FileText
import app.otto.storage.MemoryFolder
import app.otto.storage.PastCallsFolder
import app.otto.storage.SetAsideFolder
import app.otto.ui.pastCall
import app.otto.voice.CallHistory
import app.otto.voice.StoredCallMemory
import app.otto.voice.DistillJob
import app.otto.voice.MemoryBook
import app.otto.voice.PastCalls
import app.otto.voice.PastLine
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import app.otto.voice.TranscriptLine
import app.otto.voice.VoiceLog
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class SavedPhoneDataTest {
    private val folder = createTempDirectory("phone").toFile()
    private val now = Instant.parse("2026-12-13T09:00:00Z")
    private val garageCopies = SetAsideFolder(folder, "garage-unreadable") { now }
    private val garageFile = FileText(File(folder, "garage.json"))
    private val garage = SavedGarage(GarageStore(garageFile, garageCopies))
    private val holdFile = File(folder, "held-adapter.json")
    private val hold = SavedHold(FileText(holdFile))
    private val pastCalls = PastCallsFolder(folder, Dispatchers.IO)
    private val history = CallHistory(pastCalls.calls, pastCalls.unreadable, { now }, VoiceLog {})
    private val memoryFolder = MemoryFolder(folder, Dispatchers.IO)
    private val memoryBook = MemoryBook(memoryFolder.memory, memoryFolder.unreadable, { now }, VoiceLog {})
    private val memory = StoredCallMemory(memoryBook, DistillJob(memoryBook, history, { _, _, _, _ -> error("these tests never distil") }, { true }, { true }, VoiceLog {}, GarageDiagnosisBook(garage)), { true }, MutableStateFlow(true), CoroutineScope(SupervisorJob()), VoiceLog {})
    private val logFile = RollingLogFile(File(folder, "logs"))
    private val log = AndroidDebugLog(logFile, writer = { it.run() })
    private val sharedLog = File(folder, "cache/logs/otto-debug.log")
    private val sharedLogbooks = File(folder, "cache/logbooks")
    private val cameraPhoto = File(folder, "cache/camera/shot.jpg")
    private val carPhotos = CarPhotoFolder(folder)
    private val drives = DriveBook(DriveFolder(folder))
    private var lettingGo: suspend () -> Unit = {}
    private var letGo = 0
    private var accountForgotten = 0

    private val phone = SavedPhoneData({ lettingGo().also { letGo++ } }, garage, hold, garageCopies, history, memory, log, sharedLog, sharedLogbooks, cameraPhoto, carPhotos, drives, { accountForgotten++ })

    private class StuckWrites(private val file: TextFile) : TextFile by file {
        override suspend fun write(text: String): Unit = awaitCancellation()
    }

    @AfterTest
    fun cleanUp() {
        folder.deleteRecursively()
    }

    private suspend fun fillThePhone() {
        garage.update { it.add(CarId("civic"), "Dad's Civic", Vin.parse("1HGCM82633A004352")) }
        hold.write(NearbyAdapter("00:11", "OBDLink CX"))
        garageCopies.keep("""{"cars": "damaged"}""")
        history.keep(pastCall())
        memoryBook.track(pastCall().copy(lines = List(2) { PastLine.Said(TranscriptLine.Who.User, "It shakes", it.seconds) }))
        pastCalls.unreadable.keep("damaged calls")
        log.write(LogTopic.Scan, "connect 00:11 OBDLink CX")
        logFile.exportTo(sharedLog)
        File(sharedLogbooks.apply { mkdirs() }, "Dad's Civic logbook.pdf").writeBytes(byteArrayOf(7, 8, 9))
        cameraPhoto.apply { parentFile?.mkdirs() }.writeBytes(byteArrayOf(1, 2, 3))
        carPhotos.save(CarId("civic"), Photo(byteArrayOf(4, 5, 6), PhotoType.Jpeg))
        drives.save(RecordedDrive(CarId("civic"), now, now + 20.minutes, mapOf(LivePid.VehicleSpeed to listOf(DriveSample(0, 40.0))), emptyList()))
    }

    @Test
    fun everythingTheUserKeptOnThePhoneIsDeleted() = runTest {
        fillThePhone()
        assertTrue(phone.delete())
        assertEquals(1, letGo)
        assertEquals(Garage(), GarageStore(garageFile, garageCopies).load().garage)
        assertEquals(null, hold.read())
        assertEquals(emptyList(), folder.listFiles().orEmpty().filter { it.name.startsWith("garage-unreadable") })
        val reread = CallHistory(pastCalls.calls, pastCalls.unreadable, { now }, VoiceLog {}).apply { load() }
        assertEquals(PastCalls.Kept(emptyList()), reread.calls.value)
        assertEquals(null, pastCalls.unreadable.keptAt())
        assertFalse(File(folder, MemoryFolder.NAME).walk().any(File::isFile))
        assertEquals("", logFile.exportTo(File(folder, "check.log")).readText())
        assertFalse(sharedLog.exists())
        assertFalse(sharedLogbooks.exists())
        assertFalse(cameraPhoto.exists())
        assertEquals(null, carPhotos.photo(CarId("civic")))
        assertEquals(emptyList(), drives.startTimes(CarId("civic")))
        assertEquals(1, accountForgotten)
    }

    @Test
    fun theMaintenanceLogIsDeletedWithTheGarage() = runTest {
        val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 9, 1)), Miles(61_500), EntrySource.Call)
        garage.update { it.add(CarId("civic"), "Dad's Civic").logService(CarId("civic"), oil) }
        assertTrue("OilChange" in garageFile.read().orEmpty())
        assertTrue(phone.delete())
        assertFalse("OilChange" in garageFile.read().orEmpty())
        assertEquals(Garage(), GarageStore(garageFile, garageCopies).load().garage)
    }

    @Test
    fun deletingTwiceEndsTheSame() = runTest {
        fillThePhone()
        assertTrue(phone.delete())
        assertTrue(phone.delete())
        assertEquals(Garage(), GarageStore(garageFile, garageCopies).load().garage)
    }

    @Test
    fun theLinkIsLetGoBeforeAnyStepAndTheDebugLogIsClearedLast() = runTest {
        fillThePhone()
        lettingGo = {
            delay(1.seconds)
            hold.write(NearbyAdapter("00:11", "OBDLink CX"))
            log.write(LogTopic.Ble, "link 00:11 released")
        }
        assertTrue(phone.delete())
        assertEquals(null, hold.read())
        assertEquals("", logFile.exportTo(File(folder, "check.log")).readText())
    }

    @Test
    fun aLinkThatWillNotLetGoIsReportedAndTheRestIsStillDeleted() = runTest {
        fillThePhone()
        lettingGo = { error("the adapter link did not stop") }
        assertFalse(phone.delete())
        assertEquals(Garage(), GarageStore(garageFile, garageCopies).load().garage)
        assertEquals(null, hold.read())
    }

    @Test
    fun aPartThatCannotBeDeletedIsReportedAndTheRestIsStillDeleted() = runTest {
        fillThePhone()
        holdFile.delete()
        holdFile.mkdirs()
        File(holdFile, "blocker").writeText("")
        assertFalse(phone.delete())
        assertEquals(Garage(), GarageStore(garageFile, garageCopies).load().garage)
        assertFalse(sharedLog.exists())
    }

    @Test
    fun aGarageSaveThatNeverEndsIsReportedWithinFiveSecondsAndTheRestIsStillDeleted() = runTest {
        fillThePhone()
        val stuck = SavedGarage(GarageStore(StuckWrites(garageFile), garageCopies))
        val stuckPhone = SavedPhoneData({}, stuck, hold, garageCopies, history, memory, log, sharedLog, sharedLogbooks, cameraPhoto, carPhotos, drives, { accountForgotten++ })
        backgroundScope.launch { stuck.update { it.add(CarId("civic"), "Dad's Civic") } }
        runCurrent()
        val started = currentTime
        assertFalse(stuckPhone.delete())
        assertEquals(5_000, currentTime - started)
        assertEquals(null, hold.read())
        assertFalse(sharedLog.exists())
    }
}
