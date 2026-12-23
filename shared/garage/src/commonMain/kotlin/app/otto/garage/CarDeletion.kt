package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

enum class CarLeftover { Notes, Drives, Photo, Model3d, Walk, Reports }

class CarDeletion(
    private val saved: SavedGarage,
    private val drives: DriveBook,
    private val forgetNotes: suspend (CarId) -> Boolean,
    private val appFiles: Map<CarLeftover, suspend (CarId) -> Unit>,
    private val log: DebugLog = DebugLog.Off,
) {
    suspend fun delete(car: CarId): Set<CarLeftover> = withContext(NonCancellable) {
        saved.update { it.delete(car) }
        forgetLeftovers(car)
    }

    suspend fun forgetLeftovers(car: CarId): Set<CarLeftover> = listOfNotNull(
        kept(CarLeftover.Notes) { check(forgetNotes(car)) { "the notes were not saved" } },
        kept(CarLeftover.Drives) { drives.forget(car) },
    ).toSet() + appFiles.mapNotNull { (file, remove) -> kept(file) { remove(car) } }

    private suspend fun kept(leftover: CarLeftover, forget: suspend () -> Unit): CarLeftover? = try {
        forget()
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write(LogTopic.Garage, "a deleted car's ${leftover.name.lowercase()} not removed: ${e::class.simpleName} ${e.message}")
        leftover
    }
}
