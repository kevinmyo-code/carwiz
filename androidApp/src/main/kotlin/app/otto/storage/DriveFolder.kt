package app.otto.storage

import app.otto.garage.DRIVE_FOLDER
import app.otto.garage.DriveFiles
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.io.path.moveTo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DriveFolder(filesDir: File, private val work: CoroutineDispatcher = Dispatchers.IO) : DriveFiles {
    private val folder = File(filesDir, DRIVE_FOLDER)

    override suspend fun names(): List<String> = withContext(work) {
        folder.list()?.filterNot { it.endsWith(NEXT) }.orEmpty()
    }

    override suspend fun read(name: String): String? = withContext(work) {
        File(folder, name).takeIf(File::isFile)?.readText()
    }

    override suspend fun write(name: String, text: String) {
        withContext(work) {
            Files.createDirectories(folder.toPath())
            val next = File(folder, name + NEXT)
            next.writeText(text)
            next.toPath().moveTo(File(folder, name).toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        }
    }

    override suspend fun delete(name: String) {
        withContext(work) {
            Files.deleteIfExists(File(folder, name + NEXT).toPath())
            Files.deleteIfExists(File(folder, name).toPath())
        }
    }

    private companion object {
        const val NEXT = ".next"
    }
}
