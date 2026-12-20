package app.otto.ui

import androidx.annotation.StringRes
import app.otto.R

enum class LogbookChange(@StringRes val text: Int) {
    Logged(R.string.logbook_saved),
    Edited(R.string.entry_saved),
    Deleted(R.string.entry_deleted),
    IntervalsSaved(R.string.intervals_saved),
    OdometerSaved(R.string.odometer_saved),
}

data class LogbookNotice(val change: LogbookChange, val number: Long)
