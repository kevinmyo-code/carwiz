package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.garage.criticalGaps
import app.otto.garage.health
import app.otto.garage.logbook
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme
import kotlin.time.Clock

@Composable
fun CarDashboard(
    car: SavedCar,
    units: Units,
    scan: ScanState,
    scanActions: ScanActions,
    callLive: Boolean,
    onBack: () -> Unit,
    onSwitch: () -> Unit,
    onRename: (String) -> Unit,
    onCall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var renaming by rememberSaveable { mutableStateOf(false) }
    val last = car.scans.lastOrNull()
    val below = Modifier.padding(top = OttoSpace.section)
    Column(modifier) {
        TopBar(onBack) {
            CarTitle(car, Modifier.weight(1f))
            SecondButton(stringResource(R.string.switch_car), onSwitch, Modifier.padding(start = OttoSpace.near))
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = OttoSpace.gutter, end = OttoSpace.gutter, top = OttoSpace.near, bottom = OttoSpace.section),
        ) {
            item { HealthBlock(car.health()) }
            item {
                MissingDetailsMarker(
                    car.criticalGaps(Clock.System.now()),
                    Modifier
                        .padding(top = OttoSpace.gutter)
                        .border(OttoStroke.control, OttoTheme.colors.line, OttoTheme.shapes.field)
                        .padding(horizontal = OttoSpace.row),
                )
            }
            last?.let { item { CarGauges(it, below) } }
            item { CodesSection(last?.reads, below) }
            item { HistorySection(car, below) }
            item { MaintenanceSection(car.logbook(), units, below) }
            last?.let { item { ReadingsSection(it.reads, below) } }
            item { CarDetailsSection(car, units, onRename = { renaming = true }, below) }
            item { ScanPanel(scan, scanActions, below) }
        }
        FootBar {
            CallButton(if (callLive) stringResource(R.string.home_return) else stringResource(R.string.call_otto_about, car.name), onCall)
        }
    }
    if (renaming) RenameSheet(car.name, onRename = { onRename(it); renaming = false }, onDismiss = { renaming = false })
}

@Composable
private fun CarTitle(car: SavedCar, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
        Text(car.name, style = OttoTheme.type.title, color = OttoTheme.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            car.vin?.value ?: stringResource(R.string.vin_unknown).uppercase(),
            style = OttoTheme.type.label,
            color = OttoTheme.colors.muted,
        )
    }
}

@PreviewLightDark
@Composable
private fun CarPreview() {
    OttoTheme {
        CarDashboard(
            car = SavedCar(CarId("Daily driver"), "Daily driver", null, emptyList()),
            units = Units.UsCustomary,
            scan = ScanState.Idle,
            scanActions = ScanActions({}, {}, {}, {}, {}),
            callLive = false,
            onBack = {},
            onSwitch = {},
            onRename = {},
            onCall = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
