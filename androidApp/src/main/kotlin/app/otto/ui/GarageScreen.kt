package app.otto.ui

import androidx.compose.foundation.background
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
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.garage.SelectedCar
import app.otto.model.CarId
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun GarageScreen(
    garage: Garage,
    link: LinkState,
    held: NearbyAdapter?,
    scan: ScanState,
    scanActions: ScanActions,
    callLive: Boolean,
    onSelect: (CarId) -> Unit,
    onOpen: (CarId) -> Unit,
    onAnotherCar: () -> Unit,
    onDelete: (CarId) -> Unit,
    onAdd: () -> Unit,
    onShareLog: () -> Unit,
    onDisconnect: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    notificationsOff: Boolean = false,
) {
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    val below = Modifier.padding(top = OttoSpace.apart)
    Column(modifier) {
        TopBar(onBack) {
            Text(stringResource(R.string.garage_title), Modifier.weight(1f), style = OttoTheme.type.title, color = OttoTheme.colors.ink)
            SecondButton(stringResource(R.string.add_car), onAdd, enabled = !callLive)
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.section),
        ) {
            item {
                Text(
                    stringResource(R.string.garage_intro),
                    Modifier.padding(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.gutter),
                    style = OttoTheme.type.body,
                    color = OttoTheme.colors.muted,
                )
            }
            if (callLive) item { Muted(stringResource(R.string.garage_locked_in_call), Modifier.padding(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.gutter)) }
            item {
                ListBlock {
                    if (garage.cars.isEmpty()) BlockLine(stringResource(R.string.garage_empty))
                    garage.cars.forEach { car ->
                        GarageCarRow(
                            car = car,
                            selected = garage.selected == SelectedCar.Own(car.id),
                            onOpen = {
                                if (!callLive) onSelect(car.id)
                                onOpen(car.id)
                            },
                            onDelete = { deleting = car.id.value },
                        )
                        Rule()
                    }
                    AnotherCarRow(selected = garage.selected is SelectedCar.AnotherCar, enabled = !callLive, onPick = onAnotherCar)
                }
            }
            if (link != LinkState.Idle) item { LinkStatus(link, held, onDisconnect, notificationsOff, scanActions.onOpenAppSettings, below) }
            item { ScanPanel(scan, scanActions, below) }
            item { QuietButton(stringResource(R.string.share_debug_log), onShareLog, below) }
        }
    }
    garage.cars.firstOrNull { it.id.value == deleting }?.let { car ->
        DeleteSheet(
            title = stringResource(R.string.delete_car_title, car.name),
            body = stringResource(R.string.delete_car_body),
            onDelete = {
                deleting = null
                onDelete(car.id)
            },
            onDismiss = { deleting = null },
        )
    }
}

@PreviewLightDark
@Composable
private fun GaragePreview() {
    OttoTheme {
        GarageScreen(
            garage = Garage(listOf(SavedCar(CarId("Daily driver"), "Daily driver", null, emptyList())), SelectedCar.Own(CarId("Daily driver"))),
            link = LinkState.Idle,
            held = null,
            scan = ScanState.Idle,
            scanActions = ScanActions({}, {}, {}, {}, {}),
            callLive = false,
            onSelect = {},
            onOpen = {},
            onAnotherCar = {},
            onDelete = {},
            onAdd = {},
            onShareLog = {},
            onDisconnect = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
