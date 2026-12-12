package app.otto.storage

import android.content.Context
import android.content.res.XmlResourceParser
import androidx.test.core.app.ApplicationProvider
import app.otto.R
import app.otto.ui.pastCall
import app.otto.voice.CallHistory
import app.otto.voice.VoiceLog
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.w3c.dom.Element
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
class PastCallsBackupTest {
    private data class Rule(val section: String, val kind: String, val domain: String?, val path: String?)

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val filesDir = createTempDirectory("files").toFile()
    private val now = Instant.parse("2026-12-12T09:00:00Z")
    private val onlyPastCallsLeftOut = { section: String -> Rule(section, "exclude", "file", PastCallsFolder.NAME) }

    @AfterTest
    fun cleanUp() {
        filesDir.deleteRecursively()
    }

    @Test
    fun everyFileTheCallHistoryWritesStaysInsideItsFolder() = runTest {
        val folder = PastCallsFolder(filesDir)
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
    fun cloudBackupAndDeviceTransferLeaveOutOnlyThePastCalls() {
        assertEquals(listOf(onlyPastCallsLeftOut("cloud-backup"), onlyPastCallsLeftOut("device-transfer")), rules(R.xml.data_extraction_rules))
    }

    @Test
    fun olderAndroidBackupLeavesOutOnlyThePastCalls() {
        assertEquals(listOf(onlyPastCallsLeftOut("full-backup-content")), rules(R.xml.full_backup_content))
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

    private fun assertOnlyThePastCallsFolder() {
        assertEquals(listOf(PastCallsFolder.NAME), filesDir.list()?.toList())
    }

    private fun rules(xml: Int): List<Rule> = context.resources.getXml(xml).use { parser -> parser.rules() }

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
