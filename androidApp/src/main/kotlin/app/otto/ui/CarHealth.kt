package app.otto.ui

import androidx.annotation.PluralsRes
import androidx.compose.foundation.layout.Arrangement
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
import app.otto.garage.litTicks
import app.otto.obd.CarScan
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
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
            Text(healthWord(health), Modifier.semantics { heading() }, style = OttoTheme.type.state, color = tone)
        }
        scanLine(health)?.let { Text(it, style = OttoTheme.type.body, color = OttoTheme.colors.muted) }
    }
}

@Composable
fun healthIcon(health: Health): ImageVector? = when (health) {
    is Health.Trouble -> OttoIcons.Engine
    is Health.Clear -> OttoIcons.Check
    Health.NotScanned, is Health.Incomplete -> null
}

@Composable
fun CarGauges(scan: Scan, modifier: Modifier = Modifier, now: Instant = Clock.System.now()) {
    val later = Modifier.ruleOnLeft(OttoTheme.colors.ink).padding(start = OttoSpace.row)
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        CodesGauge(scan.reads, Modifier.weight(1f).fillMaxHeight())
        MonitorsGauge(scan.reads, Modifier.weight(1f).fillMaxHeight().then(later))
        AgeGauge(age(scan.at, now), Modifier.weight(1f).fillMaxHeight().then(later))
    }
}

@Composable
private fun CodesGauge(reads: CarScan, modifier: Modifier) {
    val count = reads.codeCount()
    Gauge(stringResource(R.string.codes), modifier) {
        if (count == null) {
            Muted(stringResource(R.string.not_read))
        } else {
            Figure(count.toString(), if (count > 0) OttoTheme.colors.fault else OttoTheme.colors.ink)
        }
    }
}

@Composable
private fun MonitorsGauge(reads: CarScan, modifier: Modifier) {
    val count = reads.readyMonitors()
    Gauge(stringResource(R.string.monitors), modifier) {
        if (count == null) {
            Muted(stringResource(R.string.not_read))
            return@Gauge
        }
        val spoken = stringResource(R.string.monitors_ready, count.complete, count.supported)
        Figure(stringResource(R.string.monitors_figure, count.complete, count.supported), OttoTheme.colors.ink, Modifier.semantics { contentDescription = spoken })
        val row = SegmentRow.Monitors
        SegmentBar(row, litSegments(count.litTicks(row.count), row.count), Modifier.padding(top = OttoSpace.tight, end = OttoSpace.row))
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
        Text(label, style = OttoTheme.type.label, color = OttoTheme.colors.muted)
        value()
    }
}

@Composable
private fun Figure(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(text, modifier, style = OttoTheme.type.figure, color = color, maxLines = 1)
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
