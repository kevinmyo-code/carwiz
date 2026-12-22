package app.otto.storage

import java.io.File
import java.io.FileDescriptor
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.io.path.moveTo

internal const val NEW_COPY = ".next"

private val File.newCopy: File get() = File(parentFile, name + NEW_COPY)

internal fun File.replaceWith(bytes: ByteArray, sync: (FileDescriptor) -> Unit = FileDescriptor::sync) {
    newCopy.writeToDisk(bytes, sync)
    newCopy.toPath().moveTo(toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
}

internal fun File.writeToDisk(bytes: ByteArray, sync: (FileDescriptor) -> Unit = FileDescriptor::sync) = outputStream().use { file ->
    file.write(bytes)
    sync(file.fd)
}

internal fun File.deleteWithItsNewCopy() {
    Files.deleteIfExists(newCopy.toPath())
    Files.deleteIfExists(toPath())
}

internal fun File.deleteNewCopies() = walk().filter { it.isFile && it.name.endsWith(NEW_COPY) }.forEach { Files.deleteIfExists(it.toPath()) }
