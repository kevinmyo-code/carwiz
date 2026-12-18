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
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import app.otto.theme.OttoTheme
import kotlin.math.abs

enum class MeterSurface(val unlit: Float) { Call(0.3f), Page(0.16f) }

private val listeningTicks = 9..14
private val thinkingTicks = setOf(4, 12, 20)
private const val TALKING_LIT = 15
private const val TALKING_FLOOR = 0.2f
private const val SHORTEST_BEAT_MS = 800
private const val BEAT_SPREAD_MS = 501
private const val SWEEP_WIDTH = 1f

private fun beatLength(tick: Int) = SHORTEST_BEAT_MS + tick * 211 % BEAT_SPREAD_MS

private fun beatStart(tick: Int) = tick * 389 % beatLength(tick)

fun stillLevel(motion: MeterMotion, tick: Int, unlit: Float): Float = when (motion) {
    MeterMotion.Ringing, MeterMotion.Still -> unlit
    MeterMotion.Talking -> if (tick < TALKING_LIT) 1f else unlit
    MeterMotion.Listening -> if (tick in listeningTicks) 1f else unlit
    MeterMotion.Thinking -> if (tick in thinkingTicks) 1f else unlit
}

@Composable
fun CallMeter(motion: MeterMotion, surface: MeterSurface, modifier: Modifier = Modifier) {
    val unlit = surface.unlit
    val level = if (LocalReducedMotion.current) { tick: Int -> stillLevel(motion, tick, unlit) } else movingLevel(motion, unlit)
    val fill = when (surface) {
        MeterSurface.Call -> OttoTheme.colors.onCall
        MeterSurface.Page -> OttoTheme.colors.ink
    }
    val shape = OttoTheme.shapes.tag
    Segments(SegmentRow.CallMeter, modifier) { segment -> Modifier.graphicsLayer { alpha = level(segment) }.background(fill, shape) }
}

@Composable
private fun movingLevel(motion: MeterMotion, unlit: Float): (Int) -> Float = when (motion) {
    MeterMotion.Still -> { _ -> unlit }
    MeterMotion.Ringing -> ringing(unlit)
    MeterMotion.Talking -> talking()
    MeterMotion.Listening -> listening(unlit)
    MeterMotion.Thinking -> thinking(unlit)
}

@Composable
private fun ringing(unlit: Float): (Int) -> Float {
    val pulse = remember { Animatable(unlit) }
    LaunchedEffect(pulse) {
        repeat(2) {
            pulse.animateTo(1f, tween(250, easing = FastOutSlowInEasing))
            pulse.animateTo(unlit, tween(250, easing = FastOutSlowInEasing))
        }
    }
    return { pulse.value }
}

@Composable
private fun talking(): (Int) -> Float {
    val transition = rememberInfiniteTransition("talking")
    val ticks = List(SegmentRow.CallMeter.count) { tick ->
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
private fun listening(unlit: Float): (Int) -> Float {
    val breath = rememberInfiniteTransition("listening").animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath",
    )
    return { tick -> if (tick in listeningTicks) breath.value else unlit }
}

@Composable
private fun thinking(unlit: Float): (Int) -> Float {
    val sweep = rememberInfiniteTransition("thinking").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "sweep",
    )
    return { tick ->
        val offEdge = SWEEP_WIDTH + 0.5f
        val centre = sweep.value * (SegmentRow.CallMeter.count - 1 + 2 * offEdge) - offEdge
        if (abs(tick - centre) <= SWEEP_WIDTH) 1f else unlit
    }
}
