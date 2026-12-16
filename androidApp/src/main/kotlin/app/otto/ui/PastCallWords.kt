package app.otto.ui

import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.voice.CallLength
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
fun callLength(length: Duration): String = when (val shown = CallLength.of(length)) {
    is CallLength.Minutes -> stringResource(R.string.call_length_minutes, shown.count)
    is CallLength.Seconds -> stringResource(R.string.call_length_seconds, shown.count)
}
