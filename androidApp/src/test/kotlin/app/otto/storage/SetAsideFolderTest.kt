package app.otto.storage

import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class SetAsideFolderTest {
    private val folder = createTempDirectory("garage").toFile()

    @AfterTest
    fun cleanUp() {
        folder.deleteRecursively()
    }

    @Test
    fun eachCopyKeptAtTheSameMomentGetsItsOwnFile() = runTest {
        val setAside = SetAsideFolder(folder, "garage-unreadable", now = { Instant.fromEpochMilliseconds(1_700_000_000_000) })
        setAside.keep("first")
        setAside.keep("second")
        setAside.keep("")
        val kept = folder.listFiles().orEmpty().sortedBy { it.name }
        assertEquals(
            listOf("garage-unreadable-1700000000000-1.json", "garage-unreadable-1700000000000-2.json", "garage-unreadable-1700000000000.json"),
            kept.map { it.name },
        )
        assertEquals(setOf("first", "second", ""), kept.map { it.readText() }.toSet())
    }
}
