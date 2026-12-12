package app.otto.storage

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.runTest

class UnreadableCallsFileTest {
    private val folder = createTempDirectory("past-calls").toFile()
    private val copy = UnreadableCallsFile(File(folder, "unreadable.json"))

    @AfterTest
    fun cleanUp() {
        folder.deleteRecursively()
    }

    @Test
    fun aNewCopyReplacesTheEarlierOne() = runTest {
        copy.keep("{ first")
        copy.keep("{ second")
        assertEquals(listOf("unreadable.json"), folder.list()?.toList())
        assertEquals("{ second", File(folder, "unreadable.json").readText())
    }

    @Test
    fun aCopyKnowsWhenItWasKept() = runTest {
        val before = Clock.System.now() - 2.seconds
        copy.keep("{ bad")
        val keptAt = assertNotNull(copy.keptAt())
        assertTrue(keptAt in before..Clock.System.now() + 2.seconds)
    }

    @Test
    fun noCopyHasNoKeptTimeAndDropsQuietly() = runTest {
        assertNull(copy.keptAt())
        copy.drop()
        assertEquals(emptyList(), folder.list()?.toList())
    }

    @Test
    fun aDroppedCopyIsGoneFromThePhone() = runTest {
        copy.keep("{ bad")
        copy.drop()
        assertNull(copy.keptAt())
        assertEquals(emptyList(), folder.list()?.toList())
    }

    @Test
    fun keepingACopyMakesItsMissingFolder() = runTest {
        val nested = UnreadableCallsFile(File(folder, "calls/unreadable.json"))
        nested.keep("{ bad")
        assertEquals("{ bad", File(folder, "calls/unreadable.json").readText())
    }
}
