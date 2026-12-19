package app.otto.ui

import androidx.annotation.StringRes
import app.otto.R

enum class LogbookChange(@StringRes val text: Int) {
    Logged(R.string.logbook_saved),
    Edited(R.string.entry_saved),
    Deleted(R.string.entry_deleted),
}

data class LogbookNotice(val change: LogbookChange, val number: Long)
