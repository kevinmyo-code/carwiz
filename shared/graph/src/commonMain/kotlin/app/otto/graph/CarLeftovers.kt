package app.otto.graph

import app.otto.garage.DriveBook
import app.otto.model.CarId
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import app.otto.voice.CallMemory
import kotlinx.coroutines.CancellationException

internal class CarLeftovers(
    private val memory: CallMemory,
    private val drives: DriveBook,
    private val removePhoto: suspend (CarId) -> Unit,
    private val log: DebugLog,
) {
    suspend fun forget(car: CarId) {
        attempt("notes") { check(memory.forgetCar(car)) { "the notes were not saved" } }
        attempt("drives") { drives.forget(car) }
        attempt("photo") { removePhoto(car) }
    }

    private suspend fun attempt(what: String, forget: suspend () -> Unit) = try {
        forget()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write(LogTopic.Garage, "$what of a car that sync removed not forgotten: ${e::class.simpleName}")
    }
}
