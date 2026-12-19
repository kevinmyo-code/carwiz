package app.otto.garage

import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull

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
    val item: String? = null,
    val description: String? = null,
    val source: String,
    val doneOn: JsonPrimitive? = null,
    val monthsAgo: Int? = null,
    val toldAt: Long? = null,
    val miles: Int? = null,
) {
    fun entry(): ServiceEntry? {
        val done = when {
            doneOn != null -> DoneWhen.On(dayOf(doneOn) ?: return null)
            monthsAgo != null && toldAt != null -> DoneWhen.About(monthsAgo, Instant.fromEpochMilliseconds(toldAt))
            else -> return null
        }
        val from = EntrySource.entries.firstOrNull { it.name == source } ?: return null
        return ServiceEntry(work() ?: return null, done, miles?.let(::Miles), from)
    }

    private fun work(): ServiceWork? = when {
        item != null && description == null -> itemNamed(item)?.let(ServiceWork::Listed)
        item == null && description != null -> ServiceWork.Described.of(description)
        else -> null
    }

    companion object {
        fun of(entry: ServiceEntry): ServiceEntryRecord {
            val on = entry.done as? DoneWhen.On
            val about = entry.done as? DoneWhen.About
            return ServiceEntryRecord(
                item = (entry.work as? ServiceWork.Listed)?.item?.name,
                description = (entry.work as? ServiceWork.Described)?.text,
                source = entry.source.name,
                doneOn = on?.let { JsonPrimitive(it.day.toString()) },
                monthsAgo = about?.monthsAgo,
                toldAt = about?.toldAt?.toEpochMilliseconds(),
                miles = entry.mileage?.value,
            )
        }
    }
}

private fun dayOf(doneOn: JsonPrimitive): LocalDate? =
    if (doneOn.isString) writtenDay(doneOn.content) else doneOn.longOrNull?.let(::dayFromMidnightUtcMillis)

private fun writtenDay(text: String): LocalDate? = try {
    LocalDate.parse(text)
} catch (_: IllegalArgumentException) {
    null
}

private fun dayFromMidnightUtcMillis(millis: Long): LocalDate = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date

private fun itemNamed(name: String): ServiceItem? = ServiceItem.entries.firstOrNull { it.name == name }
