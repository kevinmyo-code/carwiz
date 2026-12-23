package app.otto.ios

import app.otto.graph.EraseStep
import app.otto.graph.OwnFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.Foundation.NSURLCache

internal fun iphoneFiles(garageCopy: FoundationUnreadableCopy, shared: SharedFiles, carPhotos: CarPhotos, car3d: Phone3dParts, log: IphoneDebugLog) = OwnFiles(
    listOf(
        EraseStep("garage copies", garageCopy::drop),
        onDisk("shared debug log", shared::eraseDebugLog),
        onDisk("shared PDFs", shared::erasePdfs),
        onDisk("car photos", carPhotos::removeAll),
        EraseStep("3D car builds", car3d.builds::forgetAll),
        EraseStep("3D cars", car3d.models::removeAll),
        EraseStep("walks around the cars", car3d.walks::removeAll),
        onDisk("web answers") { NSURLCache.sharedURLCache.removeAllCachedResponses() },
    ),
    clearDebugLog = log::clear,
)

private fun onDisk(name: String, erase: () -> Unit) = EraseStep(name) { withContext(Dispatchers.IO) { erase() } }
