package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import app.otto.theme.OttoColors
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Immutable
data class SegmentRow(val count: Int, val height: Dp) {
    companion object {
        val CallMeter = SegmentRow(count = 24, height = OttoSize.segment)
        val LiveGauge = SegmentRow(count = 12, height = OttoSize.gaugeSegment)
        val Monitors = SegmentRow(count = 7, height = OttoSize.segment)
    }
}

enum class SegmentLight { Lit, Unlit, Overdue }

@Composable
fun SegmentBar(row: SegmentRow, lights: List<SegmentLight>, modifier: Modifier = Modifier) {
    require(lights.size == row.count) { "a ${row.count} segment bar got ${lights.size} lights" }
    val colors = OttoTheme.colors
    val shape = OttoTheme.shapes.tag
    Segments(row, modifier) { index -> Modifier.background(lights[index].fill(colors), shape) }
}

@Composable
fun Segments(row: SegmentRow, modifier: Modifier = Modifier, segment: (Int) -> Modifier) {
    Row(modifier.fillMaxWidth().height(row.height), horizontalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
        repeat(row.count) { index -> Box(Modifier.weight(1f).fillMaxHeight().then(segment(index))) }
    }
}

fun litSegments(lit: Int, count: Int): List<SegmentLight> = List(count) { if (it < lit) SegmentLight.Lit else SegmentLight.Unlit }

private fun SegmentLight.fill(colors: OttoColors) = when (this) {
    SegmentLight.Lit -> colors.ink
    SegmentLight.Unlit -> colors.segmentOff
    SegmentLight.Overdue -> colors.warning
}
