package app.otto.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.garage.CodeLane
import app.otto.garage.HealthSpan
import app.otto.garage.HealthTicks
import app.otto.garage.HealthTimeline
import app.otto.garage.HealthWindow
import app.otto.garage.LaneMark
import app.otto.garage.RepairMark
import app.otto.theme.OttoColors
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.math.roundToInt

private val LANE_HEIGHT = 20.dp
private val BASE_LINE = 2.dp
private val MARK = 14.dp
private val RING = 3.dp
private val SCAN_ROW = 10.dp
private val SCAN_DOT = 6.dp
private val KEY_BAR = DpSize(18.dp, 10.dp)
private val KEY_RING = DpSize(12.dp, 12.dp)

@Composable
fun CodeLaneRow(lane: CodeLane, meaning: String, showMeaning: Boolean, window: HealthWindow, modifier: Modifier = Modifier) {
    val spoken = spokenLane(lane, meaning, window)
    val colors = OttoTheme.colors
    val spans = lane.spans.sortedByDescending { it.kind }.map { it.span to colors.of(it.kind.mark) }
    LaneRow(lane.code.value, OttoTheme.type.code, endText(lane.end, window), spoken, modifier, line = meaning.takeIf { showMeaning }) { Lane(spans, lane.repairs) }
}

@Composable
fun EngineLightRow(spans: List<HealthSpan>, onNow: Boolean, window: HealthWindow, modifier: Modifier = Modifier) {
    val warning = OttoTheme.colors.warning
    val end = if (onNow) stringResource(R.string.health_on_now) else pluralStringResource(R.plurals.health_light_on, spans.size, spans.size)
    LaneRow(stringResource(R.string.health_light), OttoTheme.type.strong, end, spokenLight(spans, window), modifier) { Lane(spans.map { it to warning }, emptyList()) }
}

@Composable
fun ScansRow(scans: List<Double>, modifier: Modifier = Modifier) {
    val ink = OttoTheme.colors.ink
    LaneRow(stringResource(R.string.health_scans), OttoTheme.type.strong, "${scans.size}", pluralStringResource(R.plurals.health_spoken_scans, scans.size, scans.size), modifier) {
        Canvas(Modifier.fillMaxWidth().height(SCAN_ROW)) {
            val radius = SCAN_DOT.toPx() / 2
            scans.forEach { drawCircle(ink, radius, Offset(inside(it, radius), center.y)) }
        }
    }
}

@Composable
private fun LaneRow(name: String, style: TextStyle, end: String, spoken: String, modifier: Modifier, line: String? = null, lane: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken }, verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
            Text(name, Modifier.padding(end = OttoSpace.row), style = style, color = OttoTheme.colors.ink)
            Muted(end)
        }
        line?.let { Muted(it) }
        lane()
    }
}

@Composable
private fun Lane(spans: List<Pair<HealthSpan, Color>>, repairs: List<RepairMark>) {
    val colors = OttoTheme.colors
    Canvas(Modifier.fillMaxWidth().height(LANE_HEIGHT)) {
        drawLine(colors.segmentOff, Offset(0f, center.y), Offset(size.width, center.y), BASE_LINE.toPx())
        spans.forEach { (span, color) -> drawSpan(span, color) }
        repairs.forEach { drawRing(it, colors) }
    }
}

private fun DrawScope.drawSpan(span: HealthSpan, color: Color) {
    val thick = MARK.toPx()
    val left = (span.from * size.width).toFloat()
    val right = (span.until * size.width).toFloat()
    val width = maxOf(right - left, thick)
    val start = ((left + right - width) / 2).coerceIn(0f, size.width - width)
    drawRoundRect(color, Offset(start, center.y - thick / 2), Size(width, thick), CornerRadius(thick / 2))
}

private fun DrawScope.drawRing(repair: RepairMark, colors: OttoColors) {
    val outer = MARK.toPx() / 2
    val middle = Offset(((repair.at * size.width).toFloat() + outer).coerceAtMost(size.width - outer), center.y)
    drawCircle(colors.card, outer, middle)
    drawCircle(colors.ink, outer - RING.toPx() / 2, middle, style = Stroke(RING.toPx()))
}

private fun DrawScope.inside(at: Double, radius: Float): Float = (at * size.width).toFloat().coerceIn(radius, size.width - radius)

@Composable
fun TickRow(ticks: HealthTicks, modifier: Modifier = Modifier) {
    Layout(content = { ticks.ticks.forEach { Muted(tickText(ticks, it)) } }, modifier.fillMaxWidth().clearAndSetSemantics {}) { measurables, constraints ->
        val labels = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
        val gap = OttoSpace.near.roundToPx()
        val spans = ticks.ticks.zip(labels) { tick, label ->
            val pulledBack = if (ticks is HealthTicks.Days) tick.at * label.width else 0.0
            val left = (tick.at * constraints.maxWidth - pulledBack).roundToInt().coerceIn(0, (constraints.maxWidth - label.width).coerceAtLeast(0))
            left..left + label.width
        }
        val shown = mutableListOf<Int>()
        ticks.inOrderOfNeed().forEach { at -> if (shown.none { spans[at].first < spans[it].last + gap && spans[it].first < spans[at].last + gap }) shown += at }
        layout(constraints.maxWidth, labels.maxOfOrNull { it.height } ?: 0) { shown.forEach { labels[it].place(spans[it].first, 0) } }
    }
}

private fun HealthTicks.inOrderOfNeed(): List<Int> = when (this) {
    is HealthTicks.Months -> ticks.indices.toList()
    is HealthTicks.Days -> listOf(0, ticks.lastIndex) + (1 until ticks.lastIndex)
}

@Composable
fun MarkLegend(timeline: HealthTimeline, modifier: Modifier = Modifier) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(OttoSpace.gutter), verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        timeline.marks.sorted().forEach { MarkKey(it) }
    }
}

@Composable
private fun MarkKey(mark: LaneMark) {
    val color = OttoTheme.colors.of(mark)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Canvas(Modifier.size(if (mark == LaneMark.Repair) KEY_RING else KEY_BAR)) {
            if (mark == LaneMark.Repair) {
                drawCircle(color, (size.minDimension - RING.toPx()) / 2, style = Stroke(RING.toPx()))
            } else {
                drawRoundRect(color, cornerRadius = CornerRadius(size.height / 2))
            }
        }
        Muted(stringResource(markName(mark)))
    }
}

private fun OttoColors.of(mark: LaneMark): Color = when (mark) {
    LaneMark.Stored -> warning
    LaneMark.Pending -> line
    LaneMark.Repair -> ink
}

private fun markName(mark: LaneMark): Int = when (mark) {
    LaneMark.Stored -> R.string.code_kind_stored
    LaneMark.Pending -> R.string.code_kind_pending
    LaneMark.Repair -> R.string.health_repair
}
