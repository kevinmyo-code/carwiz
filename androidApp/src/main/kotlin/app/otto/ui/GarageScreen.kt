package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import app.otto.garage.CarId
import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun GarageScreen(
    garage: Garage,
    link: LinkState,
    scan: ScanState,
    scanActions: ScanActions,
    onOpen: (CarId) -> Unit,
    onDelete: (CarId) -> Unit,
    onAdd: () -> Unit,
    onShareLog: () -> Unit,
    onDisconnect: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    notificationsOff: Boolean = false,
) {
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    val below = Modifier.padding(top = OttoSpace.section)
    Column(modifier) {
        TopBar(onBack) {
            Text(stringResource(R.string.garage_title), Modifier.weight(1f), style = OttoTheme.type.title, color = OttoTheme.colors.ink)
            SecondButton(stringResource(R.string.add_car), onAdd)
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = OttoSpace.gutter, end = OttoSpace.gutter, bottom = OttoSpace.section),
        ) {
            item {
                Text(
                    stringResource(R.string.garage_intro),
                    Modifier.padding(bottom = OttoSpace.gutter),
                    style = OttoTheme.type.body,
                    color = OttoTheme.colors.muted,
                )
            }
            items(garage.cars, key = { it.id.value }) { car ->
                GarageCarRow(
                    car = car,
                    selected = car.id == garage.selected,
                    onOpen = { onOpen(car.id) },
                    onDelete = { deleting = car.id.value },
                )
            }
            if (garage.cars.isEmpty()) item { Section { Muted(stringResource(R.string.garage_empty)) } }
            if (link != LinkState.Idle) item { LinkStatus(link, onDisconnect, notificationsOff, scanActions.onOpenAppSettings, below) }
            item { ScanPanel(scan, scanActions, below) }
            item { QuietButton(stringResource(R.string.share_debug_log), onShareLog, below) }
        }
    }
    garage.cars.firstOrNull { it.id.value == deleting }?.let { car ->
        DeleteCarSheet(car, onDelete = {
            deleting = null
            onDelete(car.id)
        }, onDismiss = { deleting = null })
    }
}

@Composable
private fun DeleteCarSheet(car: SavedCar, onDelete: () -> Unit, onDismiss: () -> Unit) {
    Sheet(
        title = stringResource(R.string.delete_car_title, car.name),
        onDismiss = onDismiss,
        buttons = {
            SecondButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
            MainButton(stringResource(R.string.delete), onDelete, Modifier.weight(1f))
        },
    ) {
        Text(stringResource(R.string.delete_car_body), style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
    }
}

@PreviewLightDark
@Composable
private fun GaragePreview() {
    OttoTheme {
        GarageScreen(
            garage = Garage(listOf(SavedCar(CarId("Daily driver"), "Daily driver", null, emptyList())), CarId("Daily driver")),
            link = LinkState.Idle,
            scan = ScanState.Idle,
            scanActions = ScanActions({}, {}, {}, {}, {}),
            onOpen = {},
            onDelete = {},
            onAdd = {},
            onShareLog = {},
            onDisconnect = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
