package app.otto.ios

import app.otto.garage.TextFile
import app.otto.voice.MemoryFile
import app.otto.voice.PastCallsFile
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfFile

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class FoundationTextFile(private val folder: PhoneFolder, name: String) : PastCallsFile, MemoryFile, TextFile {
    private val path = folder.file(name)

    override suspend fun read(): String? = withContext(Dispatchers.IO) {
        if (!NSFileManager.defaultManager.fileExistsAtPath(path)) return@withContext null
        memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            NSString.stringWithContentsOfFile(path, NSUTF8StringEncoding, error.ptr)
                ?: throw IllegalStateException("reading $path failed: ${error.value?.localizedDescription ?: "no reason given"}")
        }
    }

    override suspend fun write(text: String) {
        withContext(Dispatchers.IO) {
            writeText(folder, path, text)
        }
    }

    override suspend fun delete() {
        withContext(Dispatchers.IO) { removeIfThere(path) }
    }
}
