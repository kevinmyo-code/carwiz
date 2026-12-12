package app.otto.storage

import app.otto.voice.UnreadableCallsCopy
import java.io.File
import java.nio.file.Files
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class UnreadableCallsFile(private val file: File) : UnreadableCallsCopy {
    override suspend fun keep(text: String) {
        withContext(Dispatchers.IO) {
            Files.createDirectories(file.parentFile.toPath())
            file.writeText(text)
        }
    }

    override suspend fun keptAt(): Instant? = withContext(Dispatchers.IO) {
        file.takeIf(File::exists)?.let { Instant.fromEpochMilliseconds(it.lastModified()) }
    }

    override suspend fun drop() {
        withContext(Dispatchers.IO) { Files.deleteIfExists(file.toPath()) }
    }
}
