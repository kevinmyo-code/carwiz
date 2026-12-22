package app.otto.storage

import app.otto.voice.UnreadableCopy
import java.io.File
import java.nio.file.Files
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class UnreadableCopyFile(private val file: File, private val work: CoroutineDispatcher = Dispatchers.IO) : UnreadableCopy {
    override suspend fun keep(text: String) {
        withContext(work) {
            Files.createDirectories(file.parentFile.toPath())
            file.writeToDisk(text.toByteArray())
        }
    }

    override suspend fun keptAt(): Instant? = withContext(work) {
        file.takeIf(File::exists)?.let { Instant.fromEpochMilliseconds(it.lastModified()) }
    }

    override suspend fun drop() {
        withContext(work) { Files.deleteIfExists(file.toPath()) }
    }
}
