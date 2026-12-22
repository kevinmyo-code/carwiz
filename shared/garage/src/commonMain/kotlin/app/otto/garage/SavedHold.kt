package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

internal data class SavedLink(val adapter: NearbyAdapter, val lastRead: CarId?)

class SavedHold(private val file: TextFile, private val log: DebugLog = DebugLog.Off) {
    @Serializable
    private data class HoldRecord(val address: String, val name: String? = null, val lastRead: LastReadRecord? = null)

    @Serializable
    private data class LastReadRecord(val car: String? = null)

    private val writing = Mutex()

    suspend fun read(): NearbyAdapter? = readLink()?.adapter

    internal suspend fun readLink(): SavedLink? {
        val text = file.read()?.takeIf { it.isNotBlank() } ?: return null
        val record = try {
            Json.decodeFromString<HoldRecord>(text)
        } catch (e: SerializationException) {
            log.write(LogTopic.Ble, "held adapter not restored, unreadable: ${e.message}")
            return null
        }
        return SavedLink(NearbyAdapter(record.address, record.name), record.lastRead?.car?.let(::CarId))
    }

    suspend fun write(adapter: NearbyAdapter?) = write(adapter, lastRead = null)

    internal suspend fun write(adapter: NearbyAdapter?, lastRead: CarId?) {
        val text = adapter?.let { Json.encodeToString(HoldRecord(it.address, it.name, lastRead?.let { car -> LastReadRecord(car.value) })) }.orEmpty()
        writing.withLock { if (file.read().orEmpty() != text) file.write(text) }
    }

    internal suspend fun tryWrite(adapter: NearbyAdapter?, lastRead: CarId?): Boolean = try {
        write(adapter, lastRead)
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write(LogTopic.Ble, "held adapter not saved: ${e::class.simpleName} ${e.message}")
        false
    }
}
