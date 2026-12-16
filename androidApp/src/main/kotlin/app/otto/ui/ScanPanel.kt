package app.otto.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import app.otto.R
import app.otto.garage.NearbyAdapter
import app.otto.garage.ScanProblem
import app.otto.garage.ScanState
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme
import app.otto.voice.AdapterPicks

data class ScanActions(
    val onStart: () -> Unit,
    val onPick: (NearbyAdapter) -> Unit,
    val onFix: (ScanProblem) -> Unit,
    val onOpenAppSettings: () -> Unit,
    val onDismiss: () -> Unit,
)

@Composable
fun ScanPanel(state: ScanState, actions: ScanActions, modifier: Modifier = Modifier) {
    Section(modifier) {
        SectionTitle(stringResource(R.string.scan_title))
        when (state) {
            ScanState.Idle, is ScanState.Found, is ScanState.NewCar -> {
                Muted(stringResource(R.string.scan_idle))
                MainButton(stringResource(R.string.scan), actions.onStart, Modifier.fillMaxWidth())
            }
            is ScanState.Searching -> Searching(state.adapters, actions)
            is ScanState.ReadingCar -> {
                Muted(stringResource(R.string.scan_reading, state.adapter.label))
                CallMeter(MeterMotion.Thinking)
            }
            is ScanState.Failed -> Failed(state.problem, actions)
        }
    }
}

@Composable
private fun Searching(adapters: List<NearbyAdapter>, actions: ScanActions) {
    Muted(stringResource(R.string.scan_searching))
    CallMeter(MeterMotion.Thinking)
    adapters.forEach { adapter -> AdapterRow(adapter, onClick = { actions.onPick(adapter) }) }
    QuietButton(stringResource(R.string.close), actions.onDismiss)
}

@Composable
private fun AdapterRow(adapter: NearbyAdapter, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = OttoSize.menuRow)
            .border(OttoStroke.control, OttoTheme.colors.line, OttoTheme.shapes.field)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = OttoSpace.gutter, vertical = OttoSpace.tight),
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
    Banner(stringResource(text.what), line = stringResource(text.tip)) {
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
            ScanProblem.NewStandard -> Unit
            else -> MainButton(stringResource(R.string.try_again), actions.onStart)
        }
        QuietButton(stringResource(R.string.close), actions.onDismiss)
    }
    if (problem == ScanProblem.NoAdapterFound) Muted(stringResource(R.string.problem_no_adapter_listing, AdapterPicks.LISTING_WORDS))
}
