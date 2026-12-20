package app.otto.voice

import app.otto.model.ServiceEntry
import app.otto.model.Units
import kotlinx.datetime.TimeZone

internal object LogbookWords {
    fun listed(numbered: NumberedEntry, units: Units, zone: TimeZone): String = "#${numbered.number} ${ServiceWords.logged(numbered.entry, units, zone)}"

    fun notUnderstood(parts: List<String>): String = parts.joinToString("; ", "Not understood: ", ".")

    fun missing(log: List<ServiceEntry>?, number: Int): String = when {
        log.isNullOrEmpty() -> "this car has no maintenance log entries."
        else -> "the maintenance log has no entry #$number. Its entries are numbered #1 to #${log.size} in the car facts."
    }

    inline fun told(change: LogChange, verb: String, saved: () -> String): String = when (change) {
        LogChange.Saved -> saved()
        LogChange.NoCar -> "Nothing was $verb: the user has no car in the garage."
        LogChange.Moved -> "Nothing was $verb: the maintenance log changed since you read it. Find the entry again in the car facts and send its number now."
    }

    fun edited(numbered: NumberedEntry, units: Units, zone: TimeZone): String =
        "Changed entry #${numbered.number} in the maintenance log. It now reads: ${ServiceWords.logged(numbered.entry, units, zone)}. Tell the user what it says now."

    fun deleteAsk(numbered: NumberedEntry, units: Units, zone: TimeZone): String =
        "Not deleted yet. Read the entry back to the user, ${ServiceWords.logged(numbered.entry, units, zone)}, and ask \"Delete it?\" in a turn " +
            "of its own. Call ${OttoTool.DeleteService.toolName} again with this entry only if the user says yes on their next turn."

    fun deleted(numbered: NumberedEntry, units: Units, zone: TimeZone): String =
        "Deleted from the maintenance log: ${ServiceWords.logged(numbered.entry, units, zone)}. The entries after it moved down one number in the car facts."
}
