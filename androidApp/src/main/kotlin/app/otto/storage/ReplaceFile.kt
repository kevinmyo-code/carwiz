package app.otto.storage

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.io.path.moveTo

internal const val NEXT = ".next"

private val File.next: File get() = File(parentFile, name + NEXT)

internal fun File.replaceWith(bytes: ByteArray) {
    next.writeBytes(bytes)
    next.toPath().moveTo(toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
}

internal fun File.deleteWithItsNext() {
    Files.deleteIfExists(next.toPath())
    Files.deleteIfExists(toPath())
}
