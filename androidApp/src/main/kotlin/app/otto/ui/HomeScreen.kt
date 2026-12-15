package app.otto.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.LifecycleStartEffect
import app.otto.R
import app.otto.garage.Health
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.SavedCar
import app.otto.garage.health
import app.otto.model.CarId
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme
import app.otto.voice.PastCalls

@Composable
fun HomeScreen(
    car: HomeCar,
    link: LinkState,
    callLive: Boolean,
    onCall: () -> Unit,
    onGarage: () -> Unit,
    onSettings: () -> Unit,
    onOpenCar: (CarId) -> Unit,
    pastCalls: PastCalls,
    onPastCalls: () -> Unit,
    onShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shown by rememberUpdatedState(onShown)
    LifecycleStartEffect(Unit) {
        shown()
        onStopOrDispose {}
    }
    Column(modifier.verticalScroll(rememberScrollState())) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = OttoSize.topBar).padding(horizontal = OttoSpace.gutter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CarSwitcher(car.name() ?: stringResource(R.string.garage_title), onGarage, Modifier.weight(1f, fill = false))
            IconButton(onClick = onSettings) {
                Icon(OttoIcons.Settings, contentDescription = stringResource(R.string.settings), tint = OttoTheme.colors.ink)
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(top = OttoSpace.section, start = OttoSpace.gutter, end = OttoSpace.gutter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Wordmark(Modifier.padding(bottom = OttoSpace.near))
            Text(stringResource(R.string.home_tagline).uppercase(), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
            linkLine(link)?.let { LinkLine(it, Modifier.padding(top = OttoSpace.row)) }
            Spacer(Modifier.height(OttoSpace.homeKey))
            HomeCallKey(callLive, onCall)
        }
        Spacer(Modifier.height(OttoSpace.section))
        when (car) {
            is HomeCar.Own -> CarRow(car.car, onOpen = { onOpenCar(car.car.id) })
            HomeCar.Another -> PlainCarRow(stringResource(R.string.another_car), stringResource(R.string.another_car_line), onGarage)
            HomeCar.None -> PlainCarRow(stringResource(R.string.home_no_car), stringResource(R.string.home_no_car_line), onGarage)
        }
        PastCallsRow(pastCalls, onPastCalls)
    }
}

@Composable
private fun CarSwitcher(name: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = OttoSize.switcher),
        shape = OttoTheme.shapes.button,
        border = BorderStroke(OttoStroke.control, OttoTheme.colors.line),
        contentPadding = PaddingValues(start = OttoSpace.gutter, end = OttoSpace.row),
    ) {
        Text(name, style = OttoTheme.type.strong, color = OttoTheme.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Icon(OttoIcons.ChevronDown, contentDescription = null, modifier = Modifier.padding(start = OttoSpace.near).size(OttoSize.chevron), tint = OttoTheme.colors.ink)
    }
}

@Composable
private fun HomeCallKey(callLive: Boolean, onCall: () -> Unit) {
    Column(
        Modifier.clickable(role = Role.Button, onClick = onCall),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(OttoSpace.near),
    ) {
        KeyDisc(OttoIcons.Dial, KeyLook.Call, OttoSize.homeKey, OttoSize.homeKeyIcon)
        Text(
            stringResource(if (callLive) R.string.home_return else R.string.call_otto),
            style = OttoTheme.type.heading,
            color = OttoTheme.colors.ink,
        )
    }
}

@Composable
private fun CarRow(car: SavedCar, onOpen: () -> Unit) {
    val health = car.health()
    val openLabel = stringResource(R.string.open_car, car.name)
    val trouble = health is Health.Trouble
    ListRow(onClick = onOpen, modifier = Modifier.semantics { contentDescription = openLabel }) {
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
        Icon(OttoIcons.ChevronRight, contentDescription = null, tint = OttoTheme.colors.muted)
    }
}

@Composable
private fun PlainCarRow(title: String, line: String, onGarage: () -> Unit) {
    ListRow(onClick = onGarage) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
            Text(title, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            Muted(line)
        }
        Icon(OttoIcons.ChevronRight, contentDescription = null, tint = OttoTheme.colors.muted)
    }
}

@Composable
private fun PastCallsRow(calls: PastCalls, onOpen: () -> Unit) {
    val last = when (calls) {
        PastCalls.Loading -> null
        PastCalls.Unreadable -> stringResource(R.string.past_calls_unreadable)
        is PastCalls.Kept -> calls.calls.firstOrNull()?.let { pastCallLine(it) } ?: stringResource(R.string.past_calls_none)
    }
    ListRow(onClick = onOpen) {
        Icon(OttoIcons.PastCalls, contentDescription = null, tint = OttoTheme.colors.ink)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
            Text(stringResource(R.string.past_calls), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            last?.let { Muted(it) }
        }
        Icon(OttoIcons.ChevronRight, contentDescription = null, tint = OttoTheme.colors.muted)
    }
}

@PreviewLightDark
@Composable
private fun HomePreview() {
    OttoTheme {
        HomeScreen(
            car = HomeCar.Own(car("Daily driver")),
            link = LinkState.Connected(NearbyAdapter("00:11", "OBDLink CX")),
            callLive = false,
            onCall = {},
            onGarage = {},
            onSettings = {},
            onOpenCar = {},
            pastCalls = PastCalls.Kept(emptyList()),
            onPastCalls = {},
            onShown = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}

private fun car(name: String) = SavedCar(CarId(name), name, null, emptyList())
