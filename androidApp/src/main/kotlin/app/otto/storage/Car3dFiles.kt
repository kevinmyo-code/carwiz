package app.otto.storage

import app.otto.garage.model3d.Car3dFolder
import app.otto.garage.model3d.CarBuildFolder
import app.otto.garage.walk.CarWalkFolder
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toOkioPath

fun car3dFolder(filesDir: File, work: CoroutineDispatcher = Dispatchers.IO) = Car3dFolder(filesDir.toOkioPath(), FileSystem.SYSTEM, work)

fun carWalkFolder(filesDir: File, work: CoroutineDispatcher = Dispatchers.IO, room: () -> Long = filesDir::getUsableSpace) =
    CarWalkFolder(filesDir.toOkioPath(), FileSystem.SYSTEM, work, room)

fun carBuildFolder(filesDir: File, walks: CarWalkFolder, models: Car3dFolder) = CarBuildFolder(filesDir.toOkioPath(), FileSystem.SYSTEM, walks, models, Dispatchers.IO)

suspend fun copyOf(into: Path, open: () -> InputStream?) = withContext(Dispatchers.IO) {
    try {
        (open() ?: throw IOException("the picked file did not open")).use { from -> into.toFile().outputStream().use(from::copyTo) }
    } catch (e: SecurityException) {
        throw IOException("the picked file may not be read", e)
    }
    Unit
}
