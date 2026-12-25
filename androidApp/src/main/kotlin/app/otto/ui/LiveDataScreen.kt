package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.R
import app.otto.garage.AdapterPlace
import app.otto.garage.BoardStatus
import app.otto.garage.LiveBoard
import app.otto.garage.LiveValue
import app.otto.garage.TracePoint
import app.otto.garage.ValueStats
import app.otto.model.Units
import app.otto.obd.LivePid
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlinx.coroutines.launch

@Composable
fun LiveDataRoute(viewModel: GarageViewModel, units: Units, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val board by remember(viewModel, units) { viewModel.liveBoard(units) }.collectAsStateWithLifecycle(LiveBoard.Starting)
    var frozen by remember { mutableStateOf<LiveBoard?>(null) }
    var focus by rememberSaveable { mutableStateOf<LivePid?>(null) }
    LifecycleStartEffect(viewModel) {
        viewModel.showLive(true)
        onStopOrDispose { viewModel.showLive(false) }
    }
    LiveDataScreen(
        board = frozen ?: board,
        focus = focus,
        paused = frozen != null,
        onFocus = { focus = it },
        onPause = { frozen = if (frozen == null) board else null },
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun LiveDataScreen(
    board: LiveBoard,
    focus: LivePid?,
    paused: Boolean,
    onFocus: (LivePid) -> Unit,
    onPause: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shown = board.focus(focus)
    val inARow = tilesInARow()
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val focusAtTheTop: (LivePid) -> Unit = { pid ->
        onFocus(pid)
        scope.launch { list.animateScrollToItem(0) }
    }
    Column(modifier) {
        TopBar(onBack)
        StatusTitle(board.status, paused)
        LazyColumn(
            state = list,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            shown?.let { item { FocusBlock(it) } }
            items(board.others(focus).chunked(inARow)) { row -> TileRow(row, focusAtTheTop) }
        }
        if (shown != null) {
            Foot {
                CompositionLocalProvider(LocalButtonHeight provides OttoSize.footButton) {
                    MainButton(stringResource(if (paused) R.string.live_resume else R.string.live_pause), onPause, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun StatusTitle(status: BoardStatus, paused: Boolean) {
    val colors = OttoTheme.colors
    val look: Pair<String, Color?> = when (status) {
        is BoardStatus.Reading -> if (paused) stringResource(R.string.live_paused) to colors.muted else readingLine(status) to colors.ink
        BoardStatus.Starting -> stringResource(R.string.live_starting) to colors.muted
        BoardStatus.NoAdapter -> stringResource(R.string.live_no_adapter) to null
        BoardStatus.CarSilent -> stringResource(R.string.live_car_silent) to null
        BoardStatus.NothingSupported -> stringResource(R.string.live_nothing_supported) to null
    }
    ScreenTitle(stringResource(R.string.live_data), line = look.first, lamp = look.second)
}

@Composable
private fun readingLine(reading: BoardStatus.Reading): String = when (val place = reading.place) {
    is AdapterPlace.GarageCar -> pluralStringResource(R.plurals.live_reading_named_car, reading.values, reading.values, place.car.name)
    AdapterPlace.GuestCar, is AdapterPlace.UnknownCar -> pluralStringResource(R.plurals.live_reading_another_car, reading.values, reading.values)
    AdapterPlace.PickedCar, AdapterPlace.CarWithoutVin, AdapterPlace.NotReadYet, AdapterPlace.NewCar ->
        pluralStringResource(R.plurals.live_reading, reading.values, reading.values)
}

@PreviewLightDark
@Composable
private fun LiveDataPreview() {
    val rise = List(PREVIEW_POINTS) { TracePoint(it / (PREVIEW_POINTS - 1.0), it / (PREVIEW_POINTS - 1.0)) }
    val gap = rise.mapIndexed { index, point -> if (index == PREVIEW_POINTS / 2) point.copy(y = null) else point }
    OttoTheme {
        LiveDataScreen(
            board = LiveBoard(
                BoardStatus.Reading(3),
                listOf(
                    LiveValue(LivePid.CoolantTemperature, "Coolant temperature", "°C", "91", ValueStats("86", "93", "90"), rise),
                    LiveValue(LivePid.EngineSpeed, "Engine speed", "rpm", "820", ValueStats("760", "2,410", "1,040"), gap),
                    LiveValue(LivePid.ControlModuleVoltage, "Control module voltage", "V", null, null, emptyList()),
                ),
            ),
            focus = null,
            paused = false,
            onFocus = {},
            onPause = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}

private const val PREVIEW_POINTS = 12
