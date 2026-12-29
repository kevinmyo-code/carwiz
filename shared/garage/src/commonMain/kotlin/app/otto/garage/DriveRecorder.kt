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
    private val onAdapter: CarOnAdapter,
    private val kept: suspend (CarId) -> Boolean,
    private val now: () -> Instant,
    private val drove: suspend (RecordedDrive) -> Unit,
    private val log: DebugLog = DebugLog.Off,
) {
    private var tape: DriveTape? = null

    suspend fun started(at: ComparableTimeMark) {
        tape = DriveTape(now(), at).also { it.follow(onAdapter.driveCar(), onAdapter.visit, at) }
    }

    suspend fun heard(reading: DriveReading, at: ComparableTimeMark) {
        val current = tape ?: return
        val wrongCar = current.follow(onAdapter.driveCar(), onAdapter.visit, at)
        current.hear(reading, at)
        if (wrongCar != null) return moveFrom(wrongCar, current, at)
        if (current.savedBefore(at)) return
        current.saved(at)
        save(current)
    }

    private suspend fun moveFrom(wrongCar: CarId, current: DriveTape, at: ComparableTimeMark) {
        log("the drive moves to the car the adapter turned out to be in")
        val whole = current.drive()?.of(wrongCar) ?: return
        val rest = current.ofThisVisit().also { it.saved(at) }
        if (rest.drive() != null && !save(rest)) return
        tape = rest
        val own = current.beforeThisVisit()?.of(wrongCar)
        saving {
            if (own == null) book.forget(whole) else book.save(own, kept)
            drove(own ?: whole.withoutReadings())
        }
    }

    suspend fun ended() {
        val current = tape ?: return
        tape = null
        save(current)
    }

    private suspend fun save(current: DriveTape): Boolean {
        val heard = current.drive() ?: return false
        current.newCar?.let { vin ->
            onAdapter.waits(vin, heard)
            return true
        }
        val drive = heard.of(current.car ?: return false.also { log("drive not saved: the link reads no car of the garage") })
        return saving {
            book.save(drive, kept)
            drove(if (current.isInAnotherCar) drive.withoutReadings() else drive)
        }
    }

    private fun RecordedDrive.withoutReadings() = copy(readings = emptyMap())

    private suspend fun saving(work: suspend () -> Unit): Boolean = try {
        work()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log("drive not saved: ${e::class.simpleName} ${e.message}")
        false
    }

    private fun log(message: String) = log.write(LogTopic.Live, message)

    companion object {
        val RECORDED: Set<LivePid> = DriveRules.WATCHED + LivePid.ControlModuleVoltage
        val SAVE_EVERY = 2.minutes
    }
}
