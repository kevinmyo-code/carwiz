package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.PastCalls

@Composable
fun PastCallsRow(calls: PastCalls, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val last = when (calls) {
        PastCalls.Loading -> null
        PastCalls.Unreadable -> stringResource(R.string.past_calls_unreadable)
        is PastCalls.Kept -> calls.calls.firstOrNull()?.let { pastCallLine(it) } ?: stringResource(R.string.past_calls_none)
    }
    ListRow(onClick = onOpen, modifier = modifier) {
        Icon(OttoIcons.PastCalls, contentDescription = null, tint = OttoTheme.colors.ink)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
            Text(stringResource(R.string.past_calls), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            last?.let { Muted(it) }
        }
        Icon(OttoIcons.ChevronRight, contentDescription = null, tint = OttoTheme.colors.muted)
    }
}
