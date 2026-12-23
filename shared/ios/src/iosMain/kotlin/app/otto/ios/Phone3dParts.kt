package app.otto.ios

import app.otto.backend.BackendCarBuilds
import app.otto.backend.BearerCalls
import app.otto.backend.BuilderDesk
import app.otto.backend.Http
import app.otto.backend.InstallToken
import app.otto.backend.NoCarBuilds
import app.otto.garage.CarLeftover
import app.otto.garage.model3d.Car3dFolder
import app.otto.garage.model3d.Car3dShelf
import app.otto.garage.model3d.CarBuildFolder
import app.otto.garage.model3d.CarBuilds
import app.otto.garage.walk.CarWalkFolder
import app.otto.garage.walk.CarWalking
import app.otto.model.CarId
import app.otto.obd.DebugLog
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import okio.FileSystem
import okio.Path.Companion.toPath
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSystemFreeSize
import platform.Foundation.NSNumber

internal class Phone3dParts(http: Http, install: InstallToken?, backendUrl: String, scope: CoroutineScope, log: DebugLog) {
    private val folder = PhoneFolder.unbackedUp("3d").apply { ready() }
    private val root = folder.path.toPath()
    val models = Car3dFolder(root, FileSystem.SYSTEM, Dispatchers.IO)
    val walks = CarWalkFolder(root, FileSystem.SYSTEM, Dispatchers.IO, ::freeBytes)
    val builds = CarBuilds(
        install?.let { BackendCarBuilds(BearerCalls(http, it), backendUrl, log) } ?: NoCarBuilds,
        BuilderDesk(http, FoundationFileTransfers(), log),
        CarBuildFolder(root, FileSystem.SYSTEM, walks, models, Dispatchers.IO),
        scope,
    )
    val shelf = Car3dShelf(models, builds, scope)
    val walking = CarWalking(walks, scope, builds::forget, builds::photographed)
    val leftovers: Map<CarLeftover, suspend (CarId) -> Unit> = mapOf(
        CarLeftover.Model3d to { car -> shelf.remove(car) },
        CarLeftover.Walk to { car -> builds.forget(car).also { walks.remove(car) } },
    )

    @OptIn(ExperimentalForeignApi::class)
    private fun freeBytes(): Long =
        (NSFileManager.defaultManager.attributesOfFileSystemForPath(folder.path, error = null)?.get(NSFileSystemFreeSize) as? NSNumber)?.longLongValue ?: 0
}
