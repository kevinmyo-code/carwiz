package app.otto.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.LifecycleStartEffect
import app.otto.R
import app.otto.garage.Health
import app.otto.garage.SavedCar
import app.otto.garage.health
import app.otto.model.CarId
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

class HomeLook(val dark: Boolean, val onToggleDark: () -> Unit)

@Composable
fun HomeScreen(
    cars: List<SavedCar>,
    car: HomeCar,
    callLive: Boolean,
    look: HomeLook,
    picks: CarPicks,
    onCall: () -> Unit,
    onSettings: () -> Unit,
    onOpenCar: (CarId) -> Unit,
    onShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shown by rememberUpdatedState(onShown)
    LifecycleStartEffect(Unit) {
        shown()
        onStopOrDispose {}
    }
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = OttoSize.topBar).padding(start = OttoSpace.gutter, end = OttoSpace.gutter - OttoSize.backInset),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CarPicker(cars, car, locked = callLive, picks, Modifier.weight(1f, fill = false).padding(end = OttoSpace.near))
            Row {
                LookToggle(look)
                IconButton(onClick = onSettings) {
                    Icon(OttoIcons.Settings, contentDescription = stringResource(R.string.settings), tint = OttoTheme.colors.ink)
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth()
                    .heightIn(min = maxHeight)
                    .padding(start = OttoSpace.gutter, end = OttoSpace.gutter, top = OttoSpace.gutter, bottom = OttoSize.topBar),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                HomeCallKey(callLive, onCall)
                Spacer(Modifier.height(OttoSpace.homeKey))
                when (car) {
                    is HomeCar.Own -> CarCard(car.car, onOpen = { onOpenCar(car.car.id) })
                    HomeCar.Another -> PlainCarCard(stringResource(R.string.another_car), stringResource(R.string.another_car_line), picks.onGarage)
                    HomeCar.None -> PlainCarCard(stringResource(R.string.home_no_car), stringResource(R.string.home_no_car_line), picks.onGarage)
                }
            }
        }
    }
}

@Composable
private fun LookToggle(look: HomeLook) {
    IconButton(onClick = look.onToggleDark) {
        Icon(
            if (look.dark) OttoIcons.Sun else OttoIcons.Moon,
            contentDescription = stringResource(if (look.dark) R.string.look_light else R.string.look_dark),
            tint = OttoTheme.colors.ink,
        )
    }
}

@Composable
private fun HomeCallKey(callLive: Boolean, onCall: () -> Unit) {
    Column(
        Modifier.clickable(role = Role.Button, onClick = onCall),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(OttoSpace.row),
    ) {
        KeyDisc(OttoIcons.Dial, KeyLook.Call, OttoSize.homeKey, OttoSize.homeKeyIcon)
        Text(
            stringResource(if (callLive) R.string.home_return else R.string.call_otto),
            style = OttoTheme.type.title,
            color = OttoTheme.colors.ink,
        )
    }
}

@Composable
private fun CarCard(car: SavedCar, onOpen: () -> Unit) {
    val health = car.health()
    val openLabel = stringResource(R.string.open_car, car.name)
    val trouble = health is Health.Trouble
    HomeCard(onOpen, Modifier.semantics { contentDescription = openLabel }) {
        when (health) {
            is Health.Trouble -> Icon(OttoIcons.Engine, contentDescription = null, tint = OttoTheme.colors.fault)
            is Health.Clear -> Icon(OttoIcons.Check, contentDescription = null, tint = OttoTheme.colors.ink)
            else -> Spacer(Modifier.size(OttoSize.icon))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
            Text(car.name, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            Text(healthWord(health).uppercase(), style = OttoTheme.type.code, color = if (trouble) OttoTheme.colors.fault else OttoTheme.colors.ink)
            scanLine(health)?.let { Muted(it) }
        }
    }
}

@Composable
private fun PlainCarCard(title: String, line: String, onGarage: () -> Unit) {
    HomeCard(onGarage) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
            Text(title, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            Muted(line)
        }
    }
}

@Composable
private fun HomeCard(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = OttoSize.listRow)
            .background(OttoTheme.colors.card, OttoTheme.shapes.card)
            .border(BorderStroke(OttoStroke.control, OttoTheme.colors.line), OttoTheme.shapes.card)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(OttoSpace.gutter),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OttoSpace.row),
    ) {
        content()
        Icon(OttoIcons.ChevronRight, contentDescription = null, tint = OttoTheme.colors.muted)
    }
}

@PreviewLightDark
@Composable
private fun HomePreview() {
    OttoTheme {
        val daily = SavedCar(CarId("Daily driver"), "Daily driver", null, emptyList())
        HomeScreen(
            cars = listOf(daily),
            car = HomeCar.Own(daily),
            callLive = false,
            look = HomeLook(dark = false, onToggleDark = {}),
            picks = CarPicks(onPick = {}, onAnotherCar = {}, onGarage = {}),
            onCall = {},
            onSettings = {},
            onOpenCar = {},
            onShown = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
