package app.otto.storage

import java.io.File
import java.io.SyncFailedException
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ReplaceFileTest {
    private val folder = createTempDirectory("files").toFile()
    private val garage = File(folder, "garage.json").apply { writeText("old") }

    private fun onThePhone() = folder.listFiles().orEmpty().associate { it.name to it.readText() }

    @AfterTest
    fun cleanUp() {
        folder.deleteRecursively()
    }

    @Test
    fun theWholeNewTextIsOnTheDiskBeforeItReplacesTheOldText() {
        val atEachSync = mutableListOf<Map<String, String>>()
        garage.replaceWith("new".toByteArray()) { atEachSync += onThePhone() }
        assertEquals(listOf(mapOf("garage.json" to "old", "garage.json.next" to "new")), atEachSync)
        assertEquals(mapOf("garage.json" to "new"), onThePhone())
    }

    @Test
    fun aNewTextThatCannotReachTheDiskLeavesTheOldTextInPlace() {
        assertFailsWith<SyncFailedException> { garage.replaceWith("new".toByteArray()) { throw SyncFailedException("no space") } }
        assertEquals("old", garage.readText())
    }
}
