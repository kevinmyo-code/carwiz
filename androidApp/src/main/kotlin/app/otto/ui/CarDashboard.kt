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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.garage.logbook
import app.otto.garage.serviceDue
import app.otto.model.CarId
import app.otto.model.ServiceEntry
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.storage.CarPhoto
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

@Composable
fun CarDashboard(
    car: SavedCar,
    photo: CarPhoto?,
    photoActions: CarPhotoActions,
    units: Units,
    scan: ScanState,
    scanActions: ScanActions,
    callLive: Boolean,
    onBack: () -> Unit,
    onSwitch: () -> Unit,
    onRename: (String) -> Unit,
    onLog: (ServiceEntry) -> Unit,
    onCall: () -> Unit,
    onLiveData: () -> Unit,
    onDriveHistory: () -> Unit,
    onOpenCode: (DtcCode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var renaming by rememberSaveable { mutableStateOf(false) }
    var logging by rememberSaveable { mutableStateOf(false) }
    val facts = remember(car, units) { car.carFacts(units, Clock.System.now()) }
    val due = remember(car) { car.serviceDue(Clock.System.now()) }
    val last = car.scans.lastOrNull()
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
            item { CodesSection(last?.reads, onOpenCode, below) }
            item { HistorySection(car, below) }
            item { MaintenanceSection(car.logbook(), due, units, onAdd = { logging = true }, below) }
            item { LiveDataEntry(onLiveData, below) }
            item { DriveHistoryRow(onDriveHistory, below) }
            last?.let { item { ReadingsSection(it.reads, below) } }
            item { CarDetailsSection(car, photo, photoActions, units, onRename = { renaming = true }, below) }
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
    if (logging) LogbookEntrySheet(Clock.System.todayIn(TimeZone.currentSystemDefault()), units, onSave = { onLog(it); logging = false }, onDismiss = { logging = false })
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

@PreviewLightDark
@Composable
private fun CarPreview() {
    OttoTheme {
        CarDashboard(
            car = SavedCar(CarId("Daily driver"), "Daily driver", null, emptyList()),
            photo = null,
            photoActions = CarPhotoActions({}, {}, {}),
            units = Units.UsCustomary,
            scan = ScanState.Idle,
            scanActions = ScanActions({}, {}, {}, {}, {}),
            callLive = false,
            onBack = {},
            onSwitch = {},
            onRename = {},
            onLog = {},
            onCall = {},
            onLiveData = {},
            onDriveHistory = {},
            onOpenCode = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
