package app.otto.ui

import androidx.compose.foundation.background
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
    Block(modifier, head = stringResource(R.string.scan_title)) {
        when (state) {
            ScanState.Idle, is ScanState.Found, is ScanState.NewCar -> {
                Muted(stringResource(R.string.scan_idle))
                MainButton(stringResource(R.string.scan), actions.onStart)
            }
            is ScanState.Searching -> ScanSearching(state.adapters, actions, pickWord = stringResource(R.string.scan))
            is ScanState.Seen -> ScanSeen(state.adapters, actions, pickWord = stringResource(R.string.scan))
            is ScanState.ReadingCar -> ScanReading(state.adapter)
            is ScanState.Failed -> ScanFailed(state.problem, actions)
        }
    }
}

@Composable
fun ScanSearching(adapters: List<NearbyAdapter>, actions: ScanActions, pickWord: String, inUse: NearbyAdapter? = null) {
    Muted(stringResource(R.string.scan_searching))
    CallMeter(MeterMotion.Thinking, MeterSurface.Page)
    AdapterRows(adapters, actions, pickWord, inUse)
    QuietButton(stringResource(R.string.close), actions.onDismiss, Modifier.wordsAtStart())
}

@Composable
fun ScanSeen(adapters: List<NearbyAdapter>, actions: ScanActions, pickWord: String, inUse: NearbyAdapter? = null) {
    Muted(stringResource(R.string.scan_seen))
    AdapterRows(adapters, actions, pickWord, inUse)
    MainButton(stringResource(R.string.search_again), actions.onStart)
    QuietButton(stringResource(R.string.close), actions.onDismiss, Modifier.wordsAtStart())
}

@Composable
private fun AdapterRows(adapters: List<NearbyAdapter>, actions: ScanActions, pickWord: String, inUse: NearbyAdapter?) {
    val inUseWord = stringResource(R.string.adapter_in_use)
    adapters.forEach { adapter ->
        if (adapter.address == inUse?.address) AdapterRow(adapter, inUseWord, onClick = null)
        else AdapterRow(adapter, pickWord, onClick = { actions.onPick(adapter) })
    }
}

@Composable
fun ScanReading(adapter: NearbyAdapter) {
    Muted(stringResource(R.string.scan_reading, adapter.label))
    CallMeter(MeterMotion.Thinking, MeterSurface.Page)
}

@Composable
private fun AdapterRow(adapter: NearbyAdapter, word: String, onClick: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = OttoSize.menuRow)
            .background(OttoTheme.colors.sunk, OttoTheme.shapes.field)
            .then(if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick))
            .padding(horizontal = OttoSpace.gutter, vertical = OttoSpace.tight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(adapter.name ?: stringResource(R.string.adapter_unnamed), style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
            Muted(adapter.address)
        }
        Text(word, style = OttoTheme.type.strong, color = if (onClick == null) OttoTheme.colors.muted else OttoTheme.colors.ink)
    }
}

@Composable
fun ScanFailed(problem: ScanProblem, actions: ScanActions) {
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
