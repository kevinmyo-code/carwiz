package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import app.otto.voice.CallCard
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who

@Composable
fun CallTranscript(lines: List<TranscriptLine>, thumbnails: Thumbnails, pages: List<CallCard.WebPages>, modifier: Modifier = Modifier) {
    val list = rememberLazyListState()
    val items = rememberPagesInPlace(lines.size, pages)
    val still = LocalReducedMotion.current
    val arrivals = rememberLineArrivals(items.size, list)
    val newest by rememberUpdatedState(items.lastIndex)
    LaunchedEffect(items.size, lines.lastOrNull()?.text?.length) {
        if (items.isEmpty()) return@LaunchedEffect
        if (still) list.scrollToItem(items.lastIndex) else list.animateScrollToItem(items.lastIndex)
    }
    LaunchedEffect(list) {
        snapshotFlow { list.layoutInfo.viewportSize.height }.collect { if (newest >= 0) list.scrollToItem(newest) }
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth().fadeOlderLines(list),
        state = list,
        contentPadding = PaddingValues(horizontal = OttoSpace.row, vertical = OttoSpace.near),
        verticalArrangement = Arrangement.spacedBy(OttoSpace.apart, Alignment.Bottom),
    ) {
        itemsIndexed(items) { index, item ->
            val arriving = with(arrivals) { Modifier.arrivingLine(index) }
            when (item) {
                is ChatItem.Said -> Line(lines[item.line], thumbnails, arriving)
                is ChatItem.Pages -> WebPagesCard(item.card, arriving)
            }
        }
    }
}

@Composable
private fun Line(line: TranscriptLine, thumbnails: Thumbnails, modifier: Modifier) {
    val fromUser = line.who == Who.User
    val photo = line.photo
    ChatLine(fromUser, stringResource(if (fromUser) R.string.call_you else R.string.call_title), modifier) {
        if (photo != null) PhotoBubble(photo, thumbnails)
        ChatText(if (photo != null) stringResource(R.string.call_photo_sent) else line.text, fromUser)
    }
}
