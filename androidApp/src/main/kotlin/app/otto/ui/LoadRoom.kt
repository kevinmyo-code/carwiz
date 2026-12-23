package app.otto.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import app.otto.theme.OttoMotion
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlinx.coroutines.delay

const val WAITING_ROWS = "waiting rows"

private const val DIMMEST = 0.45f
private const val SECOND_LINE = 0.88f
private val firstLines = listOf(0.52f, 0.64f, 0.4f)

@Composable
fun LoadRoom(loading: Boolean, modifier: Modifier = Modifier, placeholder: Modifier = Modifier, content: @Composable () -> Unit) {
    val still = LocalReducedMotion.current
    val arrived = remember { Animatable(if (loading) 0f else 1f) }
    var longWait by remember { mutableStateOf(false) }
    LaunchedEffect(loading) {
        if (loading) delay(OttoMotion.PLACEHOLDER_AFTER.toLong())
        longWait = loading
    }
    LaunchedEffect(loading, still) {
        when {
            loading -> arrived.snapTo(0f)
            still -> arrived.snapTo(1f)
            else -> arrived.animateTo(1f, OttoMotion.arrive.spec())
        }
    }
    Box(modifier) {
        Box(Modifier.graphicsLayer { alpha = if (still) 1f else arrived.value }) { content() }
        AnimatedVisibility(
            loading && longWait,
            enter = if (still) EnterTransition.None else fadeIn(OttoMotion.arrive.spec()),
            exit = if (still) ExitTransition.None else fadeOut(OttoMotion.leave.spec()),
            label = "waiting rows",
        ) { WaitingRows(placeholder.testTag(WAITING_ROWS)) }
    }
}

@Composable
private fun WaitingRows(modifier: Modifier) {
    val breath = rememberBreath(DIMMEST)
    ListBlock(modifier) {
        Ruled(firstLines) { width ->
            Column(Modifier.padding(vertical = OttoSpace.row), verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
                WaitingLine(width, breath)
                WaitingLine(SECOND_LINE, breath)
            }
        }
    }
}

@Composable
private fun WaitingLine(width: Float, breath: () -> Float) = Box(
    Modifier
        .fillMaxWidth(width)
        .height(OttoSize.waitingLine)
        .graphicsLayer { alpha = breath() }
        .background(OttoTheme.colors.segmentOff, OttoTheme.shapes.tag),
)

@Composable
fun rememberBreath(dimmest: Float): () -> Float {
    if (LocalReducedMotion.current) return { 1f }
    val breath = rememberInfiniteTransition("breath").animateFloat(
        initialValue = 1f,
        targetValue = dimmest,
        animationSpec = infiniteRepeatable(OttoMotion.breath.spec(), RepeatMode.Reverse),
        label = "breath",
    )
    return { breath.value }
}
