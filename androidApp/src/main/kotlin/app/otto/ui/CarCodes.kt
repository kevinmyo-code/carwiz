package app.otto.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import app.otto.R
import app.otto.garage.ActiveCode
import app.otto.garage.SavedCar
import app.otto.garage.activeCodes
import app.otto.garage.scanHistory
import app.otto.obd.CarScan
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.obd.MonitorState
import app.otto.obd.Reading
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun CodesSection(reads: CarScan?, make: String?, onOpen: (DtcCode) -> Unit, modifier: Modifier = Modifier) {
    ListBlock(modifier, head = stringResource(R.string.codes)) {
        if (reads == null) {
            BlockLine(stringResource(R.string.codes_not_scanned))
            return@ListBlock
        }
        val active = reads.activeCodes()
        Ruled(active) { CodeRow(it, make, onOpen = { onOpen(it.code) }) }
        val failures = listOf(CodeKind.Stored to reads.stored, CodeKind.Pending to reads.pending, CodeKind.Permanent to reads.permanent)
            .mapNotNull { (kind, reading) -> (reading as? Reading.NotRead)?.let { kind to it } }
        if (active.isEmpty() && failures.none { it.first != CodeKind.Permanent }) BlockLine(stringResource(R.string.no_codes))
        failures.forEach { (kind, failure) ->
            val word = stringResource(kindWord(kind))
            BlockLine(stringResource(if (failure == Reading.NotRead.NoData) R.string.codes_no_answer else R.string.codes_failed, word))
        }
    }
}

@Composable
private fun CodeRow(active: ActiveCode, make: String?, onOpen: () -> Unit) {
    val open = Modifier.clickable(role = Role.Button, onClickLabel = stringResource(R.string.open_freeze_frame), onClick = onOpen)
    CodeLines(active.code.value, codeMeaning(active.code, make), OttoTheme.colors.ink, open) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OttoSpace.tight), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
            active.kinds.sortedBy { it.ordinal }.forEach { kind -> Chip(stringResource(kindTag(kind)), chipTone(kind)) }
        }
    }
}

@Composable
fun CodeLines(code: String, meaning: String, meaningColor: Color, modifier: Modifier = Modifier, end: @Composable () -> Unit) {
    BlockRow(modifier) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
                Text(code, style = OttoTheme.type.code, color = OttoTheme.colors.ink)
                end()
            }
            Text(meaning, style = OttoTheme.type.body, color = meaningColor)
        }
    }
}

fun chipTone(kind: CodeKind): ChipTone = when (kind) {
    CodeKind.Pending -> ChipTone.Neutral
    CodeKind.Stored, CodeKind.Permanent -> ChipTone.Alert
}

@Composable
fun HistorySection(car: SavedCar, modifier: Modifier = Modifier) {
    val history = car.scanHistory()?.codes.orEmpty()
    if (history.isEmpty()) return
    ListBlock(modifier, head = stringResource(R.string.history)) {
        Ruled(history) { sighting ->
            CodeLines(sighting.code.value, codeMeaning(sighting.code, car.details.make), OttoTheme.colors.muted) {
                Text(dayText(sighting.lastSeen), style = OttoTheme.type.small, color = OttoTheme.colors.muted)
            }
        }
    }
}

@Composable
fun ReadingsSection(reads: CarScan, modifier: Modifier = Modifier) {
    ListBlock(modifier, head = stringResource(R.string.last_scan_readings)) {
        when (val readiness = reads.readiness) {
            is Reading.NotRead -> BlockLine(stringResource(R.string.readiness_failed))
            is Reading.Read -> Ruled(readiness.value.monitors.entries.sortedBy { it.key.ordinal }) { (monitor, state) ->
                val ready = state == MonitorState.Complete
                BlockRow(horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(monitorName(monitor)), Modifier.weight(1f), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
                    Text(
                        stringResource(if (ready) R.string.monitor_complete else R.string.monitor_incomplete),
                        style = OttoTheme.type.label,
                        color = if (ready) OttoTheme.colors.muted else OttoTheme.colors.ink,
                    )
                }
            }
        }
    }
}
