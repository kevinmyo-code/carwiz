package app.otto.log

import java.io.File
import java.nio.file.Files

class RollingLogFile(private val folder: File, private val maxBytes: Long = 1_000_000, private val keep: Int = 3) {
    private fun part(index: Int) = File(folder, if (index == 0) "otto-debug.log" else "otto-debug.$index.log")

    @Synchronized
    fun append(line: String) {
        folder.mkdirs()
        val bytes = "$line\n".encodeToByteArray()
        if (part(0).length() + bytes.size > maxBytes) rollOver()
        part(0).appendBytes(bytes)
    }

    @Synchronized
    fun exportTo(target: File): File {
        target.parentFile?.mkdirs()
        target.writeText("")
        (keep - 1 downTo 0).map(::part).filter(File::exists).forEach { target.appendBytes(it.readBytes()) }
        return target
    }

    @Synchronized
    fun clear() {
        (0 until keep).map(::part).forEach { Files.deleteIfExists(it.toPath()) }
    }

    private fun rollOver() {
        part(keep - 1).delete()
        for (index in keep - 2 downTo 0) part(index).takeIf(File::exists)?.renameTo(part(index + 1))
    }
}
