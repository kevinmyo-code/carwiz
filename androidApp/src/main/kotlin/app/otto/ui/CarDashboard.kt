package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.CodesStart
import app.otto.garage.RepairTap
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.garage.SheetCheck
import app.otto.garage.TakeStep
import app.otto.garage.TypedVin
import app.otto.garage.VinSource
import app.otto.garage.buildFacts
import app.otto.garage.criticalGaps
import app.otto.garage.guide.checkedRepairGuides
import app.otto.garage.healthTimeline
import app.otto.garage.needsWork
import app.otto.garage.ottosTake
import app.otto.garage.repairToTap
import app.otto.garage.serviceDue
import app.otto.garage.vinSource
import app.otto.model.CarId
import app.otto.model.RepairWorked
import app.otto.model.Units
import app.otto.storage.CarPhoto
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.time.Clock
import kotlinx.datetime.TimeZone

class CarActions(
    val photo: CarPhotoActions,
    val scan: ScanActions,
    val vin: VinActions,
    val sheet: BuildSheetActions,
    val onRename: (String) -> Unit,
    val onAsk: (TakeStep) -> Unit,
    val onRepairAnswer: (RepairTap, RepairWorked) -> Unit,
    val onCodes: (CodesStart) -> Unit,
    val onNotMine: () -> Unit,
    val onDelete: () -> Unit,
)

private const val HOT_ENGINE = "hot engine"

private enum class CarSheet { Rename, Vin, Delete }

@Composable
fun CarDashboard(
    car: SavedCar,
    picked: Boolean,
    openIssues: List<String>,
    photo: CarPhoto?,
    units: Units,
    hotAt: Double?,
    scan: ScanState,
    callLive: Boolean,
    synced: Boolean,
    actions: CarActions,
    onGo: (Route) -> Unit,
    modifier: Modifier = Modifier,
    asks: (@Composable () -> Unit)? = null,
) {
    var sheet by rememberSaveable { mutableStateOf<CarSheet?>(null) }
    var optionsSheet by rememberSaveable { mutableStateOf<OptionsSheet?>(null) }
    val gaps = remember(car) { car.criticalGaps(Clock.System.now()) }
    val due = remember(car) { car.serviceDue(Clock.System.now()) }
    val take = remember(car, openIssues) { car.ottosTake(Clock.System.now(), openIssues) }
    val tap = remember(car) { car.repairToTap(Clock.System.now()) }
    val built = remember(car) { car.buildFacts() }
    val health = remember(car) { car.healthTimeline(Clock.System.now(), TimeZone.currentSystemDefault()) }
    val reads = car.scans.lastOrNull()?.reads
    val below = Modifier.padding(top = OttoSpace.apart)
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.tight, bottom = OttoSpace.section),
    ) {
        item { CarStage(car.name, photo, actions.photo) }
        hotAt?.let { item(key = HOT_ENGINE) { HotEngineBlock(it, units, below) } }
        item { CarHealth(car, units, below) }
        item { MissingDetailsMarker(gaps, onOpen = { onGo(Route.EditDetails(car.id)) }, below) }
        asks?.let { item { Box(below) { it() } } }
        item { CarTiles(car, onGo, below) }
        item {
            CodesButtons(
                onScan = { actions.onCodes(CodesStart.Scan) },
                onClear = { actions.onCodes(CodesStart.AskToClear) }.takeIf { picked && reads?.storesCodes() == true },
                below,
            )
        }
        tap?.let { item { RepairCard(it, onAnswer = { worked -> actions.onRepairAnswer(it, worked) }, below) } }
        item { OttosTakeSection(take, units, actions.onAsk.takeUnless { callLive }, below) }
        if (reads != null && reads.codeCount() != 0) item { CodesSection(reads, car.details.make, onOpen = { onGo(Route.TroubleCode(car.id, it)) }, below) }
        reads?.bmwEngine?.let { item { BmwCodesSection(it, car.details, below) } }
        health?.takeIf { it.fillsABlock }?.let { item { HealthHistoryBlock(it, car.details.make, onOpen = { onGo(Route.HealthHistory(car.id)) }, below) } }
        item { CheckCarBlock(onOpen = { onGo(it.route(car.id)) }, below) }
        if (due.any { it.needsWork }) item { MaintenanceSection(car, due, units, onOpen = { onGo(Route.Maintenance(car.id)) }, below) }
        item { CarPapers(car, scanned = reads != null, onGo, below) }
        reads?.let { item { ReadingsSection(it, below) } }
        built?.let { item { BuildSection(it, below) } }
        item { FactoryOptionsSection(car.buildSheet, onOpen = { optionsSheet = it }, below) }
        item {
            CarDetailsSection(
                car,
                units,
                onRename = { sheet = CarSheet.Rename },
                onTypeVin = { sheet = CarSheet.Vin },
                onEditDetails = { onGo(Route.EditDetails(car.id)) },
                onDelete = { sheet = CarSheet.Delete }.takeUnless { callLive },
                below,
            )
        }
        item { ScanPanel(scan, actions.scan, below) }
        if (!callLive) item { OtherCars(onAddCar = { onGo(Route.AddCar) }, actions.onNotMine, below) }
    }
    CarSheets(car, sheet, synced, actions, onClose = { sheet = null })
    FactoryOptionsSheets(optionsSheet, car.buildSheet, actions.sheet, onOpen = { optionsSheet = it })
}

