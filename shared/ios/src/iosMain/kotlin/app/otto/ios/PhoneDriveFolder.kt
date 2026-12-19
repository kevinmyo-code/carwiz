package app.otto.ios

import app.otto.garage.DriveFiles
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
internal class PhoneDriveFolder(private val folder: PhoneFolder) : DriveFiles {
    override suspend fun names(): List<String> = withContext(Dispatchers.IO) {
        if (!NSFileManager.defaultManager.fileExistsAtPath(folder.path)) return@withContext emptyList()
        memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            val listed = NSFileManager.defaultManager.contentsOfDirectoryAtPath(folder.path, error.ptr)
                ?: throw IllegalStateException("listing ${folder.path} failed: ${error.value?.localizedDescription ?: "no reason given"}")
            listed.filterIsInstance<String>()
        }
    }

    override suspend fun read(name: String): String? = withContext(Dispatchers.IO) {
        val path = folder.file(name)
        if (!NSFileManager.defaultManager.fileExistsAtPath(path)) return@withContext null
        memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            NSString.stringWithContentsOfFile(path, NSUTF8StringEncoding, error.ptr)
                ?: throw IllegalStateException("reading $path failed: ${error.value?.localizedDescription ?: "no reason given"}")
        }
    }

    override suspend fun write(name: String, text: String) {
        withContext(Dispatchers.IO) { writeText(folder, folder.file(name), text) }
    }

    override suspend fun delete(name: String) {
        withContext(Dispatchers.IO) { removeIfThere(folder.file(name)) }
    }
}
