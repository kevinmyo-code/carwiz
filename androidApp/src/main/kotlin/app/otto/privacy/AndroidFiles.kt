package app.otto.privacy

import app.otto.ble.DongleCompanion
import app.otto.graph.EraseStep
import app.otto.graph.OwnFiles
import app.otto.log.AndroidDebugLog
import app.otto.storage.CarPhotoFolder
import app.otto.storage.SetAsideFolder
import app.otto.storage.deleteNewCopies
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun androidFiles(
    filesDir: File,
    garageCopies: SetAsideFolder,
    sharedLog: File,
    sharedPdfs: File,
    cameraPhoto: File,
    carPhotos: CarPhotoFolder,
    companion: DongleCompanion,
    log: AndroidDebugLog,
) = OwnFiles(
    listOf(
        EraseStep("garage copies", garageCopies::dropAll),
        EraseStep("shared debug log") { deleteIfThere(sharedLog) },
        EraseStep("shared PDFs") { deleteFolder(sharedPdfs) },
        EraseStep("camera photo") { deleteIfThere(cameraPhoto) },
        EraseStep("car photos", carPhotos::removeAll),
        EraseStep("walks around the cars") { deleteWalkLeftovers(filesDir) },
        EraseStep("half-written files") { withContext(Dispatchers.IO) { filesDir.deleteNewCopies() } },
        EraseStep("companion dongle") { withContext(Dispatchers.Main.immediate) { companion.keepOnly(emptySet()) } },
    ),
    clearDebugLog = log::clear,
)

internal val walkLeftovers = listOf("car-3d", "car-walk", "car-builds.json")

suspend fun deleteWalkLeftovers(filesDir: File) = walkLeftovers.forEach { deleteFolder(File(filesDir, it)) }

private suspend fun deleteIfThere(file: File) {
    withContext(Dispatchers.IO) { Files.deleteIfExists(file.toPath()) }
}

suspend fun deleteFolder(folder: File) {
    withContext(Dispatchers.IO) { check(folder.deleteRecursively()) { "$folder not deleted" } }
}
