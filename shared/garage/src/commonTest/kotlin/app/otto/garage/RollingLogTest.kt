package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RollingLogTest {
    private val folder = MemoryLogParts()

    @Test
    fun linesComeBackInTheOrderTheyWereWritten() {
        val log = RollingLog(folder)
        log.append("one")
        log.append("two")
        assertEquals("one\ntwo\n", textOf(log))
    }

    @Test
    fun aFullPartRollsOverAndTheOldestPartIsDropped() {
        val log = RollingLog(folder, maxBytes = 8, keep = 3)
        (1..5).forEach { log.append("line $it") }
        assertEquals("line 3\nline 4\nline 5\n", textOf(log))
        assertEquals(3, folder.parts.size)
        assertTrue(folder.parts.values.all { it.size <= 8 })
    }

    @Test
    fun linesFromBeforeARestartAreStillThere() {
        RollingLog(folder).append("before")
        val restarted = RollingLog(folder)
        restarted.append("after")
        assertEquals("before\nafter\n", textOf(restarted))
    }

    @Test
    fun aRollOverThatACrashCutShortLosesNoLineThatIsStillOnThePhone() {
        val log = RollingLog(folder, maxBytes = 8, keep = 3)
        (1..3).forEach { log.append("line $it") }
        folder.parts.remove("otto-debug.1.log")
        log.append("line 4")
        assertEquals("line 3\nline 4\n", textOf(log))
    }

    @Test
    fun aClearedLogIsEmpty() {
        val log = RollingLog(folder, maxBytes = 8)
        (1..3).forEach { log.append("line $it") }
        log.clear()
        assertEquals("", textOf(log))
        assertEquals(emptyMap(), folder.parts)
    }

    private fun textOf(log: RollingLog): String = buildString { log.oldestFirst { append(it.decodeToString()) } }
}

private class MemoryLogParts : LogParts {
    val parts = mutableMapOf<String, ByteArray>()

    override fun size(part: String): Long = parts[part]?.size?.toLong() ?: 0

    override fun append(part: String, bytes: ByteArray) {
        parts[part] = (parts[part] ?: ByteArray(0)) + bytes
    }

    override fun read(part: String): ByteArray? = parts[part]

    override fun rename(part: String, to: String) {
        parts[to] = parts.getValue(part)
        parts.remove(part)
    }

    override fun delete(part: String) {
        parts.remove(part)
    }
}
