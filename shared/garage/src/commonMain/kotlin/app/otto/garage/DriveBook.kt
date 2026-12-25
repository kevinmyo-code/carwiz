package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.time.Instant
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

data class DrivesRead(val drives: List<RecordedDrive>, val unreadable: Int)

class DriveBook(private val files: DriveFiles, private val log: DebugLog = DebugLog.Off) {
    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Mutex()

    suspend fun save(drive: RecordedDrive, kept: suspend (CarId) -> Boolean = { true }) = locked {
        if (!kept(drive.car)) return@locked log("drive not saved: its car is no longer in the garage")
        files.write(DriveName.of(drive.car, drive.started).text, json.encodeToString(DriveRecord.of(drive)))
    }

    suspend fun forget(car: CarId) = locked {
        named().filter { it.isOf(car) }.forEach { files.delete(it.text) }
    }

    internal suspend fun forget(drive: RecordedDrive) = locked { files.delete(DriveName.of(drive.car, drive.started).text) }

    internal suspend fun move(handover: Handover) = locked {
        named().filter { it.isOf(handover.from) }.forEach { name ->
            val drive = read(name)?.getOrNull()?.takeIf(handover::covers) ?: return@forEach
            files.write(DriveName.of(handover.to, drive.started).text, json.encodeToString(DriveRecord.of(drive.copy(car = handover.to))))
            files.delete(name.text)
        }
    }

    suspend fun forgetAll() = locked {
        files.names().forEach { files.delete(it) }
    }

    suspend fun startTimes(car: CarId): List<Instant> = locked { named().filter { it.isOf(car) }.map(DriveName::started).sorted() }

    suspend fun drives(car: CarId, startedFrom: Instant, startedBefore: Instant): DrivesRead = locked {
        val names = started(car, startedFrom, startedBefore)
        val read = names.map { read(it) }
        DrivesRead(read.mapNotNull { it?.getOrNull() }, read.count { it?.isFailure == true })
    }

    suspend fun <T : Any> newest(car: CarId, startedFrom: Instant, startedBefore: Instant, wanted: (RecordedDrive) -> T?): T? = locked {
        started(car, startedFrom, startedBefore).asReversed().firstNotNullOfOrNull { name -> read(name)?.getOrNull()?.let(wanted) }
    }

    private suspend fun started(car: CarId, from: Instant, before: Instant): List<DriveName> =
        named().filter { it.isOf(car) && it.started >= from && it.started < before }.sortedBy(DriveName::started)

    private suspend fun read(name: DriveName): Result<RecordedDrive>? = files.read(name.text)?.let(::parsed)

    private fun parsed(text: String): Result<RecordedDrive> = try {
        Result.success(json.decodeFromString<DriveRecord>(text).drive())
    } catch (e: SerializationException) {
        log("a drive file was not read: ${e.message}")
        Result.failure(e)
    }

    private suspend fun named(): List<DriveName> = files.names().mapNotNull(DriveName::parse)

    private suspend inline fun <T> locked(work: () -> T): T = lock.withLock { work() }

    private fun log(message: String) = log.write(LogTopic.Garage, message)
}
