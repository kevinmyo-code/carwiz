package app.otto.garage

import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
internal data class MaintenanceRecord(
    val entries: List<ServiceEntryRecord> = emptyList(),
    val notKnown: Map<String, Long> = emptyMap(),
    val offeredAt: Long? = null,
) {
    fun log(): MaintenanceLog? {
        val read = entries.map { it.entry() ?: return null }
        val skipped = notKnown.entries.associate { (name, at) -> (itemNamed(name) ?: return null) to Instant.fromEpochMilliseconds(at) }
        return MaintenanceLog(read, skipped, offeredAt?.let(Instant::fromEpochMilliseconds))
    }

    companion object {
        fun of(log: MaintenanceLog) = MaintenanceRecord(
            log.entries.map(ServiceEntryRecord::of),
            log.notKnown.entries.associate { (item, at) -> item.name to at.toEpochMilliseconds() },
            log.offeredAt?.toEpochMilliseconds(),
        )
    }
}

@Serializable
internal data class ServiceEntryRecord(
    val item: String,
    val source: String,
    val doneOn: Long? = null,
    val monthsAgo: Int? = null,
    val toldAt: Long? = null,
    val miles: Int? = null,
) {
    fun entry(): ServiceEntry? {
        val done = when {
            doneOn != null -> DoneWhen.On(Instant.fromEpochMilliseconds(doneOn))
            monthsAgo != null && toldAt != null -> DoneWhen.About(monthsAgo, Instant.fromEpochMilliseconds(toldAt))
            else -> return null
        }
        val from = EntrySource.entries.firstOrNull { it.name == source } ?: return null
        return ServiceEntry(itemNamed(item) ?: return null, done, miles?.let(::Miles), from)
    }

    companion object {
        fun of(entry: ServiceEntry): ServiceEntryRecord {
            val on = entry.done as? DoneWhen.On
            val about = entry.done as? DoneWhen.About
            return ServiceEntryRecord(
                item = entry.item.name,
                source = entry.source.name,
                doneOn = on?.day?.toEpochMilliseconds(),
                monthsAgo = about?.monthsAgo,
                toldAt = about?.toldAt?.toEpochMilliseconds(),
                miles = entry.mileage?.value,
            )
        }
    }
}

private fun itemNamed(name: String): ServiceItem? = ServiceItem.entries.firstOrNull { it.name == name }
