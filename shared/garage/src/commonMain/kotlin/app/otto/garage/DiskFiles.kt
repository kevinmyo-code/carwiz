package app.otto.garage

import okio.FileSystem
import okio.Path
import okio.buffer
import okio.use

private const val NEW_COPY = ".next"

internal val Path.newCopy: Path get() = checkNotNull(parent) / (name + NEW_COPY)

internal fun FileSystem.replace(file: Path, text: String) {
    file.parent?.let(::createDirectories)
    sink(file.newCopy).buffer().use { it.writeUtf8(text) }
    settle(file.newCopy)
    atomicMove(file.newCopy, file)
}

internal fun FileSystem.settle(file: Path) = openReadWrite(file, mustExist = true).use { it.flush() }

internal fun FileSystem.textOf(file: Path): String = read(file) { readUtf8() }

internal fun FileSystem.deleteWithItsNewCopy(file: Path) {
    delete(file.newCopy, mustExist = false)
    delete(file, mustExist = false)
}
