package app.otto.ui

import androidx.annotation.PluralsRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.garage.Health
import app.otto.garage.Scan
import app.otto.garage.activeCodes
import app.otto.garage.monitorCount
import app.otto.obd.CarScan
import app.otto.obd.Reading
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

@Composable
fun HealthBlock(health: Health, modifier: Modifier = Modifier) {
    val tone = healthColor(health)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
            healthIcon(health)?.let { Icon(it, contentDescription = null, modifier = Modifier.size(OttoSize.healthIcon), tint = tone) }
            Text(healthWord(health).uppercase(), Modifier.semantics { heading() }, style = OttoTheme.type.state, color = tone)
        }
        scanLine(health)?.let { Text(it, style = OttoTheme.type.body, color = OttoTheme.colors.muted) }
    }
}

@Composable
private fun healthIcon(health: Health): ImageVector? = when (health) {
    is Health.Trouble -> OttoIcons.Engine
    is Health.Clear -> OttoIcons.Check
    Health.NotScanned, is Health.Incomplete -> null
}

@Composable
fun CarGauges(scan: Scan, modifier: Modifier = Modifier, now: Instant = Clock.System.now()) {
    val later = Modifier.ruleOnLeft(OttoTheme.colors.ruleStrong).padding(start = OttoSpace.row)
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        CodesGauge(scan.reads, Modifier.weight(1f).fillMaxHeight())
        MonitorsGauge(scan.reads, Modifier.weight(1f).fillMaxHeight().then(later))
        AgeGauge(age(scan.at, now), Modifier.weight(1f).fillMaxHeight().then(later))
    }
}

@Composable
private fun CodesGauge(reads: CarScan, modifier: Modifier) {
    val active = reads.activeCodes().size
    val read = listOf(reads.stored, reads.pending).all { it is Reading.Read }
    Gauge(stringResource(R.string.codes), modifier) {
        if (read || active > 0) {
            Figure(active.toString(), if (active > 0) OttoTheme.colors.fault else OttoTheme.colors.ink)
        } else {
            Muted(stringResource(R.string.not_read))
        }
    }
}

@Composable
private fun MonitorsGauge(reads: CarScan, modifier: Modifier) {
    val count = (reads.readiness as? Reading.Read)?.value?.monitorCount()
    Gauge(stringResource(R.string.monitors), modifier) {
        if (count == null) {
            Muted(stringResource(R.string.not_read))
            return@Gauge
        }
        val spoken = stringResource(R.string.monitors_ready, count.complete, count.supported)
        Figure(stringResource(R.string.monitors_figure, count.complete, count.supported), OttoTheme.colors.ink, Modifier.semantics { contentDescription = spoken })
        val row = TickRow.Monitors
        val lit = litTicks(count.complete, count.supported, row.count)
        Box(Modifier.height(OttoSize.tickSlot), contentAlignment = Alignment.Center) {
            TickBar(row, List(row.count) { if (it < lit) TickLight.Lit else TickLight.Unlit })
        }
    }
}

@Composable
private fun AgeGauge(age: Age, modifier: Modifier) {
    Gauge(stringResource(R.string.last_scan), modifier) {
        Figure(age.count.toString(), OttoTheme.colors.ink)
        Muted(pluralStringResource(age.unit, age.count.toInt()))
    }
}

@Composable
private fun Gauge(label: String, modifier: Modifier, value: @Composable ColumnScope.() -> Unit) {
    Column(modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
        Text(label.uppercase(), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
        value()
    }
}

@Composable
private fun Figure(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(text, modifier, style = OttoTheme.type.figure, color = color, maxLines = 1)
}

private fun Modifier.ruleOnLeft(color: Color) = drawBehind {
    drawRect(color, size = Size(OttoStroke.rule.toPx(), size.height))
}

private data class Age(val count: Long, @param:PluralsRes val unit: Int)

private fun age(at: Instant, now: Instant): Age {
    val elapsed = (now - at).coerceAtLeast(Duration.ZERO)
    return when {
        elapsed < 1.hours -> Age(elapsed.inWholeMinutes, R.plurals.age_minutes)
        elapsed < 1.days -> Age(elapsed.inWholeHours, R.plurals.age_hours)
        else -> Age(elapsed.inWholeDays, R.plurals.age_days)
    }
}

internal fun litTicks(complete: Int, supported: Int, ticks: Int): Int = when {
    supported == 0 || complete == 0 -> 0
    complete >= supported -> ticks
    else -> (complete * ticks / supported).coerceIn(1, ticks - 1)
}
