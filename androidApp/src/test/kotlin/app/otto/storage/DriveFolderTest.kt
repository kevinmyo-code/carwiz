package app.otto.storage

import app.otto.garage.DRIVE_FOLDER
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class DriveFolderTest {
    private val filesDir = createTempDirectory("files").toFile()
    private val drives = DriveFolder(filesDir)

    @AfterTest
    fun cleanUp() {
        filesDir.deleteRecursively()
    }

    @Test
    fun aWrittenDriveIsListedAndReadsBack() = runTest {
        drives.write("6162-100.json", "{}")
        assertEquals(listOf("6162-100.json"), drives.names())
        assertEquals("{}", drives.read("6162-100.json"))
    }

    @Test
    fun aHalfWrittenCopyIsNotListedAndGoesWithItsDrive() = runTest {
        drives.write("6162-100.json", "{}")
        File(filesDir, "$DRIVE_FOLDER/6162-100.json.next").writeText("{ half")
        assertEquals(listOf("6162-100.json"), drives.names())
        drives.delete("6162-100.json")
        assertEquals(emptyList(), File(filesDir, DRIVE_FOLDER).list()?.toList())
        assertNull(drives.read("6162-100.json"))
    }

    @Test
    fun aFolderNotMadeYetListsNoDrives() = runTest {
        assertEquals(emptyList(), drives.names())
    }
}
