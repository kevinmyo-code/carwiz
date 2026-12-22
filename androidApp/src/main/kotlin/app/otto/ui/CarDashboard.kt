package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.RepairTap
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.garage.TakeStep
import app.otto.garage.TypedVin
import app.otto.garage.VinSource
import app.otto.garage.buildFacts
import app.otto.garage.guide.checkedRepairGuides
import app.otto.garage.ottosTake
import app.otto.garage.repairToTap
import app.otto.garage.serviceDue
import app.otto.garage.vinSource
import app.otto.model.CarId
import app.otto.model.RepairWorked
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.storage.CarPhoto
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.time.Clock

@Composable
fun CarDashboard(
    car: SavedCar,
    openIssues: List<String>,
    photo: CarPhoto?,
    photoActions: CarPhotoActions,
    units: Units,
    scan: ScanState,
    scanActions: ScanActions,
    callLive: Boolean,
    onBack: () -> Unit,
    onSwitch: () -> Unit,
    onRename: (String) -> Unit,
    vinActions: VinActions,
    onMaintenance: () -> Unit,
    onCall: () -> Unit,
    onAsk: (TakeStep) -> Unit,
    onRepairAnswer: (RepairTap, RepairWorked) -> Unit,
    onLiveData: () -> Unit,
    onDriveHistory: () -> Unit,
    onGuides: () -> Unit,
    onOpenCode: (DtcCode) -> Unit,
    onCodes: () -> Unit,
    onShareScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var renaming by rememberSaveable { mutableStateOf(false) }
    var typingVin by rememberSaveable { mutableStateOf(false) }
    val facts = remember(car, units) { car.carFacts(units, Clock.System.now()) }
    val due = remember(car) { car.serviceDue(Clock.System.now()) }
    val take = remember(car, openIssues) { car.ottosTake(Clock.System.now(), openIssues) }
    val tap = remember(car) { car.repairToTap(Clock.System.now()) }
    val built = remember(car) { car.buildFacts() }
    val last = car.scans.lastOrNull()
    val guides = remember(car.details) { checkedRepairGuides.forCar(car.details).size }
    val below = Modifier.padding(top = OttoSpace.apart)
    Column(modifier) {
        TopBar(onBack) {
            CarTitle(car, Modifier.weight(1f))
            SecondButton(stringResource(R.string.switch_car), onSwitch, Modifier.padding(start = OttoSpace.near))
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.near, bottom = OttoSpace.section),
        ) {
            item { CarStatusBlock(facts) }
            item { MissingDetailsMarker(facts.gaps, below) }
            tap?.let { item { RepairCard(it, onAnswer = { worked -> onRepairAnswer(it, worked) }, below) } }
            item { OttosTakeSection(take, units, onAsk.takeUnless { callLive }, below) }
            item { CodesSection(last?.reads, car.details.make, onOpenCode, below) }
            item {
                ListBlock(below) {
                    OpenRow(stringResource(R.string.codes_entry), stringResource(R.string.codes_entry_about), onCodes)
                    if (last != null) {
                        Rule()
                        ShareScanRow(onShareScan)
                    }
                }
            }
            last?.reads?.bmwEngine?.let { item { BmwCodesSection(it, car.details, below) } }
            item { HistorySection(car, below) }
            item { MaintenanceSection(car, due, units, onMaintenance, below) }
            item { LiveDataEntry(onLiveData, below) }
            item { DriveHistoryRow(onDriveHistory, below) }
            item { RepairGuidesRow(guides, onGuides, below) }
            last?.let { item { ReadingsSection(it.reads, below) } }
            built?.let { item { BuildSection(it, below) } }
            item { CarDetailsSection(car, photo, photoActions, units, onRename = { renaming = true }, onTypeVin = { typingVin = true }, below) }
            item { ScanPanel(scan, scanActions, below) }
        }
        Foot {
            if (callLive) {
                CallPill(stringResource(R.string.home_return), about = null, onCall)
            } else {
                CallPill(stringResource(R.string.call_otto), stringResource(R.string.home_call_about, car.name), onCall)
            }
        }
    }
    if (renaming) RenameSheet(car.name, onRename = { onRename(it); renaming = false }, onDismiss = { renaming = false })
    if (typingVin && car.vinSource != VinSource.Car) VinSheet(car.vin, vinActions, onDismiss = { typingVin = false })
}

@Composable
private fun CarTitle(car: SavedCar, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
        Text(car.name, style = OttoTheme.type.title, color = OttoTheme.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            car.vin?.value ?: stringResource(R.string.vin_unknown),
            style = OttoTheme.type.small,
            color = OttoTheme.colors.muted,
        )
    }
}

@Composable
private fun LiveDataEntry(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    ListBlock(modifier) {
        ListRow(onOpen) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
                Text(stringResource(R.string.live_data), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
                Muted(stringResource(R.string.live_data_about))
            }
            Icon(OttoIcons.ChevronRight, contentDescription = null, tint = OttoTheme.colors.muted)
        }
    }
}

@Composable
private fun DriveHistoryRow(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    ListBlock(modifier) {
        ListRow(onOpen) {
            Text(stringResource(R.string.drive_history), Modifier.weight(1f), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            Icon(OttoIcons.ChevronRight, contentDescription = null, tint = OttoTheme.colors.muted)
        }
    }
}

@Composable
private fun RepairGuidesRow(guides: Int, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    ListBlock(modifier) {
        OpenRow(
            stringResource(R.string.repair_guides),
            if (guides == 0) stringResource(R.string.repair_guides_none) else pluralStringResource(R.plurals.repair_guides_count, guides, guides),
            onOpen,
        )
    }
}

@PreviewLightDark
@Composable
private fun CarPreview() {
    OttoTheme {
        CarDashboard(
            car = SavedCar(CarId("Daily driver"), "Daily driver", null, emptyList()),
            openIssues = emptyList(),
            photo = null,
            photoActions = CarPhotoActions({}, {}, {}),
            units = Units.UsCustomary,
            scan = ScanState.Idle,
            scanActions = ScanActions({}, {}, {}, {}, {}),
            callLive = false,
            onBack = {},
            onSwitch = {},
            onRename = {},
            vinActions = VinActions({ TypedVin.Empty }, {}),
            onMaintenance = {},
            onCall = {},
            onAsk = {},
            onRepairAnswer = { _, _ -> },
            onLiveData = {},
            onDriveHistory = {},
            onGuides = {},
            onOpenCode = {},
            onCodes = {},
            onShareScan = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
