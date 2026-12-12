package app.otto.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.otto.theme.OttoTheme
import kotlin.math.abs

private const val DIM = 0.16f
private val listeningTicks = 9..14
private val thinkingTicks = setOf(4, 12, 20)
private const val TALKING_LIT = 15
private const val TALKING_FLOOR = 0.2f
private const val SHORTEST_BEAT_MS = 800
private const val BEAT_SPREAD_MS = 501
private const val SWEEP_WIDTH = 1f

private fun beatLength(tick: Int) = SHORTEST_BEAT_MS + tick * 211 % BEAT_SPREAD_MS

private fun beatStart(tick: Int) = tick * 389 % beatLength(tick)

fun stillLevel(motion: MeterMotion, tick: Int): Float = when (motion) {
    MeterMotion.Ringing, MeterMotion.Still -> DIM
    MeterMotion.Talking -> if (tick < TALKING_LIT) 1f else DIM
    MeterMotion.Listening -> if (tick in listeningTicks) 1f else DIM
    MeterMotion.Thinking -> if (tick in thinkingTicks) 1f else DIM
}

@Composable
fun CallMeter(motion: MeterMotion, modifier: Modifier = Modifier) {
    val level = if (LocalReducedMotion.current) { tick: Int -> stillLevel(motion, tick) } else movingLevel(motion)
    val ink = OttoTheme.colors.ink
    val row = TickRow.CallMeter
    Canvas(modifier.fillMaxWidth().height(row.height)) {
        repeat(row.count) { tick -> drawPath(tickPath(row, tick), ink, alpha = level(tick)) }
    }
}

@Composable
private fun movingLevel(motion: MeterMotion): (Int) -> Float = when (motion) {
    MeterMotion.Still -> { _ -> DIM }
    MeterMotion.Ringing -> ringing()
    MeterMotion.Talking -> talking()
    MeterMotion.Listening -> listening()
    MeterMotion.Thinking -> thinking()
}

@Composable
private fun ringing(): (Int) -> Float {
    val pulse = remember { Animatable(DIM) }
    LaunchedEffect(pulse) {
        repeat(2) {
            pulse.animateTo(1f, tween(250, easing = FastOutSlowInEasing))
            pulse.animateTo(DIM, tween(250, easing = FastOutSlowInEasing))
        }
    }
    return { pulse.value }
}

@Composable
private fun talking(): (Int) -> Float {
    val transition = rememberInfiniteTransition("talking")
    val ticks = List(TickRow.CallMeter.count) { tick ->
        transition.animateFloat(
            initialValue = TALKING_FLOOR,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(beatLength(tick) / 2, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
                initialStartOffset = StartOffset(beatStart(tick), StartOffsetType.FastForward),
            ),
            label = "tick $tick",
        )
    }
    return { ticks[it].value }
}

@Composable
private fun listening(): (Int) -> Float {
    val breath = rememberInfiniteTransition("listening").animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath",
    )
    return { tick -> if (tick in listeningTicks) breath.value else DIM }
}

@Composable
private fun thinking(): (Int) -> Float {
    val sweep = rememberInfiniteTransition("thinking").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "sweep",
    )
    return { tick ->
        val offEdge = SWEEP_WIDTH + 0.5f
        val centre = sweep.value * (TickRow.CallMeter.count - 1 + 2 * offEdge) - offEdge
        if (abs(tick - centre) <= SWEEP_WIDTH) 1f else DIM
    }
}
