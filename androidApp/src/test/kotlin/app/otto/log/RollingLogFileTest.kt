package app.otto.log

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RollingLogFileTest {
    private val folder = createTempDirectory("logs").toFile()

    @AfterTest
    fun cleanUp() {
        folder.deleteRecursively()
    }

    @Test
    fun linesAreAppendedInOrder() {
        val log = RollingLogFile(folder, maxBytes = 1_000)
        log.append("one")
        log.append("two")
        assertEquals("one\ntwo\n", log.exportTo(File(folder, "out/share.log")).readText())
    }

    @Test
    fun aFullFileRollsOverAndTheOldestIsDropped() {
        val log = RollingLogFile(folder, maxBytes = 8, keep = 3)
        (1..5).forEach { log.append("line $it") }
        assertEquals("line 3\nline 4\nline 5\n", log.exportTo(File(folder, "out/share.log")).readText())
        val logFiles = folder.listFiles { file -> file.isFile }.orEmpty()
        assertTrue(logFiles.size <= 3)
        assertTrue(logFiles.all { it.length() <= 8 })
    }

    @Test
    fun aClearedLogLeavesNoFile() {
        val log = RollingLogFile(folder, maxBytes = 8)
        (1..3).forEach { log.append("line $it") }
        log.clear()
        assertEquals(emptyList(), folder.listFiles().orEmpty().toList())
    }

    @Test
    fun anEmptyLogExportsAnEmptyFile() {
        assertEquals("", RollingLogFile(folder).exportTo(File(folder, "out/share.log")).readText())
    }
}
