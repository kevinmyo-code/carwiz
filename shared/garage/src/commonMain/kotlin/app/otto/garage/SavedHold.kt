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

internal data class SavedLink(val adapter: NearbyAdapter?, val lastRead: CarId?, val others: List<DongleRead> = emptyList())

class SavedHold(private val file: TextFile, private val log: DebugLog = DebugLog.Off) {
    @Serializable
    private data class HoldRecord(val address: String? = null, val name: String? = null, val lastRead: LastReadRecord? = null, val others: List<OtherRecord> = emptyList())

    @Serializable
    private data class OtherRecord(val address: String, val name: String? = null, val car: String, val standsBy: Boolean = true)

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
        return SavedLink(record.address?.let { NearbyAdapter(it, record.name) }, record.lastRead?.car?.let(::CarId), record.others.map { DongleRead(NearbyAdapter(it.address, it.name), CarId(it.car), it.standsBy) })
    }

    suspend fun write(adapter: NearbyAdapter?) = write(adapter, lastRead = null)

    internal suspend fun write(adapter: NearbyAdapter?, lastRead: CarId?, others: List<DongleRead> = emptyList()) {
        val known = others.mapNotNull(::recordOf)
        val text = if (adapter == null && known.isEmpty()) "" else Json.encodeToString(HoldRecord(adapter?.address, adapter?.name, lastRead?.let { LastReadRecord(it.value) }, known))
        writing.withLock { if (file.read().orEmpty() != text) file.write(text) }
    }

    internal suspend fun tryWrite(adapter: NearbyAdapter?, lastRead: CarId?, others: List<DongleRead>): Boolean = try {
        write(adapter, lastRead, others)
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write(LogTopic.Ble, "held adapter not saved: ${e::class.simpleName} ${e.message}")
        false
    }

    private fun recordOf(read: DongleRead): OtherRecord? = read.adapter?.let { OtherRecord(it.address, it.name, read.car.value, read.standsBy) }
}
