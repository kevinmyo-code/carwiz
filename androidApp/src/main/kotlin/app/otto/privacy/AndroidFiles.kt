package app.otto.privacy

import app.otto.ble.DongleCompanion
import app.otto.garage.model3d.Car3dShelf
import app.otto.garage.model3d.CarBuilds
import app.otto.garage.walk.CarWalkFolder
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
    car3dShelf: Car3dShelf,
    carWalks: CarWalkFolder,
    carBuilds: CarBuilds,
    companion: DongleCompanion,
    log: AndroidDebugLog,
) = OwnFiles(
    listOf(
        EraseStep("garage copies", garageCopies::dropAll),
        EraseStep("shared debug log") { deleteIfThere(sharedLog) },
        EraseStep("shared PDFs") { deleteFolder(sharedPdfs) },
        EraseStep("camera photo") { deleteIfThere(cameraPhoto) },
        EraseStep("car photos", carPhotos::removeAll),
        EraseStep("3D car builds", carBuilds::forgetAll),
        EraseStep("3D cars", car3dShelf::removeAll),
        EraseStep("walks around the cars", carWalks::removeAll),
        EraseStep("half-written files") { withContext(Dispatchers.IO) { filesDir.deleteNewCopies() } },
        EraseStep("companion dongle") { withContext(Dispatchers.Main.immediate) { companion.keepOnly(null) } },
    ),
    clearDebugLog = log::clear,
)

private suspend fun deleteIfThere(file: File) {
    withContext(Dispatchers.IO) { Files.deleteIfExists(file.toPath()) }
}

private suspend fun deleteFolder(folder: File) {
    withContext(Dispatchers.IO) { check(folder.deleteRecursively()) { "$folder not deleted" } }
}
