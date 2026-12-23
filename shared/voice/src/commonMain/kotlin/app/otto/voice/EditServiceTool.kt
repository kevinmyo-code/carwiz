package app.otto.voice

import app.otto.model.ServiceEntry
import app.otto.model.Units
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

internal object EditServiceTool {
    suspend fun edit(
        arguments: Map<String, String>,
        log: List<ServiceEntry>?,
        book: MaintenanceBook,
        details: CarDetailsBook,
        units: Units,
        now: Instant,
        zone: TimeZone,
    ): ToolAnswer =
        when (val heard = ServiceArguments.edited(arguments, units, now, zone)) {
            is HeardEdit.NotUnderstood -> ToolAnswer.Told("Nothing was changed. ${LogbookWords.notUnderstood(heard.parts)}")
            is HeardEdit.Change -> NumberedEntry.of(log, heard.number)?.let { change(it, heard, book, details, units, zone) }
                ?: ToolAnswer.Told("Nothing was changed: ${LogbookWords.missing(log, heard.number)}")
        }

    private suspend fun change(target: NumberedEntry, heard: HeardEdit.Change, book: MaintenanceBook, details: CarDetailsBook, units: Units, zone: TimeZone): ToolAnswer {
        val was = target.entry
        val changed = was.copy(
            work = heard.work ?: was.work,
            done = heard.done ?: was.done,
            mileage = heard.mileage?.miles ?: was.mileage,
            details = heard.details.orElse(was.details),
        )
        val doubt = if (heard.confirmed) null else EntryDoubt.ofMileage(heard.mileage, changed.done, details, units, zone)
        if (doubt != null) return EntryDoubt.held(doubt, ServiceWords.logged(changed, units, zone))
        return ToolAnswer.Told(LogbookWords.told(book.edit(target, changed), "changed") { LogbookWords.edited(target.copy(entry = changed), units, zone) })
    }
}
