package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

val TOAST_SHOWN_FOR = 2_600.milliseconds

val FAILURE_SHOWN_FOR = 4.seconds

enum class PastCallsNotice(val shownFor: Duration) {
    Saved(TOAST_SHOWN_FOR),
    NotSaved(FAILURE_SHOWN_FOR),
    CallNotDeleted(FAILURE_SHOWN_FOR),
    CallsNotDeleted(FAILURE_SHOWN_FOR),
    CallNotesNotCleared(FAILURE_SHOWN_FOR),
    CallsNotesNotCleared(FAILURE_SHOWN_FOR),
    RatingNotSaved(FAILURE_SHOWN_FOR),
}

data class PastCallsToast(val id: Long, val notice: PastCallsNotice)
