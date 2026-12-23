package app.otto.storage

import android.content.res.XmlResourceParser
import androidx.test.core.app.ApplicationProvider
import app.otto.OttoApplication
import app.otto.R
import app.otto.backend.PrefsAccountStore
import app.otto.garage.DRIVE_FOLDER
import app.otto.garage.model3d.Car3dFolder
import app.otto.garage.model3d.CarBuildFolder
import app.otto.garage.walk.CarWalkFolder
import app.otto.settings.SavedTrialLock
import app.otto.ui.pastCall
import app.otto.voice.CallHistory
import app.otto.voice.MemoryBook
import app.otto.voice.PastCallCar
import app.otto.voice.VoiceLog
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.w3c.dom.Element
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
class PrivateFilesBackupTest {
    private data class Rule(val section: String, val kind: String, val domain: String?, val path: String?)

    private val filesDir = createTempDirectory("files").toFile()
    private val now = Instant.parse("2026-12-12T09:00:00Z")
    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()

    @AfterTest
    fun cleanUp() {
        filesDir.deleteRecursively()
    }

    @Test
    fun everyFileTheCallHistoryWritesStaysInsideItsFolder() = runTest {
        val folder = PastCallsFolder(filesDir, Dispatchers.IO)
        val history = CallHistory(folder.calls, folder.unreadable, { now }, VoiceLog {})
        val first = pastCall(started = now - 2.hours)
        history.keep(first)
        assertOnlyThePastCallsFolder()
        folder.calls.write("{ not json")
        val restarted = CallHistory(folder.calls, folder.unreadable, { now }, VoiceLog {})
        restarted.keep(pastCall(started = now - 1.hours))
        assertEquals(2, File(filesDir, PastCallsFolder.NAME).list()?.size)
        assertOnlyThePastCallsFolder()
        restarted.delete(first.started)
        restarted.deleteAll()
        assertOnlyThePastCallsFolder()
    }

    @Test
    fun everyFileTheMemoryWritesStaysInsideItsFolder() = runTest {
        val folder = MemoryFolder(filesDir, Dispatchers.IO)
        val call = pastCall(started = now - 1.hours).copy(garageCar = PastCallCar.NoCar)
        MemoryBook(folder.memory, folder.unreadable, { now }, VoiceLog {}).track(call)
        assertOnly(MemoryFolder.NAME)
        folder.memory.write("{ not json")
        MemoryBook(folder.memory, folder.unreadable, { now }, VoiceLog {}).apply { load() }.track(pastCall(started = now))
        assertEquals(2, File(filesDir, MemoryFolder.NAME).list()?.size)
        assertOnly(MemoryFolder.NAME)
    }

    @Test
    fun cloudBackupAndDeviceTransferLeaveOutOnlyThePastCallsTheMemoryTheDebugLogTheDrivesThe3dCarsTheWalksTheBuildsTheAccountAndTheTrialLock() {
        assertEquals(leftOut("cloud-backup") + leftOut("device-transfer"), rules(R.xml.data_extraction_rules))
    }

    @Test
    fun olderAndroidBackupLeavesOutOnlyThePastCallsTheMemoryTheDebugLogTheDrivesThe3dCarsTheWalksTheBuildsTheAccountAndTheTrialLock() {
        assertEquals(leftOut("full-backup-content"), rules(R.xml.full_backup_content))
    }

    @Test
    fun theAppUsesBothBackupRuleFiles() {
        val application = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            .newDocumentBuilder().parse(File("src/main/AndroidManifest.xml"))
            .getElementsByTagName("application").item(0) as Element
        val android = "http://schemas.android.com/apk/res/android"
        assertEquals("@xml/data_extraction_rules", application.getAttributeNS(android, "dataExtractionRules"))
        assertEquals("@xml/full_backup_content", application.getAttributeNS(android, "fullBackupContent"))
    }

    private fun leftOut(section: String): List<Rule> =
        listOf(PastCallsFolder.NAME, MemoryFolder.NAME, debugLogFolder, DRIVE_FOLDER, Car3dFolder.NAME, CarWalkFolder.NAME, CarBuildFolder.NAME).map { Rule(section, "exclude", "file", it) } +
            listOf(PrefsAccountStore.PREFS, SavedTrialLock.PREFS).map { Rule(section, "exclude", "sharedpref", "$it.xml") }

    private val debugLogFolder: String by lazy {
        val before = filesIn(app.filesDir)
        app.debugLog.file.append("backup check")
        (filesIn(app.filesDir) - before).map { it.substringBefore(File.separator) }.distinct().single()
    }

    private fun filesIn(folder: File): Set<String> = folder.walk().filter(File::isFile).map { it.relativeTo(folder).path }.toSet()

    private fun assertOnlyThePastCallsFolder() = assertOnly(PastCallsFolder.NAME)

    private fun assertOnly(folder: String) {
        assertEquals(listOf(folder), filesDir.list()?.toList())
    }

    private fun rules(xml: Int): List<Rule> = app.resources.getXml(xml).use { parser -> parser.rules() }

    private fun XmlResourceParser.rules(): List<Rule> {
        val found = mutableListOf<Rule>()
        var section = ""
        while (next() != XmlPullParser.END_DOCUMENT) {
            if (eventType != XmlPullParser.START_TAG) continue
            when (name) {
                "include", "exclude" -> found += Rule(section, name, getAttributeValue(null, "domain"), getAttributeValue(null, "path"))
                else -> section = name
            }
        }
        return found
    }
}
