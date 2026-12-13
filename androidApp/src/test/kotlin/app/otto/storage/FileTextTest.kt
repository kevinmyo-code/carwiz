package app.otto.storage

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class FileTextTest {
    private val folder = createTempDirectory("garage").toFile()

    @AfterTest
    fun cleanUp() {
        folder.deleteRecursively()
    }

    @Test
    fun missingFileReadsAsNothing() = runTest {
        assertNull(FileText(File(folder, "garage.json")).read())
    }

    @Test
    fun writtenTextReadsBackAndReplacesTheOldText() = runTest {
        val file = FileText(File(folder, "garage.json"))
        file.write("first")
        file.write("second")
        assertEquals("second", FileText(File(folder, "garage.json")).read())
        assertEquals(listOf("garage.json"), folder.list()?.toList())
    }

    @Test
    fun writingMakesTheMissingFolder() = runTest {
        FileText(File(folder, "calls/past.json")).write("kept")
        assertEquals("kept", FileText(File(folder, "calls/past.json")).read())
    }
}
