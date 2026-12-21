package app.otto.ui

import androidx.annotation.StringRes
import app.otto.R
import app.otto.voice.PastCallsNotice

@get:StringRes
val PastCallsNotice.text: Int
    get() = when (this) {
        PastCallsNotice.Saved -> R.string.call_saved
        PastCallsNotice.NotSaved -> R.string.call_not_saved
        PastCallsNotice.CallNotDeleted -> R.string.call_not_deleted
        PastCallsNotice.CallsNotDeleted -> R.string.calls_not_deleted
        PastCallsNotice.CallNotesNotCleared -> R.string.call_notes_not_cleared
        PastCallsNotice.CallsNotesNotCleared -> R.string.calls_notes_not_cleared
        PastCallsNotice.RatingNotSaved -> R.string.rating_not_saved
    }
