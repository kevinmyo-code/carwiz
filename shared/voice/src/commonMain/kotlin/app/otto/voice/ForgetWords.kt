package app.otto.voice

import kotlinx.datetime.TimeZone

internal object ForgetWords {
    const val MOST_LISTED = 40
    private const val NO_NOTES_FROM_THIS_CALL = "You also keep no notes from this call, so nothing of it comes back."

    val NO_ACTION = "Nothing was changed: ${ForgetArguments.WHAT} must be one of ${ForgetTarget.entries.joinToString { it.wire }}."
    const val NOTES_UNREADABLE = "Nothing was changed: your notes could not be read right now. Tell the user."
    const val CALLS_UNREADABLE = "Nothing was changed: the past calls could not be read right now. Tell the user."
    const val NO_NOTES = "There is nothing to forget: you have no notes from earlier calls."
    const val NO_CALLS = "There is nothing to delete: no past calls are saved. This call is saved after it ends, and the user can delete it in Past calls then."
    const val ALREADY_GONE = "That note is already gone."
    const val NOT_CHANGED = "Nothing was changed: the phone could not save it. Tell the user."
    const val NOTHING_TO_PUT_BACK = "Nothing to put back: no note was forgotten in this call."
    const val PUT_BACK = "The note is back."
    const val FORGOT_ALL = "Every note is forgotten. $NO_NOTES_FROM_THIS_CALL"
    const val FORGET_ALL_ASK =
        "Nothing is forgotten yet. Tell the user you will forget everything you noted about them and their cars from earlier calls, that it can't be " +
            "undone, and that cars, logbooks, and past calls stay. Ask \"Forget it all?\" Call this again only if they say yes on their next turn."
    const val DELETE_ALL_ASK =
        "Nothing is deleted yet. Tell the user you will delete every past call and any copy on the server, and forget everything you learned from " +
            "them, and that it can't be undone. Ask \"Delete them all?\" Call this again only if they say yes on their next turn."

    fun notes(notes: List<SavedNote>): String =
        "Your notes, numbered. Match what the user asked for, then call this again with its number. If none or several fit, ask the user which.\n" +
            numbered(notes.map { it.words + it.car?.let { car -> " (about the $car)" }.orEmpty() }, "The user can see older ones in Memory.")

    fun calls(calls: List<SavedCall>, zone: TimeZone): String =
        "The past calls, newest first, numbered. Call this again with the number of the one the user means. If none or several fit, ask the user which.\n" +
            numbered(calls.map { named(it, zone) }, "The user can see older ones in Past calls.")

    fun forgot(note: SavedNote): String =
        "Forgotten: ${note.words}. Tell the user in a few words. If it was the wrong one, ${ForgetTarget.PutBack.wire} brings it back. $NO_NOTES_FROM_THIS_CALL"

    fun deleteAsk(call: SavedCall, zone: TimeZone): String =
        "Not deleted yet. Tell the user you will delete ${named(call, zone)}, with any copy on the server and what you learned only from it, and that it " +
            "can't be undone. Ask \"Delete it?\" Call this again with the same number only if they say yes on their next turn."

    fun deleted(outcome: CallsDeleted, what: String): String = when (outcome) {
        CallsDeleted.Done -> "Deleted: $what. $NO_NOTES_FROM_THIS_CALL"
        CallsDeleted.NotesKept -> "Deleted: $what. But the notes from it could not be cleared. Tell the user."
        CallsDeleted.NotDeleted -> "Not deleted: the phone could not delete $what. Tell the user."
        CallsDeleted.StillDeleting -> "Still deleting $what. Say it is being deleted, and that the user can check in Past calls."
    }

    fun named(call: SavedCall, zone: TimeZone): String = "the call of ${CalendarDay.onPhone(call.started, zone)} at ${clock(call, zone)}" + call.car?.let { " about the $it" }.orEmpty()

    private fun clock(call: SavedCall, zone: TimeZone): String = CalendarDay.clockOnPhone(call.started, zone)

    private fun numbered(lines: List<String>, older: String): String =
        lines.take(MOST_LISTED).mapIndexed { at, line -> "${at + 1}. $line" }.joinToString("\n") + if (lines.size > MOST_LISTED) "\n$older" else ""
}
