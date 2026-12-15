package app.otto.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.otto.R
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

private val captionFloor = 60.dp
private val ottoHolds = 3_600.milliseconds
private val userHolds = 2_400.milliseconds
private const val FADE_IN_MS = 250
private const val FADE_OUT_MS = 600
private const val CAPTION_LINES = 2

@Composable
fun CallCaption(line: TranscriptLine?, modifier: Modifier = Modifier) {
    var showing by remember { mutableStateOf(false) }
    LaunchedEffect(line) {
        showing = line != null
        delay(if (line?.who == Who.User) userHolds else ottoHolds)
        showing = false
    }
    val still = LocalReducedMotion.current
    val alpha = animateFloatAsState(
        targetValue = if (showing) 1f else 0f,
        animationSpec = if (still) snap() else tween(if (showing) FADE_IN_MS else FADE_OUT_MS),
        label = "caption",
    )
    Row(
        modifier.fillMaxWidth().heightIn(min = captionFloor).graphicsLayer { this.alpha = alpha.value }.then(if (showing) Modifier else Modifier.clearAndSetSemantics {}),
        horizontalArrangement = Arrangement.spacedBy(OttoSpace.near, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Top,
    ) {
        if (line != null) Words(line)
    }
}

@Composable
private fun Words(line: TranscriptLine) {
    val text = if (line.photo != null) stringResource(R.string.call_photo_sent) else newestSentence(line.text)
    if (line.who == Who.User) {
        Text(stringResource(R.string.call_you).uppercase(), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
        Text(text, style = OttoTheme.type.lead.copy(lineHeight = 30.sp), color = OttoTheme.colors.muted, maxLines = CAPTION_LINES, overflow = TextOverflow.Ellipsis)
    } else {
        Text(text, style = OttoTheme.type.speech, color = OttoTheme.colors.ink, textAlign = TextAlign.Center, maxLines = CAPTION_LINES, overflow = TextOverflow.Ellipsis)
    }
}

private val sentenceEnd = Regex("(?<=[.!?])\\s+")

internal fun newestSentence(text: String): String = text.trim().split(sentenceEnd).lastOrNull { it.isNotBlank() }.orEmpty()
