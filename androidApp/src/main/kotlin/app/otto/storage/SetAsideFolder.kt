package app.otto.storage

import app.otto.garage.SetAside
import java.io.File
import java.nio.file.Files
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SetAsideFolder(private val folder: File, private val prefix: String, private val now: () -> Instant) : SetAside {
    override suspend fun keep(text: String) {
        withContext(Dispatchers.IO) {
            val stamp = now().toEpochMilliseconds()
            val copy = generateSequence(0) { it + 1 }
                .map { File(folder, if (it == 0) "$prefix-$stamp.json" else "$prefix-$stamp-$it.json") }
                .first { it.createNewFile() }
            copy.writeToDisk(text.toByteArray())
        }
    }

    suspend fun dropAll() {
        withContext(Dispatchers.IO) {
            folder.listFiles { file -> file.name.startsWith("$prefix-") && file.name.endsWith(".json") }
                .orEmpty()
                .forEach { Files.deleteIfExists(it.toPath()) }
        }
    }
}
