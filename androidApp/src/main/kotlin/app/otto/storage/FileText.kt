package app.otto.storage

import app.otto.garage.TextFile
import app.otto.voice.MemoryFile
import app.otto.voice.PastCallsFile
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.io.path.moveTo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FileText(private val file: File, private val work: CoroutineDispatcher = Dispatchers.IO) : TextFile, PastCallsFile, MemoryFile {
    override suspend fun read(): String? = withContext(work) {
        file.takeIf(File::exists)?.readText()
    }

    override suspend fun write(text: String) {
        withContext(work) {
            Files.createDirectories(file.parentFile.toPath())
            val next = File(file.parentFile, "${file.name}.next")
            next.writeText(text)
            next.toPath().moveTo(file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        }
    }

    override suspend fun delete() {
        withContext(work) {
            Files.deleteIfExists(File(file.parentFile, "${file.name}.next").toPath())
            Files.deleteIfExists(file.toPath())
        }
    }
}
