package app.otto.ui

import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.voice.CallSave
import app.otto.voice.PastCall
import kotlin.time.Duration
import kotlin.time.Instant

const val PARTS_APART = " · "

@Composable
fun pastCallLine(call: PastCall): String = listOfNotNull(callStart(call.started), call.car, callLength(call.length)).joinToString(PARTS_APART)

@Composable
fun callStart(at: Instant): String =
    DateUtils.formatDateTime(LocalContext.current, at.toEpochMilliseconds(), DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH)

@Composable
fun callLength(length: Duration): String =
    if (length.inWholeMinutes > 0) {
        stringResource(R.string.call_length_minutes, length.inWholeMinutes)
    } else {
        stringResource(R.string.call_length_seconds, length.inWholeSeconds)
    }

@StringRes
fun saveText(save: CallSave): Int = when (save) {
    CallSave.Saved -> R.string.call_saved
    CallSave.NotSaved -> R.string.call_not_saved
}
