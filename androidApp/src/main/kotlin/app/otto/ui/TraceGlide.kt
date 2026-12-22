package app.otto.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import app.otto.garage.LiveRecorder
import app.otto.garage.TracePoint
import app.otto.theme.OttoMotion
import kotlin.math.abs

private const val MOST_NEW_POINTS = 2
private const val SAME = 1e-6

class TraceGlide private constructor(private val from: List<TracePoint>, val to: List<TracePoint>, private val millis: Int) {
    private val share = Animatable(if (millis == 0) 1f else 0f)

    fun at(point: Int): TracePoint {
        val start = from[point]
        val end = to[point]
        val startY = start.y
        val endY = end.y
        val y = if (startY == null || endY == null) endY else lerp(startY, endY, share.value)
        return TracePoint(lerp(start.x, end.x, share.value), y)
    }

    fun turnedTo(next: List<TracePoint>): TraceGlide {
        val new = (0..MOST_NEW_POINTS).firstOrNull { to.runsOnInto(next, new = it) } ?: return settled(next)
        val kept = next.size - new
        val shown = to.indices.drop(to.size - kept).map(::at)
        val slid = shown.last().x - next[kept - 1].x
        val starts = shown + next.drop(kept).map { point ->
            val tip = shown.last()
            if (tip.y == null) TracePoint(point.x + slid, point.y) else tip
        }
        return TraceGlide(starts, next, if (new == 0) left() else next.lastGap())
    }

    suspend fun run() {
        if (share.value < 1f) share.animateTo(1f, OttoMotion.glide(millis).spec())
    }

    private fun left(): Int = (millis * (1f - share.value)).toInt()

    companion object {
        fun settled(trace: List<TracePoint>) = TraceGlide(trace, trace, millis = 0)
    }
}

private fun List<TracePoint>.runsOnInto(next: List<TracePoint>, new: Int): Boolean {
    val kept = next.size - new
    if (kept !in 1..size) return false
    val old = takeLast(kept)
    val slid = old.last().x - next[kept - 1].x
    return old.withIndex().all { (index, was) ->
        val now = next[index]
        abs(was.x - now.x - slid) < SAME && (was.y == null) == (now.y == null) && (new > 0 || was.y == now.y)
    }
}

private fun List<TracePoint>.lastGap(): Int =
    (LiveRecorder.KEEP_FOR * (last().x - this[lastIndex - 1].x)).inWholeMilliseconds.toInt().coerceIn(0, OttoMotion.GLIDE_AT_MOST)

private fun lerp(start: Double, end: Double, share: Float): Double = start + (end - start) * share

private class LastGlide(var glide: TraceGlide)

@Composable
fun rememberTraceGlide(trace: List<TracePoint>): TraceGlide {
    val still = LocalReducedMotion.current
    val last = remember { LastGlide(TraceGlide.settled(trace)) }
    val glide = remember(trace, still) { if (still) TraceGlide.settled(trace) else Snapshot.withoutReadObservation { last.glide.turnedTo(trace) } }
    SideEffect { last.glide = glide }
    LaunchedEffect(glide) { glide.run() }
    return glide
}
