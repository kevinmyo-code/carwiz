package app.otto.privacy

import app.otto.garage.DriveBook
import app.otto.garage.SavedGarage
import app.otto.garage.SavedHold
import app.otto.log.AndroidDebugLog
import app.otto.obd.LogTopic
import app.otto.storage.CarPhotoFolder
import app.otto.storage.SetAsideFolder
import app.otto.voice.CallHistory
import app.otto.voice.CallMemory
import java.io.File
import java.nio.file.Files
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SavedPhoneData(
    private val letGo: suspend () -> Unit,
    private val garage: SavedGarage,
    private val hold: SavedHold,
    private val garageCopies: SetAsideFolder,
    private val history: CallHistory,
    private val memory: CallMemory,
    private val log: AndroidDebugLog,
    private val sharedLog: File,
    private val sharedLogbooks: File,
    private val cameraPhoto: File,
    private val carPhotos: CarPhotoFolder,
    private val drives: DriveBook,
    private val forgetAccount: suspend () -> Unit,
) : PhoneData {
    private val steps: List<Pair<String, suspend () -> Unit>> = listOf(
        "adapter link" to { letGo() },
        "held adapter" to { hold.write(null) },
        "garage" to { garage.erase() },
        "garage copies" to { garageCopies.dropAll() },
        "memory" to { check(memory.wipe()) { "memory not deleted" } },
        "past calls" to { check(history.deleteAll()) { "past calls not deleted" } },
        "shared debug log" to { deleteIfThere(sharedLog) },
        "shared logbooks" to { deleteFolder(sharedLogbooks) },
        "camera photo" to { deleteIfThere(cameraPhoto) },
        "car photos" to { carPhotos.removeAll() },
        "drives" to { drives.forgetAll() },
        "account" to { forgetAccount() },
        "debug log" to { log.clear() },
    )

    override suspend fun delete(): Boolean {
        val failed = steps.mapNotNull { (name, step) -> attempt(name, step) }
        if (failed.isNotEmpty()) log.write(LogTopic.Garage, "delete my data: not deleted: ${failed.joinToString()}")
        return failed.isEmpty()
    }

    private suspend fun deleteIfThere(file: File) {
        withContext(Dispatchers.IO) { Files.deleteIfExists(file.toPath()) }
    }

    private suspend fun deleteFolder(folder: File) {
        withContext(Dispatchers.IO) { check(folder.deleteRecursively()) { "$folder not deleted" } }
    }

    private suspend fun attempt(name: String, step: suspend () -> Unit): String? = try {
        step()
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        "$name (${e::class.simpleName})"
    }
}
