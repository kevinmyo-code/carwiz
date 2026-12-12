package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who

private val fadeHeight = 24.dp

@Composable
fun CallTranscript(lines: List<TranscriptLine>, thumbnails: Thumbnails, modifier: Modifier = Modifier, notices: @Composable ColumnScope.() -> Unit = {}) {
    val list = rememberLazyListState()
    LaunchedEffect(lines.size, lines.lastOrNull()?.text?.length) {
        if (lines.isNotEmpty()) list.animateScrollToItem(lines.size)
    }
    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                if (list.canScrollBackward) drawRect(Brush.verticalGradient(0f to Color.Transparent, fadeHeight.toPx() / size.height to Color.Black), blendMode = BlendMode.DstIn)
            },
        state = list,
        contentPadding = PaddingValues(horizontal = OttoSpace.gutter, vertical = OttoSpace.near),
        verticalArrangement = Arrangement.spacedBy(OttoSpace.gutter, Alignment.Bottom),
    ) {
        item { Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.row), content = notices) }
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
