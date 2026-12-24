package app.otto.ui

import androidx.annotation.StringRes
import app.otto.R

enum class LogbookChange(@StringRes val text: Int) {
    Logged(R.string.logbook_saved),
    Edited(R.string.entry_saved),
    Deleted(R.string.entry_deleted),
    IntervalsSaved(R.string.intervals_saved),
    DetailsSaved(R.string.details_saved),
    OdometerSaved(R.string.odometer_saved),
    OdometerCarWins(R.string.odometer_saved_car_wins),
    CodeGone(R.string.repair_tapped_code_gone),
    ProblemGone(R.string.repair_tapped_gone),
    ProblemStillThere(R.string.repair_tapped_still_there),
    RepairUnsure(R.string.repair_tapped_not_sure),
}

data class LogbookNotice(val change: LogbookChange, val number: Long)
