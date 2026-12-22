package app.otto.log

import app.otto.garage.LogParts
import app.otto.garage.RollingLog
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class RollingLogFile(folder: File, maxBytes: Long = RollingLog.MOST_BYTES, keep: Int = RollingLog.PARTS_KEPT) {
    private val log = RollingLog(LogFolder(folder), maxBytes, keep)

    fun append(line: String) = log.append(line)

    fun exportTo(target: File): File {
        target.parentFile?.mkdirs()
        target.writeText("")
        log.oldestFirst(target::appendBytes)
        return target
    }

    fun clear() = log.clear()
}

private class LogFolder(private val folder: File) : LogParts {
    override fun size(part: String): Long = File(folder, part).length()

    override fun append(part: String, bytes: ByteArray) {
        folder.mkdirs()
        File(folder, part).appendBytes(bytes)
    }

    override fun read(part: String): ByteArray? = File(folder, part).takeIf(File::exists)?.readBytes()

    override fun rename(part: String, to: String) {
        Files.move(File(folder, part).toPath(), File(folder, to).toPath(), StandardCopyOption.REPLACE_EXISTING)
    }

    override fun delete(part: String) {
        Files.deleteIfExists(File(folder, part).toPath())
    }
}
