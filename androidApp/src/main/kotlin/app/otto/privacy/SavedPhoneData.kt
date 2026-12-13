package app.otto.privacy

import app.otto.garage.Garage
import app.otto.garage.SavedGarage
import app.otto.garage.SavedHold
import app.otto.log.AndroidDebugLog
import app.otto.obd.LogTopic
import app.otto.storage.SetAsideFolder
import app.otto.voice.CallHistory
import java.io.File
import java.nio.file.Files
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SavedPhoneData(
    private val disconnect: () -> Unit,
    private val garage: SavedGarage,
    private val hold: SavedHold,
    private val garageCopies: SetAsideFolder,
    private val history: CallHistory,
    private val log: AndroidDebugLog,
    private val sharedLog: File,
) : PhoneData {
    private val steps: List<Pair<String, suspend () -> Unit>> = listOf(
        "held adapter" to { hold.write(null) },
        "garage" to {
            garage.update { Garage() }
            garage.dismissProblems()
        },
        "garage copies" to { garageCopies.dropAll() },
        "past calls" to { check(history.deleteAll()) { "past calls not deleted" } },
        "debug log" to { log.clear() },
        "shared debug log" to { withContext(Dispatchers.IO) { Files.deleteIfExists(sharedLog.toPath()) } },
    )

    override suspend fun delete(): Boolean {
        disconnect()
        return steps.map { (name, step) -> attempt(name, step) }.all { it }
    }

    private suspend fun attempt(name: String, step: suspend () -> Unit): Boolean = try {
        step()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write(LogTopic.Garage, "delete my data: $name not deleted: ${e::class.simpleName}")
        false
    }
}