@Composable
private fun CarPapers(car: SavedCar, scanned: Boolean, onGo: (Route) -> Unit, modifier: Modifier = Modifier) {
    val guides = remember(car.details) { checkedRepairGuides.forCar(car.details).size }
    ListBlock(modifier) {
        OpenRow(
            stringResource(R.string.repair_guides),
            if (guides == 0) stringResource(R.string.repair_guides_none) else pluralStringResource(R.plurals.repair_guides_count, guides, guides),
            onOpen = { onGo(Route.RepairGuides(car.id)) },
        )
        if (scanned) {
            Rule()
            ShareScanRow(onOpen = { onGo(Route.ShareScan(Route.Car(car.id))) })
        }
    }
}

@Composable
private fun OtherCars(onAddCar: () -> Unit, onNotMine: () -> Unit, modifier: Modifier = Modifier) {
    ListBlock(modifier) {
        OpenRow(stringResource(R.string.add_car_title), stringResource(R.string.add_car_line), onAddCar)
        Rule()
        OpenRow(stringResource(R.string.another_car), stringResource(R.string.another_car_line), onNotMine)
    }
}

@Composable
private fun CarSheets(car: SavedCar, open: CarSheet?, synced: Boolean, actions: CarActions, onClose: () -> Unit) {
    when (open) {
        CarSheet.Rename -> RenameSheet(car.name, onRename = { actions.onRename(it); onClose() }, onDismiss = onClose)
        CarSheet.Vin -> if (car.vinSource != VinSource.Car) VinSheet(car.vin, actions.vin, onDismiss = onClose)
        CarSheet.Delete -> DeleteSheet(
            title = stringResource(R.string.delete_car_title, car.name),
            body = stringResource(R.string.delete_car_body),
            onDelete = {
                onClose()
                actions.onDelete()
            },
            onDismiss = onClose,
            secondBody = stringResource(R.string.delete_on_all_phones).takeIf { synced },
        )
        null -> Unit
    }
}

@PreviewLightDark
@Composable
private fun CarPreview() {
    OttoTheme {
        CarDashboard(
            car = SavedCar(CarId("Daily driver"), "Daily driver", null, emptyList()),
            picked = true,
            openIssues = emptyList(),
            photo = null,
            units = Units.UsCustomary,
            hotAt = null,
            scan = ScanState.Idle,
            callLive = false,
            synced = false,
            actions = CarActions(
                CarPhotoActions({}, {}, {}, {}),
                ScanActions({}, {}, {}, {}, {}),
                VinActions({ TypedVin.Empty }, {}),
                BuildSheetActions(synced = false, check = { SheetCheck.NoOptions }, onSave = {}, onRemove = {}),
                {}, {}, { _, _ -> }, {}, {}, {},
            ),
            onGo = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
