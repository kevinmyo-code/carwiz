package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.LifecycleStartEffect
import app.otto.R
import app.otto.garage.AdapterLamp
import app.otto.garage.SavedCar
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

class HomeLook(val dark: Boolean, val onToggleDark: () -> Unit)

@Composable
fun HomeScreen(
    cars: List<SavedCar>,
    car: HomeCar,
    units: Units,
    callLive: Boolean,
    look: HomeLook,
    picks: CarPicks,
    adapter: AdapterLamp,
    onAdapter: () -> Unit,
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
        HomeTopBar(cars, car, callLive, look, picks, adapter, onAdapter, onSettings)
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val room = maxHeight - OttoSpace.tight - OttoSpace.row
            Column(Modifier.verticalScroll(rememberScrollState()).padding(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.tight, bottom = OttoSpace.row)) {
                FillBelow(
                    above = {
                        HomeCarBlocks(
                            car,
                            units,
                            onOpenCar = { (car as? HomeCar.Own)?.let { onOpenCar(it.car.id) } },
                            onGarage = picks.onGarage,
                        )
                    },
                    fill = { CallBlock(stringResource(if (callLive) R.string.home_return else R.string.call_otto), callAbout(car), onCall) },
                    modifier = Modifier.heightIn(min = room),
                )
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    cars: List<SavedCar>,
    car: HomeCar,
    callLive: Boolean,
    look: HomeLook,
    picks: CarPicks,
    adapter: AdapterLamp,
    onAdapter: () -> Unit,
    onSettings: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = OttoSize.topBar).padding(start = OttoSpace.row, end = OttoSize.backInset),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        CarPicker(cars, car, locked = callLive, picks, Modifier.weight(1f, fill = false).padding(end = OttoSpace.near))
        Row {
            AdapterLampButton(adapter, onAdapter)
            LookToggle(look)
            IconButton(onClick = onSettings) {
                Icon(OttoIcons.Settings, contentDescription = stringResource(R.string.settings), tint = OttoTheme.colors.ink)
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
private fun callAbout(car: HomeCar): String? = when (car) {
    is HomeCar.Own -> stringResource(R.string.home_call_about, car.car.name)
    HomeCar.Another -> stringResource(R.string.home_call_about_another)
    HomeCar.None -> null
}

@Composable
private fun FillBelow(above: @Composable () -> Unit, fill: @Composable () -> Unit, modifier: Modifier = Modifier, least: Dp = OttoSize.callBlock, gap: Dp = OttoSpace.apart) {
    Layout(
        contents = listOf({ Column(verticalArrangement = Arrangement.spacedBy(gap)) { above() } }, fill),
        modifier = modifier,
    ) { (aboveParts, fillParts), constraints ->
        val width = constraints.maxWidth
        val top = aboveParts.single().measure(Constraints(minWidth = width, maxWidth = width))
        val gapPx = gap.roundToPx()
        val fillHeight = maxOf(least.roundToPx(), constraints.minHeight - top.height - gapPx)
        val bottom = fillParts.single().measure(Constraints.fixed(width, fillHeight))
        layout(width, top.height + gapPx + fillHeight) {
            top.place(0, 0)
            bottom.place(0, top.height + gapPx)
        }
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
            units = Units.UsCustomary,
            callLive = false,
            look = HomeLook(dark = false, onToggleDark = {}),
            picks = CarPicks(onPick = {}, onAnotherCar = {}, onGarage = {}),
            adapter = AdapterLamp.Connected,
            onAdapter = {},
            onCall = {},
            onSettings = {},
            onOpenCar = {},
            onShown = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
