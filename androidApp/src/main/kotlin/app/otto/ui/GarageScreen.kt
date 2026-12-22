package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.garage.SelectedCar
import app.otto.garage.criticalGaps
import app.otto.model.CarId
import app.otto.storage.CarPhoto
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.time.Clock

@Composable
fun GarageScreen(
    garage: Garage,
    photos: Map<CarId, CarPhoto>,
    link: LinkState,
    held: NearbyAdapter?,
    scan: ScanState,
    scanActions: ScanActions,
    callLive: Boolean,
    synced: Boolean,
    onSelect: (CarId) -> Unit,
    onOpen: (CarId) -> Unit,
    onEditDetails: (CarId) -> Unit,
    onAnotherCar: () -> Unit,
    onDelete: (CarId) -> Unit,
    onAdd: () -> Unit,
    onShareLog: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenAdapter: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    notificationsOff: Boolean = false,
) {
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    val onPage = Modifier.padding(horizontal = OttoSpace.row)
    Column(modifier) {
        TopBar(onBack) {
            Spacer(Modifier.weight(1f))
            MainButton(stringResource(R.string.add_car), onAdd, enabled = !callLive)
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.near, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            item {
                Column(onPage.padding(bottom = OttoSpace.near), verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
                    Text(stringResource(R.string.garage_title), Modifier.semantics { heading() }, style = OttoTheme.type.title, color = OttoTheme.colors.ink)
                    Text(stringResource(R.string.garage_intro), style = OttoTheme.type.body, color = OttoTheme.colors.muted)
                    if (callLive) Muted(stringResource(R.string.garage_locked_in_call))
                }
            }
            if (garage.cars.isEmpty()) item { Text(stringResource(R.string.garage_empty), onPage, style = OttoTheme.type.body, color = OttoTheme.colors.muted) }
            garage.cars.forEach { car ->
                val open = {
                    if (!callLive) onSelect(car.id)
                    onOpen(car.id)
                }
                item(key = car.id.value) {
                    GarageCarBlock(car, photos[car.id], selected = garage.selected == SelectedCar.Own(car.id), onOpen = open, onDelete = { deleting = car.id.value }.takeUnless { callLive })
                }
                val gaps = car.criticalGaps(Clock.System.now())
                if (gaps.isNotEmpty()) item { MissingDetailsMarker(gaps, onOpen = { onEditDetails(car.id) }) }
            }
            item { AnotherCarBlock(selected = garage.selected is SelectedCar.AnotherCar, enabled = !callLive, onPick = onAnotherCar) }
            if (link != LinkState.Idle) item { LinkStatus(link, held, onDisconnect, notificationsOff, scanActions.onOpenAppSettings, onOpenAdapter) }
            item { ScanPanel(scan, scanActions) }
            item { QuietButton(stringResource(R.string.share_debug_log), onShareLog) }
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
            secondBody = stringResource(R.string.delete_on_all_phones).takeIf { synced },
        )
    }
}

@PreviewLightDark
@Composable
private fun GaragePreview() {
    OttoTheme {
        GarageScreen(
            garage = Garage(listOf(SavedCar(CarId("Daily driver"), "Daily driver", null, emptyList())), SelectedCar.Own(CarId("Daily driver"))),
            photos = emptyMap(),
            link = LinkState.Idle,
            held = null,
            scan = ScanState.Idle,
            scanActions = ScanActions({}, {}, {}, {}, {}),
            callLive = false,
            synced = false,
            onSelect = {},
            onOpen = {},
            onEditDetails = {},
            onAnotherCar = {},
            onDelete = {},
            onAdd = {},
            onShareLog = {},
            onDisconnect = {},
            onOpenAdapter = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
