package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.garage.LiveRecorder
import app.otto.garage.LiveValue
import app.otto.obd.LivePid
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

private val chartAbove = 14.dp
private val chartBelow = 6.dp
private val statsAbove = 14.dp
private val unitGap = 4.dp
private val sparkAbove = 8.dp

@Composable
fun FocusBlock(value: LiveValue, modifier: Modifier = Modifier) {
    Block(modifier, head = value.name, spacing = 0.dp) {
        NewestReading(value, OttoTheme.type.figure, OttoTheme.type.subtitle)
        key(value.pid) { LiveTrace(value.trace, OttoSize.liveChart, OttoStroke.trace, Modifier.padding(top = chartAbove, bottom = chartBelow), grid = true) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Muted(stringResource(R.string.live_window_start, LiveRecorder.KEEP_FOR.inWholeMinutes.toInt()))
            Muted(stringResource(R.string.live_window_end))
        }
        value.stats?.let { stats ->
            Spacer(Modifier.height(statsAbove))
            Stats(
                listOf(
                    Stat(stringResource(R.string.live_low), stats.low),
                    Stat(stringResource(R.string.live_high), stats.high),
                    Stat(stringResource(R.string.live_average), stats.average),
                ),
                OttoTheme.colors.ink,
            )
        }
    }
}

@Composable
fun TileRow(values: List<LiveValue>, onFocus: (LivePid) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
        values.forEach { value -> key(value.pid) { ValueTile(value, onClick = { onFocus(value.pid) }, Modifier.weight(1f)) } }
    }
}

@Composable
private fun ValueTile(value: LiveValue, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TileFace(onClick, modifier) {
        Text(value.name, style = OttoTheme.type.small, color = OttoTheme.colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        NewestReading(value, OttoTheme.type.subtitle, OttoTheme.type.small, Modifier.padding(top = OttoSpace.lines))
        LiveTrace(value.trace, OttoSize.sparkline, OttoStroke.sparkline, Modifier.padding(top = sparkAbove))
    }
}

@Composable
private fun NewestReading(value: LiveValue, figure: TextStyle, unit: TextStyle, modifier: Modifier = Modifier) {
    val newest = value.newest
    Row(modifier, verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(unitGap)) {
        if (newest == null) {
            Text(stringResource(R.string.live_not_read), Modifier.alignByBaseline(), style = unit, color = OttoTheme.colors.muted)
        } else {
            Text(newest, Modifier.alignByBaseline(), style = figure, color = OttoTheme.colors.ink, maxLines = 1)
            Text(value.unit, Modifier.alignByBaseline(), style = unit, color = OttoTheme.colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
