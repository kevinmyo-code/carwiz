package app.otto.ui

import androidx.annotation.StringRes
import app.otto.R
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

val FAILURE_SHOWN_FOR = 4.seconds

enum class PastCallsNotice(@StringRes val text: Int, val shownFor: Duration) {
    Saved(R.string.call_saved, 2_600.milliseconds),
    NotSaved(R.string.call_not_saved, FAILURE_SHOWN_FOR),
    CallNotDeleted(R.string.call_not_deleted, FAILURE_SHOWN_FOR),
    CallsNotDeleted(R.string.calls_not_deleted, FAILURE_SHOWN_FOR),
    CallNotesNotCleared(R.string.call_notes_not_cleared, FAILURE_SHOWN_FOR),
    CallsNotesNotCleared(R.string.calls_notes_not_cleared, FAILURE_SHOWN_FOR),
}

data class PastCallsToast(val id: Long, val notice: PastCallsNotice)
