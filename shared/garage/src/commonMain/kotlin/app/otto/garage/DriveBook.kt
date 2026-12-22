package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

data class DrivesRead(val drives: List<RecordedDrive>, val unreadable: Int)

class DriveBook(private val files: DriveFiles, private val log: DebugLog = DebugLog.Off) {
    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Mutex()
    private val forgotten = mutableSetOf<CarId>()

    suspend fun save(drive: RecordedDrive) = locked {
        if (drive.car in forgotten) return@locked log("a drive of a deleted car was not saved")
        files.write(DriveName.of(drive.car, drive.started).text, json.encodeToString(DriveRecord.of(drive)))
    }

    suspend fun prune(keepFrom: Instant) = locked {
        val old = named().filter { it.started < keepFrom }
        old.forEach { files.delete(it.text) }
        if (old.isNotEmpty()) log("${old.size} drives older than $KEPT_FOR deleted")
    }

    suspend fun forget(car: CarId) = locked {
        forgotten += car
        named().filter { it.isOf(car) }.forEach { files.delete(it.text) }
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

    companion object {
        val KEPT_FOR = 30.days
    }
}
