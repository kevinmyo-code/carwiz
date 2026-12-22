package app.otto.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import app.otto.theme.OttoMotion
import app.otto.theme.OttoSize

private class LineArrival(private val list: LazyListState, val lines: IntRange) {
    private val stoodAt = list.offsetOf(lines.first - 1)
    private val lift by lazy(LazyThreadSafetyMode.NONE) { Snapshot.withoutReadObservation { list.offsetOf(lines.first - 1) }.let { now -> if (stoodAt == null || now == null) 0 else stoodAt - now } }
    private val share = Animatable(0f)

    val done get() = share.value == 1f

    fun shows(line: Int): Float = if (line in lines) share.value else 1f

    fun drop(line: Int, rise: Float): Float = (1f - share.value) * if (line < lines.first) lift.toFloat() else if (line in lines) rise else 0f

    suspend fun run() {
        share.animateTo(1f, OttoMotion.arrive.spec())
    }
}

private fun LazyListState.offsetOf(line: Int): Int? = layoutInfo.visibleItemsInfo.firstOrNull { it.index == line }?.offset

class LineArrivals private constructor(private val count: Int, private val moving: List<LineArrival>) {
    constructor(count: Int) : this(count, emptyList())

    fun grownTo(now: Int, list: LazyListState): LineArrivals = when {
        now > count -> LineArrivals(now, moving.filterNot(LineArrival::done) + LineArrival(list, count until now))
        now < count -> LineArrivals(now)
        else -> this
    }

    @Composable
    fun Run() = moving.forEach { arrival -> key(arrival) { LaunchedEffect(arrival) { arrival.run() } } }

    fun Modifier.arrivingLine(line: Int): Modifier = if (moving.isEmpty()) this else layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                alpha = moving.fold(1f) { shown, arrival -> shown * arrival.shows(line) }
                translationY = moving.fold(0f) { drop, arrival -> drop + arrival.drop(line, OttoSize.chatLineRises.toPx()) }
            }
        }
    }
}

private class Last(var arrivals: LineArrivals)

@Composable
fun rememberLineArrivals(count: Int, list: LazyListState): LineArrivals {
    val still = LocalReducedMotion.current
    val last = remember(list) { Last(LineArrivals(count)) }
    val now = remember(count, still, last) { if (still) LineArrivals(count) else Snapshot.withoutReadObservation { last.arrivals.grownTo(count, list) } }
    SideEffect { last.arrivals = now }
    now.Run()
    return now
}
