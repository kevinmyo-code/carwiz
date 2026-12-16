package app.otto.ios

import app.otto.garage.SetAside
import app.otto.voice.UnreadableCopy
import kotlin.time.Instant
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.Foundation.NSDate
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileModificationDate
import platform.Foundation.timeIntervalSince1970

@OptIn(ExperimentalForeignApi::class)
internal class FoundationUnreadableCopy(private val folder: PhoneFolder, name: String) : UnreadableCopy, SetAside {
    private val path = folder.file(name)

    override suspend fun keep(text: String) {
        withContext(Dispatchers.IO) {
            writeText(folder, path, text)
        }
    }

    override suspend fun keptAt(): Instant? = withContext(Dispatchers.IO) {
        if (!NSFileManager.defaultManager.fileExistsAtPath(path)) return@withContext null
        var changed: NSDate? = null
        tried("reading the date of $path") { error ->
            val attributes = NSFileManager.defaultManager.attributesOfItemAtPath(path, error)
            changed = attributes?.get(NSFileModificationDate) as? NSDate
            attributes != null
        }
        val at = changed ?: throw IllegalStateException("$path has no modification date")
        Instant.fromEpochMilliseconds((at.timeIntervalSince1970 * MILLIS_PER_SECOND).toLong())
    }

    override suspend fun drop() {
        withContext(Dispatchers.IO) { removeIfThere(path) }
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1000
    }
}
