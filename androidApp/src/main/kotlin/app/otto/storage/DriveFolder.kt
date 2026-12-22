package app.otto.storage

import app.otto.garage.DRIVE_FOLDER
import app.otto.garage.DriveFiles
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DriveFolder(filesDir: File, private val work: CoroutineDispatcher = Dispatchers.IO) : DriveFiles {
    private val folder = File(filesDir, DRIVE_FOLDER)

    override suspend fun names(): List<String> = withContext(work) {
        folder.list()?.filterNot { it.endsWith(NEW_COPY) }.orEmpty()
    }

    override suspend fun read(name: String): String? = withContext(work) {
        File(folder, name).takeIf(File::isFile)?.readText()
    }

    override suspend fun write(name: String, text: String) {
        withContext(work) {
            Files.createDirectories(folder.toPath())
            File(folder, name).replaceWith(text.toByteArray())
        }
    }

    override suspend fun delete(name: String) {
        withContext(work) { File(folder, name).deleteWithItsNewCopy() }
    }
}
