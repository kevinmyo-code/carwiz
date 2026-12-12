package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who

@Composable
fun CallTranscript(lines: List<TranscriptLine>, thumbnails: Thumbnails, modifier: Modifier = Modifier) {
    val list = rememberLazyListState()
    val newest by rememberUpdatedState(lines.lastIndex)
    LaunchedEffect(lines.size, lines.lastOrNull()?.text?.length) {
        if (lines.isNotEmpty()) list.animateScrollToItem(lines.lastIndex)
    }
    LaunchedEffect(list) {
        snapshotFlow { list.layoutInfo.viewportSize.height }.collect { if (newest >= 0) list.scrollToItem(newest) }
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth().fadeOlderLines(list),
        state = list,
        contentPadding = PaddingValues(horizontal = OttoSpace.gutter, vertical = OttoSpace.near),
        verticalArrangement = Arrangement.spacedBy(OttoSpace.gutter, Alignment.Bottom),
    ) {
        items(lines) { Line(it, thumbnails) }
    }
}

@Composable
private fun Line(line: TranscriptLine, thumbnails: Thumbnails) {
    val fromUser = line.who == Who.User
    val photo = line.photo
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
        Text(
            stringResource(if (fromUser) R.string.call_you else R.string.call_title).uppercase(),
            style = OttoTheme.type.label,
            color = OttoTheme.colors.muted,
        )
        if (photo != null) PhotoBubble(photo, thumbnails)
        Text(
            if (photo != null) stringResource(R.string.call_photo_sent) else line.text,
            style = if (fromUser) OttoTheme.type.lead else OttoTheme.type.speech,
            color = if (fromUser) OttoTheme.colors.muted else OttoTheme.colors.ink,
        )
    }
}
