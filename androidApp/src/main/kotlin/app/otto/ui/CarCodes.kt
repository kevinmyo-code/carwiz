package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.ActiveCode
import app.otto.garage.SavedCar
import app.otto.garage.activeCodes
import app.otto.garage.scanHistory
import app.otto.obd.CarScan
import app.otto.obd.CodeKind
import app.otto.obd.CodeMeaning
import app.otto.obd.MonitorState
import app.otto.obd.Reading
import app.otto.obd.SaeCodeMeanings
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

@Composable
fun CodesSection(reads: CarScan?, modifier: Modifier = Modifier) {
    Section(modifier) {
        SectionTitle(stringResource(R.string.codes))
        if (reads == null) {
            Muted(stringResource(R.string.codes_not_scanned))
            return@Section
        }
        val active = reads.activeCodes()
        active.forEach { CodeRow(it) }
        val failures = listOf(CodeKind.Stored to reads.stored, CodeKind.Pending to reads.pending, CodeKind.Permanent to reads.permanent)
            .mapNotNull { (kind, reading) -> (reading as? Reading.NotRead)?.let { kind to it } }
        if (active.isEmpty() && failures.none { it.first != CodeKind.Permanent }) Muted(stringResource(R.string.no_codes))
        failures.forEach { (kind, failure) ->
            val word = stringResource(kindWord(kind))
            Muted(stringResource(if (failure == Reading.NotRead.NoData) R.string.codes_no_answer else R.string.codes_failed, word))
        }
    }
}

@Composable
private fun CodeRow(active: ActiveCode) {
    RuledRow {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(active.code.value, style = OttoTheme.type.code, color = OttoTheme.colors.ink)
                Row(horizontalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
                    active.kinds.sortedBy { it.ordinal }.forEach { kind -> Tag(stringResource(kindTag(kind)), tagTone(kind)) }
                }
            }
            val meaning = when (val known = SaeCodeMeanings.of(active.code)) {
                is CodeMeaning.Known -> known.text
                CodeMeaning.Unknown -> stringResource(R.string.code_meaning_unknown)
            }
            Text(meaning, style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
        }
    }
}

private fun tagTone(kind: CodeKind): TagTone = when (kind) {
    CodeKind.Pending -> TagTone.Neutral
    CodeKind.Stored, CodeKind.Permanent -> TagTone.Fault
}

@Composable
fun HistorySection(car: SavedCar, modifier: Modifier = Modifier) {
    val history = car.scanHistory()?.codes.orEmpty()
    if (history.isEmpty()) return
    Section(modifier) {
        SectionTitle(stringResource(R.string.history))
        history.forEach { sighting ->
            RuledRow(horizontalArrangement = Arrangement.spacedBy(OttoSpace.row)) {
                Text(sighting.code.value, style = OttoTheme.type.code, color = OttoTheme.colors.ink)
                Muted(stringResource(R.string.history_line, whenText(sighting.firstSeen), whenText(sighting.lastSeen)))
            }
        }
    }
}

@Composable
fun ReadingsSection(reads: CarScan, modifier: Modifier = Modifier) {
    Section(modifier) {
        SectionTitle(stringResource(R.string.last_scan_readings))
        when (val readiness = reads.readiness) {
            is Reading.NotRead -> Muted(stringResource(R.string.readiness_failed))
            is Reading.Read -> readiness.value.monitors.entries.sortedBy { it.key.ordinal }.forEach { (monitor, state) ->
                val ready = state == MonitorState.Complete
                RuledRow(horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(monitorName(monitor)), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
                    Text(
                        stringResource(if (ready) R.string.monitor_complete else R.string.monitor_incomplete).uppercase(),
                        style = OttoTheme.type.label,
                        color = if (ready) OttoTheme.colors.muted else OttoTheme.colors.ink,
                    )
                }
            }
        }
    }
}

@Composable
fun RuledRow(
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    content: @Composable RowScope.() -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = OttoStroke.rule, color = OttoTheme.colors.quiet)
        Row(
            Modifier.fillMaxWidth().padding(vertical = OttoSpace.row),
            horizontalArrangement = horizontalArrangement,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
