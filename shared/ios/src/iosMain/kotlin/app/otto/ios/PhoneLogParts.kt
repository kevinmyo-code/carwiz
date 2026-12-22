package app.otto.ios

import app.otto.garage.LogParts
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.dataWithContentsOfFile
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fwrite

@OptIn(ExperimentalForeignApi::class)
internal class PhoneLogParts(private val folder: PhoneFolder) : LogParts {
    private val files = NSFileManager.defaultManager
    private var ready = false

    override fun size(part: String): Long {
        val attributes = files.attributesOfItemAtPath(folder.file(part), error = null) ?: return 0
        return (attributes[NSFileSize] as NSNumber).longLongValue
    }

    override fun append(part: String, bytes: ByteArray) {
        if (!ready) folder.ready().also { ready = true }
        val path = folder.file(part)
        val file = checkNotNull(fopen(path, "ab")) { "opening $path failed" }
        val written = bytes.usePinned { fwrite(it.addressOf(0), 1.convert(), bytes.size.convert(), file) }
        val closed = fclose(file) == 0
        check(closed && written.toLong() == bytes.size.toLong()) { "writing $path failed" }
    }

    override fun read(part: String): ByteArray? {
        val path = folder.file(part)
        if (!files.fileExistsAtPath(path)) return null
        return checkNotNull(NSData.dataWithContentsOfFile(path)) { "reading $path failed" }.toByteArray()
    }

    override fun rename(part: String, to: String) =
        tried("renaming $part to $to") { files.moveItemAtPath(folder.file(part), toPath = folder.file(to), error = it) }

    override fun delete(part: String) = removeIfThere(folder.file(part))
}
