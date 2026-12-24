package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.garage.EarlierCode
import app.otto.garage.FixVerdict
import app.otto.garage.HealthRepair
import app.otto.garage.HealthTimeline
import app.otto.garage.HealthWindow
import app.otto.garage.SavedCar
import app.otto.garage.healthTimeline
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.time.Clock
import kotlinx.datetime.TimeZone

@Composable
fun HealthHistoryRoute(car: SavedCar, callLive: Boolean, onCall: () -> Unit, onShare: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val timeline = remember(car) { car.healthTimeline(Clock.System.now(), TimeZone.currentSystemDefault()) }
    if (timeline == null) {
        LaunchedEffect(car.id) { onBack() }
    } else {
        HealthHistoryScreen(car.name, car.details.make, timeline, callLive, onCall, onShare, onBack, modifier)
    }
}

@Composable
fun HealthHistoryScreen(
    car: String,
    make: String?,
    timeline: HealthTimeline,
    callLive: Boolean,
    onCall: () -> Unit,
    onShare: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        TopBar(onBack) {
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onShare) {
                Icon(OttoIcons.Share, contentDescription = stringResource(R.string.share_history), tint = OttoTheme.colors.ink)
            }
        }
        ScreenTitle(stringResource(R.string.health_history), line = windowLine(car, timeline.window))
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            item { HeadlineBlock(timeline) }
            item { ChartBlock(timeline, make) }
            if (timeline.repairs.isNotEmpty()) item { RepairsBlock(timeline.repairs, timeline.window) }
            if (timeline.earlier.isNotEmpty()) item { EarlierBlock(timeline.earlier, make) }
        }
        CarCallFoot(car, callLive, onCall)
    }
}

@Composable
private fun HeadlineBlock(timeline: HealthTimeline) {
    Block {
        Text(headlineText(timeline.headline, timeline.window), style = OttoTheme.type.state, color = OttoTheme.colors.ink)
        Text(noteText(timeline.note, timeline.window), style = OttoTheme.type.body, color = OttoTheme.colors.muted)
    }
}

@Composable
private fun ChartBlock(timeline: HealthTimeline, make: String?) {
    Block(spacing = OttoSpace.gutter) {
        if (timeline.engineLight.isNotEmpty()) EngineLightRow(timeline.engineLight, timeline.engineLightOnNow, timeline.window)
        timeline.codes.forEach { CodeLaneRow(it, codeMeaning(it.code, make), showMeaning = true, timeline.window) }
        ScansRow(timeline.scans)
        TickRow(timeline.ticks)
        if (timeline.marks.isNotEmpty()) {
            Rule()
            MarkLegend(timeline)
        }
    }
}

@Composable
private fun RepairsBlock(repairs: List<HealthRepair>, window: HealthWindow) {
    ListBlock(head = stringResource(R.string.health_repairs)) {
        Ruled(repairs) { RepairRow(it, window) }
    }
}

@Composable
private fun RepairRow(repair: HealthRepair, window: HealthWindow) {
    Column(Modifier.fillMaxWidth().padding(vertical = OttoSpace.row).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
        Row(horizontalArrangement = Arrangement.spacedBy(OttoSpace.row)) {
            Text(repairName(repair.name), Modifier.weight(1f).alignByBaseline(), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            Muted(shortDoneText(repair.done), Modifier.alignByBaseline())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
            if (repair.verdict is FixVerdict.StayedAway) {
                Icon(OttoIcons.Check, contentDescription = null, modifier = Modifier.padding(top = OttoSpace.lines).size(OttoSize.carHealthIcon), tint = OttoTheme.colors.ink)
            }
            val cameBack = repair.verdict is FixVerdict.CameBack || repair.verdict is FixVerdict.CameBackLater
            Text(verdictText(repair.verdict, window), style = OttoTheme.type.body, color = if (cameBack) OttoTheme.colors.fault else OttoTheme.colors.ink)
        }
    }
}

@Composable
private fun EarlierBlock(earlier: List<EarlierCode>, make: String?) {
    ListBlock(head = stringResource(R.string.health_earlier)) {
        Ruled(earlier) {
            CodeLines(it.code.value, codeMeaning(it.code, make), OttoTheme.colors.muted, Modifier.semantics(mergeDescendants = true) {}) {
                Muted(stringResource(R.string.health_last_seen, dayText(it.lastSeen)))
            }
        }
    }
}
