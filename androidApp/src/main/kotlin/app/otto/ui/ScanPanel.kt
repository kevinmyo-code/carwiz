package app.otto.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.garage.NearbyAdapter
import app.otto.garage.ScanProblem
import app.otto.garage.ScanState
import app.otto.model.Vin
import app.otto.theme.OttoTheme
import kotlin.time.Instant

data class ScanActions(
    val onStart: () -> Unit,
    val onPick: (NearbyAdapter) -> Unit,
    val onFix: (ScanProblem) -> Unit,
    val onOpenAppSettings: () -> Unit,
    val onDismiss: () -> Unit,
)

@Composable
fun ScanPanel(state: ScanState, lastScan: Instant?, actions: ScanActions, modifier: Modifier = Modifier) {
    Section(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(stringResource(R.string.scan_title))
            lastScan?.let { Muted(stringResource(R.string.last_scan, whenText(it))) }
        }
        when (state) {
            ScanState.Idle, is ScanState.Found, is ScanState.NewCar -> {
                Muted(stringResource(R.string.scan_idle))
                MainButton(stringResource(R.string.scan), actions.onStart, Modifier.fillMaxWidth())
            }
            is ScanState.Searching -> Searching(state.adapters, actions)
            is ScanState.ReadingCar -> {
                Muted(stringResource(R.string.scan_reading, state.adapter.name ?: state.adapter.address))
                LinearProgressIndicator(Modifier.fillMaxWidth(), color = OttoTheme.colors.ink, trackColor = OttoTheme.colors.quiet)
            }
            is ScanState.Failed -> Failed(state.problem, actions)
        }
    }
}

@Composable
private fun Searching(adapters: List<NearbyAdapter>, actions: ScanActions) {
    Muted(stringResource(R.string.scan_searching))
    LinearProgressIndicator(Modifier.fillMaxWidth(), color = OttoTheme.colors.ink, trackColor = OttoTheme.colors.quiet)
    adapters.forEach { adapter -> AdapterRow(adapter, onClick = { actions.onPick(adapter) }) }
    QuietButton(stringResource(R.string.close), actions.onDismiss)
}

@Composable
private fun AdapterRow(adapter: NearbyAdapter, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .border(1.dp, OttoTheme.colors.line, OttoTheme.shapes.field)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(adapter.name ?: stringResource(R.string.adapter_unnamed), style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
            Muted(adapter.address)
        }
        Text(stringResource(R.string.scan), style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
    }
}

@Composable
private fun Failed(problem: ScanProblem, actions: ScanActions) {
    val text = problemText(problem)
    Text(stringResource(text.what), style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
    Muted(stringResource(text.tip))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (problem) {
            ScanProblem.NotAllowed -> {
                MainButton(stringResource(R.string.allow), { actions.onFix(problem) })
                SecondButton(stringResource(R.string.app_settings), actions.onOpenAppSettings)
            }
            ScanProblem.BluetoothOff -> MainButton(stringResource(R.string.turn_on_bluetooth), { actions.onFix(problem) })
            ScanProblem.LocationOff -> {
                MainButton(stringResource(R.string.location_settings), { actions.onFix(problem) })
                SecondButton(stringResource(R.string.try_again), actions.onStart)
            }
            else -> MainButton(stringResource(R.string.try_again), actions.onStart)
        }
        QuietButton(stringResource(R.string.close), actions.onDismiss)
    }
}

@Composable
fun NewCarDialog(vin: Vin?, onAdd: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_car_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(vin?.let { stringResource(R.string.new_car_body, it.value) } ?: stringResource(R.string.new_car_body_no_vin))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.car_name)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = { QuietButton(stringResource(R.string.add), { onAdd(name.trim()) }, enabled = name.isNotBlank()) },
        dismissButton = { QuietButton(stringResource(R.string.not_now), onDismiss) },
    )
}
