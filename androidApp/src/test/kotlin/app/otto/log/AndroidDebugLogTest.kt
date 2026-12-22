package app.otto.log

import app.otto.obd.LogTopic
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
class AndroidDebugLogTest {
    private val folder = createTempDirectory("logs").toFile()

    @AfterTest
    fun cleanUp() {
        folder.deleteRecursively()
    }

    @Test
    fun eachLineGoesToLogcatUnderItsTagAndToTheFileWithItsTime() {
        val file = RollingLogFile(folder)
        val log = AndroidDebugLog(file, now = { Instant.parse("2026-12-12T08:14:03.120Z") }, writer = { it.run() })
        log.write(LogTopic.Ble, "state status=0 new=2")
        assertEquals(listOf("state status=0 new=2"), ShadowLog.getLogsForTag("Otto/Ble").map { it.msg })
        assertEquals(
            "2026-12-12T08:14:03.120Z Otto/Ble state status=0 new=2\n",
            file.exportTo(File(folder, "out/share.log")).readText(),
        )
    }

    @Test
    fun aLineThePhoneCannotStoreIsSaidInLogcatAndTheAppGoesOn() {
        val notAFolder = File(folder, "logs").apply { writeText("") }
        val log = AndroidDebugLog(RollingLogFile(notAFolder), writer = { it.run() })
        log.write(LogTopic.Ble, "state status=0 new=2")
        assertEquals(listOf("state status=0 new=2"), ShadowLog.getLogsForTag("Otto/Ble").map { it.msg })
        assertTrue(ShadowLog.getLogsForTag("Otto/Garage").single().msg.startsWith("debug log line not kept: "))
    }
}
