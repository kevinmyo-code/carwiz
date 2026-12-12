package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.garage.CarId
import app.otto.garage.Garage
import app.otto.garage.Health
import app.otto.garage.LinkState
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.garage.health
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
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    notificationsOff: Boolean = false,
) {
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.garage_title), style = OttoTheme.type.title, color = OttoTheme.colors.ink, modifier = Modifier.weight(1f))
                MainButton(stringResource(R.string.add_car), onAdd)
                IconButton(onClick = onSettings) {
                    Icon(OttoIcons.Settings, contentDescription = stringResource(R.string.settings), tint = OttoTheme.colors.ink)
                }
            }
        }
        item { Muted(stringResource(R.string.garage_intro)) }
        if (link != LinkState.Idle) item { LinkStatus(link, onDisconnect, notificationsOff, scanActions.onOpenAppSettings) }
        items(garage.cars, key = { it.id.value }) { car ->
            CarRow(
                car = car,
                selected = car.id == garage.selected,
                onOpen = { onOpen(car.id) },
                onDelete = { deleting = car.id.value },
            )
        }
        if (garage.cars.isEmpty()) item { Section { Muted(stringResource(R.string.garage_empty)) } }
        item { ScanPanel(scan, lastScan = null, actions = scanActions) }
        item { QuietButton(stringResource(R.string.share_debug_log), onShareLog) }
    }
    garage.cars.firstOrNull { it.id.value == deleting }?.let { car ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_car_title, car.name)) },
            text = { Text(stringResource(R.string.delete_car_body)) },
            confirmButton = {
                QuietButton(stringResource(R.string.delete), {
                    deleting = null
                    onDelete(car.id)
                })
            },
            dismissButton = { QuietButton(stringResource(R.string.cancel), { deleting = null }) },
        )
    }
}

@Composable
private fun CarRow(car: SavedCar, selected: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    val health = car.health()
    val openLabel = stringResource(R.string.open_car, car.name)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(OttoTheme.colors.card, OttoTheme.shapes.card)
            .border(2.dp, if (selected) OttoTheme.colors.ink else Color.Transparent, OttoTheme.shapes.card)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .clickable(role = Role.Button, onClick = onOpen)
                .semantics { contentDescription = openLabel },
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        ) {
            Text(car.name, style = OttoTheme.type.figure, color = OttoTheme.colors.ink)
            car.vin?.let { Muted(it.value) }
            Text(
                healthLine(health),
                style = OttoTheme.type.label,
                color = if (health is Health.Trouble) OttoTheme.colors.fault else OttoTheme.colors.muted,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.delete_car, car.name), tint = OttoTheme.colors.muted)
        }
    }
}
