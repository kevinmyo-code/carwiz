package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

internal data class SavedLink(val adapter: NearbyAdapter, val lastRead: LastRead)

class SavedHold(private val file: TextFile, private val log: DebugLog = DebugLog.Off) {
    @Serializable
    private data class HoldRecord(val address: String, val name: String? = null, val lastRead: LastReadRecord? = null)

    @Serializable
    private data class LastReadRecord(val car: String? = null)

    suspend fun read(): NearbyAdapter? = readLink()?.adapter

    internal suspend fun readLink(): SavedLink? {
        val text = file.read()?.takeIf { it.isNotBlank() } ?: return null
        val record = try {
            Json.decodeFromString<HoldRecord>(text)
        } catch (e: SerializationException) {
            log.write(LogTopic.Ble, "held adapter not restored, unreadable: ${e.message}")
            return null
        }
        return SavedLink(NearbyAdapter(record.address, record.name), record.lastRead.car())
    }

    suspend fun write(adapter: NearbyAdapter?) = write(adapter, LastRead.Unknown)

    internal suspend fun write(adapter: NearbyAdapter?, lastRead: LastRead) {
        file.write(adapter?.let { Json.encodeToString(HoldRecord(it.address, it.name, lastRead.record())) } ?: "")
    }

    private fun LastReadRecord?.car(): LastRead = when {
        this == null -> LastRead.Unknown
        car == null -> LastRead.Unclaimed
        else -> LastRead.Own(CarId(car))
    }

    private fun LastRead.record(): LastReadRecord? = when (this) {
        LastRead.Unknown -> null
        LastRead.Unclaimed -> LastReadRecord()
        is LastRead.Own -> LastReadRecord(car.value)
    }
}
