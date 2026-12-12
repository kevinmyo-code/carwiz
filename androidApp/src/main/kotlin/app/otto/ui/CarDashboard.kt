package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.garage.ActiveCode
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.garage.activeCodes
import app.otto.garage.codeHistory
import app.otto.garage.monitorCount
import app.otto.obd.CarScan
import app.otto.obd.CodeKind
import app.otto.obd.CodeMeaning
import app.otto.obd.MonitorState
import app.otto.obd.Reading
import app.otto.obd.SaeCodeMeanings
import app.otto.theme.OttoTheme

@Composable
fun CarDashboard(
    car: SavedCar,
    scan: ScanState,
    scanActions: ScanActions,
    onBack: () -> Unit,
    onRename: (String) -> Unit,
    onCall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var renaming by rememberSaveable { mutableStateOf(false) }
    val last = car.scans.lastOrNull()
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                QuietButton(stringResource(R.string.garage), onBack)
                QuietButton(stringResource(R.string.rename), { renaming = true })
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(car.name, style = OttoTheme.type.title, color = OttoTheme.colors.ink)
                Muted(car.vin?.value ?: stringResource(R.string.vin_unknown))
            }
        }
        item { MainButton(stringResource(R.string.call_otto), onCall, Modifier.fillMaxWidth()) }
        item { StatusHeader(last?.reads) }
        item { ScanPanel(scan, last?.at, scanActions) }
        item { CarDetailsSection(car) }
        item { CodesSection(last?.reads) }
        item { HistorySection(car) }
        last?.let { item { ReadingsSection(it.reads) } }
    }
    if (renaming) RenameDialog(car.name, onRename = { onRename(it); renaming = false }, onDismiss = { renaming = false })
}

@Composable
private fun StatusHeader(reads: CarScan?) {
    val readiness = (reads?.readiness as? Reading.Read)?.value
    val codeReads = listOfNotNull(reads?.stored, reads?.pending)
    val codesRead = codeReads.isNotEmpty() && codeReads.all { it is Reading.Read }
    val notRead = stringResource(R.string.not_read)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val lightOn = readiness?.checkEngineLightOn == true
        Tile(
            label = stringResource(R.string.engine_light),
            value = when {
                readiness == null -> notRead
                lightOn -> stringResource(R.string.engine_light_on)
                else -> stringResource(R.string.engine_light_off)
            },
            warn = lightOn,
            modifier = Modifier.weight(1f),
        )
        val active = reads?.activeCodes()?.size ?: 0
        Tile(
            label = stringResource(R.string.codes),
            value = if (codesRead || active > 0) pluralStringResource(R.plurals.codes_active, active, active) else notRead,
            warn = active > 0,
            modifier = Modifier.weight(1f),
        )
        Tile(
            label = stringResource(R.string.monitors),
            value = readiness?.monitorCount()?.let { stringResource(R.string.monitors_ready, it.complete, it.supported) } ?: notRead,
            warn = false,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun Tile(label: String, value: String, warn: Boolean, modifier: Modifier = Modifier) {
    val background = if (warn) OttoTheme.colors.warning else OttoTheme.colors.card
    val text = if (warn) OttoTheme.colors.onWarning else OttoTheme.colors.ink
    Column(
        modifier = modifier
            .background(background, OttoTheme.shapes.tile)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = OttoTheme.type.label, color = if (warn) text else OttoTheme.colors.muted)
        Text(value, style = OttoTheme.type.figure, color = text)
    }
}

@Composable
private fun CodesSection(reads: CarScan?) {
    Section {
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
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(active.code.value, style = OttoTheme.type.code, color = OttoTheme.colors.ink)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                active.kinds.sortedBy { it.ordinal }.forEach { kind ->
                    val (background, foreground) = tagColors(kind)
                    Tag(stringResource(kindTag(kind)), background, foreground)
                }
            }
        }
        val meaning = when (val known = SaeCodeMeanings.of(active.code)) {
            is CodeMeaning.Known -> known.text
            CodeMeaning.Unknown -> stringResource(R.string.code_meaning_unknown)
        }
        Text(meaning, style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
        HorizontalDivider(color = OttoTheme.colors.quiet)
    }
}

@Composable
private fun tagColors(kind: CodeKind): Pair<Color, Color> = when (kind) {
    CodeKind.Pending -> OttoTheme.colors.info to OttoTheme.colors.onInfo
    CodeKind.Stored, CodeKind.Permanent -> OttoTheme.colors.warning to OttoTheme.colors.onWarning
}

@Composable
private fun HistorySection(car: SavedCar) {
    val history = car.codeHistory()
    if (history.isEmpty()) return
    Section {
        SectionTitle(stringResource(R.string.history))
        history.forEach { sighting ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(sighting.code.value, style = OttoTheme.type.code, color = OttoTheme.colors.ink)
                Muted(stringResource(R.string.history_line, whenText(sighting.firstSeen), whenText(sighting.lastSeen)))
            }
        }
    }
}

@Composable
private fun ReadingsSection(reads: CarScan) {
    Section {
        SectionTitle(stringResource(R.string.last_scan_readings))
        when (val readiness = reads.readiness) {
            is Reading.NotRead -> Muted(stringResource(R.string.readiness_failed))
            is Reading.Read -> readiness.value.monitors.entries.sortedBy { it.key.ordinal }.forEach { (monitor, state) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(monitorName(monitor)), style = OttoTheme.type.small, color = OttoTheme.colors.ink)
                    Text(
                        stringResource(if (state == MonitorState.Complete) R.string.monitor_complete else R.string.monitor_incomplete),
                        style = OttoTheme.type.label,
                        color = if (state == MonitorState.Complete) OttoTheme.colors.muted else OttoTheme.colors.onWarning,
                    )
                }
            }
        }
    }
}

@Composable
private fun RenameDialog(current: String, onRename: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rename_title)) },
        text = {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.car_name)) }, singleLine = true)
        },
        confirmButton = { QuietButton(stringResource(R.string.save), { onRename(name.trim()) }, enabled = name.isNotBlank()) },
        dismissButton = { QuietButton(stringResource(R.string.cancel), onDismiss) },
    )
}
