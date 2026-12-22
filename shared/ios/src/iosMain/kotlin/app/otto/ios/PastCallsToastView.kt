package app.otto.ios

import app.otto.voice.PastCallsNotice
import app.otto.voice.PastCallsToast
import kotlin.time.DurationUnit

class PastCallsToastView internal constructor(internal val shown: PastCallsToast) {
    val id: Long get() = shown.id
    val shownForSeconds: Double get() = shown.notice.shownFor.toDouble(DurationUnit.SECONDS)
    val notice: PastCallsNoticeView get() = noticeView(shown.notice)
}

sealed class PastCallsNoticeView

object CallSavedNoticeView : PastCallsNoticeView()

object CallNotSavedNoticeView : PastCallsNoticeView()

object CallNotDeletedNoticeView : PastCallsNoticeView()

object CallsNotDeletedNoticeView : PastCallsNoticeView()

object CallNotesNotClearedNoticeView : PastCallsNoticeView()

object CallsNotesNotClearedNoticeView : PastCallsNoticeView()

object RatingNotSavedNoticeView : PastCallsNoticeView()

private fun noticeView(notice: PastCallsNotice): PastCallsNoticeView = when (notice) {
    PastCallsNotice.Saved -> CallSavedNoticeView
    PastCallsNotice.NotSaved -> CallNotSavedNoticeView
    PastCallsNotice.CallNotDeleted -> CallNotDeletedNoticeView
    PastCallsNotice.CallsNotDeleted -> CallsNotDeletedNoticeView
    PastCallsNotice.CallNotesNotCleared -> CallNotesNotClearedNoticeView
    PastCallsNotice.CallsNotesNotCleared -> CallsNotesNotClearedNoticeView
    PastCallsNotice.RatingNotSaved -> RatingNotSavedNoticeView
}
