package app.otto.storage

import java.io.File
import java.io.FileDescriptor
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.io.path.moveTo

internal const val NEXT = ".next"

private val File.next: File get() = File(parentFile, name + NEXT)

internal fun File.replaceWith(bytes: ByteArray, sync: (FileDescriptor) -> Unit = FileDescriptor::sync) {
    next.writeToDisk(bytes, sync)
    next.toPath().moveTo(toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
}

internal fun File.writeToDisk(bytes: ByteArray, sync: (FileDescriptor) -> Unit = FileDescriptor::sync) = outputStream().use { file ->
    file.write(bytes)
    sync(file.fd)
}

internal fun File.deleteWithItsNext() {
    Files.deleteIfExists(next.toPath())
    Files.deleteIfExists(toPath())
}
