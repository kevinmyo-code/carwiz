package app.otto.garage

import app.otto.model.DoneBy
import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import app.otto.model.EntryNote
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.Money
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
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
    val intervals: Map<String, IntervalRecord> = emptyMap(),
) {
    fun log(): MaintenanceLog? {
        val read = entries.map { it.entry() ?: return null }
        val skipped = notKnown.entries.associate { (name, at) -> (itemNamed(name) ?: return null) to Instant.fromEpochMilliseconds(at) }
        val set = intervals.entries.associate { (name, interval) -> (itemNamed(name) ?: return null) to (interval.interval() ?: return null) }
        return MaintenanceLog(read, skipped, offeredAt?.let(Instant::fromEpochMilliseconds), set)
    }

    companion object {
        fun of(log: MaintenanceLog) = MaintenanceRecord(
            log.entries.map(ServiceEntryRecord::of),
            log.notKnown.entries.associate { (item, at) -> item.name to at.toEpochMilliseconds() },
            log.offeredAt?.toEpochMilliseconds(),
            log.intervals.entries.associate { (item, interval) -> item.name to IntervalRecord.of(interval) },
        )
    }
}

@Serializable
internal data class IntervalRecord(val miles: Int? = null, val months: Int? = null) {
    fun interval(): ServiceInterval? = ServiceInterval.of(miles?.let(::Miles), months)

    companion object {
        fun of(interval: ServiceInterval) = IntervalRecord(interval.miles?.value, interval.months)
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
    val cost: Long? = null,
    val doneBy: String? = null,
    val note: String? = null,
) {
    fun entry(): ServiceEntry? {
        val done = when {
            doneOn != null -> DoneWhen.On(dayOf(doneOn) ?: return null)
            monthsAgo != null && toldAt != null -> DoneWhen.About(monthsAgo, Instant.fromEpochMilliseconds(toldAt))
            else -> return null
        }
        val from = EntrySource.entries.firstOrNull { it.name == source } ?: return null
        return ServiceEntry(work() ?: return null, done, miles?.let(::Miles), from, details() ?: return null)
    }

    private fun details(): EntryDetails? = EntryDetails(
        cost = cost?.let { Money.ofCents(it) ?: return null },
        doneBy = doneBy?.let { DoneBy.of(it) ?: return null },
        note = note?.let { EntryNote.of(it) ?: return null },
    )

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
                cost = entry.details.cost?.cents,
                doneBy = entry.details.doneBy?.text,
                note = entry.details.note?.text,
            )
        }
    }
}

internal fun ServiceEntry.savesAs(other: ServiceEntry): Boolean = ServiceEntryRecord.of(this) == ServiceEntryRecord.of(other)

private fun dayOf(doneOn: JsonPrimitive): LocalDate? =
    if (doneOn.isString) writtenDay(doneOn.content) else doneOn.longOrNull?.let(::dayFromMidnightUtcMillis)

private fun writtenDay(text: String): LocalDate? = try {
    LocalDate.parse(text)
} catch (_: IllegalArgumentException) {
    null
}

private fun dayFromMidnightUtcMillis(millis: Long): LocalDate = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date

internal fun itemNamed(name: String): ServiceItem? = ServiceItem.entries.firstOrNull { it.name == name }
