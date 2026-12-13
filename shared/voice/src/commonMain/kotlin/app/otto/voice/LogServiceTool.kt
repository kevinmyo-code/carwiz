package app.otto.voice

import app.otto.model.EntrySource
import app.otto.model.ServiceEntry
import app.otto.model.Units
import kotlin.time.Instant

internal object LogServiceTool {
    suspend fun log(arguments: Map<String, String>, book: MaintenanceBook, units: Units, now: Instant): String =
        when (val heard = ServiceArguments.heard(arguments, units, now)) {
            is HeardService.NotUnderstood -> heard.parts.joinToString("; ", "Nothing was saved. Not understood: ", ".")
            HeardService.NoTime -> with(ServiceArguments) { "Nothing was saved. Send $DONE_ON or $MONTHS_AGO, or $NOT_KNOWN true if the user does not know." }
            is HeardService.NotKnown -> saved(book.notKnown(heard.item)) {
                "Noted that the user does not know or skipped the ${ServiceWords.spoken(heard.item)}. Do not ask about it again in this call."
            }
            is HeardService.Done -> done(heard, book)
        }

    private suspend fun done(heard: HeardService.Done, book: MaintenanceBook): String {
        val words = ServiceWords.toldNow(heard.item, heard.done, heard.saidMileage)
        if (!heard.confirmed) {
            return "Not saved yet. Read the entry back to the user: $words. Ask whether it is right. " +
                "If they confirm it, send it again with ${ServiceArguments.CONFIRMED} true."
        }
        val entry = ServiceEntry(heard.item, heard.done, heard.mileage, EntrySource.Call)
        return saved(book.log(entry)) { "Saved to the maintenance log: $words." }
    }

    private inline fun saved(logged: Logged, said: () -> String): String = when (logged) {
        Logged.Saved -> said()
        Logged.NoCar -> "Not saved: the user has no car in the garage yet. Save the car's details first."
    }
}
