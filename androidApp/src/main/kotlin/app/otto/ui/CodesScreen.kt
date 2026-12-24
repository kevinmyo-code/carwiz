package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.R
import app.otto.garage.ClearEnd
import app.otto.garage.ClearRefusal
import app.otto.garage.CodesPage
import app.otto.garage.CodesStart
import app.otto.garage.CodesStep
import app.otto.garage.SavedCar
import app.otto.garage.Scan
import app.otto.garage.ScanMiss
import app.otto.garage.busy
import app.otto.model.CarId
import app.otto.obd.DtcCode
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

data class CodesActions(val onScan: () -> Unit, val onClear: () -> Unit, val onConfirm: () -> Unit, val onCancel: () -> Unit)

@Composable
fun CodesRoute(
    car: SavedCar,
    picked: Boolean,
    open: (CarId) -> CodesPage,
    start: CodesStart?,
    onStarted: () -> Unit,
    onOpenCode: (DtcCode) -> Unit,
    onShare: () -> Unit,
    onAdapter: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val page = remember(car.id) { open(car.id) }
    val step by page.step.collectAsStateWithLifecycle()
    LaunchedEffect(page, start) {
        page.start(start ?: return@LaunchedEffect)
        onStarted()
    }
    val actions = remember(page) { CodesActions(page::scan, page::askToClear, page::confirm, page::cancel) }
    CodesScreen(car, picked, step, actions, onOpenCode, onShare, onAdapter, onBack, modifier)
}

@Composable
fun CodesScreen(
    car: SavedCar,
    picked: Boolean,
    step: CodesStep,
    actions: CodesActions,
    onOpenCode: (DtcCode) -> Unit,
    onShare: () -> Unit,
    onAdapter: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val last = car.scans.lastOrNull()
    val free = !step.busy && step !is CodesStep.Asking
    Column(modifier) {
        TopBar(onBack)
        ScreenTitle(stringResource(R.string.codes_title), line = titleLine(step, last))
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            if (step.busy) item { Block { ScanSweep() } }
            stepNote(step)?.let { item { StepNoteBlock(it, onAdapter) } }
            item { CodesSection(last?.reads, car.details.make, onOpenCode) }
            if (last != null) item { ListBlock { ShareScanRow(onShare) } }
            if (!picked) item { Note(stringResource(R.string.clear_only_selected, car.name)) }
        }
        Foot {
            CompositionLocalProvider(LocalButtonHeight provides OttoSize.footButton) {
                CodesButtons(actions.onScan, actions.onClear.takeIf { picked && last != null }, enabled = free)
            }
        }
    }
    (step as? CodesStep.Asking)?.let { ClearSheet(it.stored, car.details.make, actions) }
}

@Composable
private fun titleLine(step: CodesStep, last: Scan?): String = when (step) {
    CodesStep.Scanning -> stringResource(R.string.codes_scanning)
    CodesStep.Checking -> stringResource(R.string.codes_checking)
    CodesStep.Clearing -> stringResource(R.string.codes_clearing)
    else -> last?.let { stringResource(R.string.codes_scanned, whenText(it.at)) } ?: stringResource(R.string.codes_not_scanned)
}

private class StepNote(@StringRes val title: Int, @StringRes val body: Int, val needsAdapter: Boolean = false)

private fun stepNote(step: CodesStep): StepNote? = when (step) {
    is CodesStep.ScanFailed -> StepNote(R.string.scan_failed_title, missText(step.why), needsAdapter = step.why == ScanMiss.NoAdapter)
    is CodesStep.Refused -> StepNote(R.string.not_cleared_title, refusalText(step.why), needsAdapter = step.why == ClearRefusal.NoAdapter)
    is CodesStep.Ended -> when (step.clear.end) {
        ClearEnd.Cleared -> StepNote(R.string.codes_cleared_title, R.string.codes_cleared)
        is ClearEnd.CameBack -> StepNote(R.string.codes_came_back_title, R.string.codes_came_back)
        ClearEnd.Unconfirmed -> StepNote(R.string.codes_unconfirmed_title, R.string.codes_unconfirmed)
    }
    CodesStep.Idle, CodesStep.Scanning, CodesStep.Checking, is CodesStep.Asking, CodesStep.Clearing -> null
}

@StringRes
private fun missText(why: ScanMiss): Int = when (why) {
    ScanMiss.NoAdapter -> R.string.scan_missed_no_adapter
    ScanMiss.NoAnswer -> R.string.scan_missed_no_answer
    ScanMiss.CodesNotRead -> R.string.scan_missed_codes_not_read
    ScanMiss.AnotherCar -> R.string.scan_missed_another_car
    ScanMiss.VinNotRead -> R.string.scan_missed_vin_not_read
}

@StringRes
private fun refusalText(why: ClearRefusal): Int = when (why) {
    ClearRefusal.NoAdapter -> R.string.clear_refused_no_adapter
    ClearRefusal.NoCar -> R.string.clear_refused_no_car
    ClearRefusal.AnotherCar -> R.string.clear_refused_another_car
    ClearRefusal.CarUnknown -> R.string.clear_refused_car_unknown
    ClearRefusal.NotAnswering -> R.string.clear_refused_not_answering
    ClearRefusal.NothingStored -> R.string.clear_refused_nothing_stored
    ClearRefusal.Moving -> R.string.clear_refused_moving
    ClearRefusal.SpeedUnknown -> R.string.clear_refused_speed_unknown
    ClearRefusal.CarRefused -> R.string.clear_refused_car_refused
}

@Composable
private fun StepNoteBlock(note: StepNote, onAdapter: () -> Unit) {
    Block {
        Text(stringResource(note.title), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        Text(stringResource(note.body), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
        if (note.needsAdapter) OpenAdapterButton(onAdapter)
    }
}

@Composable
private fun ClearSheet(stored: List<DtcCode>, make: String?, actions: CodesActions) {
    Sheet(
        title = stringResource(R.string.clear_codes_title),
        onDismiss = actions.onCancel,
        buttons = {
            SecondButton(stringResource(R.string.cancel), actions.onCancel, Modifier.weight(1f))
            MainButton(stringResource(R.string.clear_codes), actions.onConfirm, Modifier.weight(1f))
        },
    ) {
        Text(pluralStringResource(R.plurals.clear_codes_stored, stored.size, stored.size), style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
        Column {
            Ruled(stored) { CodeLines(it.value, codeMeaning(it, make), OttoTheme.colors.ink) {} }
        }
        Text(pluralStringResource(R.plurals.clear_codes_warning, stored.size), style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
    }
}

@PreviewLightDark
@Composable
private fun CodesPreview() {
    OttoTheme {
        CodesScreen(
            car = SavedCar(CarId("Daily driver"), "Daily driver", null, emptyList()),
            picked = true,
            step = CodesStep.Idle,
            actions = CodesActions({}, {}, {}, {}),
            onOpenCode = {},
            onShare = {},
            onAdapter = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
