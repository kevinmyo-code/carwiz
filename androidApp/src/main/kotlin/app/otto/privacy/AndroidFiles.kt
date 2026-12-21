package app.otto.privacy

import app.otto.graph.EraseStep
import app.otto.graph.OwnFiles
import app.otto.log.AndroidDebugLog
import app.otto.storage.CarPhotoFolder
import app.otto.storage.SetAsideFolder
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun androidFiles(
    garageCopies: SetAsideFolder,
    sharedLog: File,
    sharedLogbooks: File,
    cameraPhoto: File,
    carPhotos: CarPhotoFolder,
    log: AndroidDebugLog,
) = OwnFiles(
    listOf(
        EraseStep("garage copies", garageCopies::dropAll),
        EraseStep("shared debug log") { deleteIfThere(sharedLog) },
        EraseStep("shared logbooks") { deleteFolder(sharedLogbooks) },
        EraseStep("camera photo") { deleteIfThere(cameraPhoto) },
        EraseStep("car photos", carPhotos::removeAll),
    ),
    clearDebugLog = log::clear,
)

private suspend fun deleteIfThere(file: File) {
    withContext(Dispatchers.IO) { Files.deleteIfExists(file.toPath()) }
}

private suspend fun deleteFolder(folder: File) {
    withContext(Dispatchers.IO) { check(folder.deleteRecursively()) { "$folder not deleted" } }
}
