package app.otto.ios

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDataWritingAtomic
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.writeToFile

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun writeText(folder: PhoneFolder, path: String, text: String) {
    folder.ready()
    tried("writing $path") { NSString.create(string = text).writeToFile(path, atomically = true, encoding = NSUTF8StringEncoding, error = it) }
}

@OptIn(ExperimentalForeignApi::class)
internal fun writeBytes(path: String, bytes: ByteArray) =
    tried("writing $path") { bytes.toNsData().writeToFile(path, options = NSDataWritingAtomic, error = it) }

@OptIn(ExperimentalForeignApi::class)
internal fun removeIfThere(path: String) {
    if (!NSFileManager.defaultManager.fileExistsAtPath(path)) return
    tried("deleting $path") { NSFileManager.defaultManager.removeItemAtPath(path, error = it) }
}
