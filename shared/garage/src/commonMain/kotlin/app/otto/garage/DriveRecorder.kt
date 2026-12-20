package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DebugLog
import app.otto.obd.LivePid
import app.otto.obd.LogTopic
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class DriveRecorder(
    private val book: DriveBook,
    private val linkedCar: () -> CarId?,
    private val kept: suspend (CarId) -> Boolean,
    private val now: () -> Instant,
    private val log: DebugLog = DebugLog.Off,
) {
    private var tape: DriveTape? = null

    suspend fun started(at: ComparableTimeMark) {
        val started = now()
        attempt("old drives not deleted") { book.prune(started - DriveBook.KEPT_FOR) }
        tape = DriveTape(started, at).also { it.car = linkedCar() }
    }

    suspend fun heard(reading: DriveReading, at: ComparableTimeMark) {
        val current = tape ?: return
        if (current.car == null) current.car = linkedCar()
        current.hear(reading, at)
        if (current.savedBefore(at)) return
        current.saved(at)
        save(current)
    }

    suspend fun ended() {
        val current = tape ?: return
        tape = null
        save(current)
    }

    private suspend fun save(current: DriveTape) {
        val car = current.car ?: return log("drive not saved: the link reads no car of the garage")
        if (!kept(car)) return log("drive not saved: its car is no longer in the garage")
        val drive = current.drive(car) ?: return
        attempt("drive not saved") { book.save(drive) }
    }

    private suspend fun attempt(failure: String, work: suspend () -> Unit) {
        try {
            work()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log("$failure: ${e::class.simpleName} ${e.message}")
        }
    }

    private fun log(message: String) = log.write(LogTopic.Live, message)

    companion object {
        val RECORDED: Set<LivePid> = DriveRules.WATCHED + LivePid.ControlModuleVoltage
        val SAVE_EVERY = 2.minutes
    }
}
