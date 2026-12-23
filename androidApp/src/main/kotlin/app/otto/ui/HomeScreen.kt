package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import app.otto.garage.ScanState
import app.otto.garage.buildFactsToTell
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.CallRating
import app.otto.voice.RateAsk

@Composable
fun HomeScreen(
    cars: List<SavedCar>,
    car: HomeCar,
    units: Units,
    callLive: Boolean,
    picks: CarPicks,
    adapter: AdapterLamp,
    scan: ScanState,
    checkActions: CarCheckActions,
    rateAsk: RateAsk?,
    onRate: (RateAsk, CallRating) -> Unit,
    onBuildOfferClosed: (CarId) -> Unit,
    onCall: () -> Unit,
    onGo: (Route) -> Unit,
    onShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shown by rememberUpdatedState(onShown)
    LifecycleStartEffect(Unit) {
        shown()
        onStopOrDispose {}
    }
    Column(modifier) {
        HomeTopBar(cars, car, callLive, picks, adapter, onGo)
        val blocks = @Composable {
            HomeCarBlocks(car, scan, units, callLive, checkActions, onGo)
            if (!callLive) {
                if (rateAsk != null) CallRatingBlock(rateAsk.question, onRate = { onRate(rateAsk, it) }) else BuildOffer(car, onBuildOfferClosed)
            }
        }
        if (car.pinsTheCall) PinnedCallBody(callAbout(car), callLive, onCall, blocks) else FilledCallBody(callAbout(car), callLive, onCall, blocks)
    }
}

private val HomeCar.pinsTheCall: Boolean get() = this is HomeCar.Another && known != null

@Composable
private fun ColumnScope.FilledCallBody(about: String?, callLive: Boolean, onCall: () -> Unit, blocks: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
        val room = maxHeight - OttoSpace.tight - OttoSpace.row
        Column(Modifier.homeScroll()) {
            FillBelow(
                above = blocks,
                fill = { CallBlock(stringResource(if (callLive) R.string.home_return else R.string.call_otto), about, onCall) },
                modifier = Modifier.heightIn(min = room),
            )
        }
    }
}

@Composable
private fun ColumnScope.PinnedCallBody(about: String?, callLive: Boolean, onCall: () -> Unit, blocks: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().weight(1f).homeScroll(), verticalArrangement = Arrangement.spacedBy(OttoSpace.apart)) { blocks() }
    CallFoot(about, callLive, onCall)
}

@Composable
private fun Modifier.homeScroll(): Modifier =
    verticalScroll(rememberScrollState()).padding(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.tight, bottom = OttoSpace.row)

@Composable
private fun HomeTopBar(cars: List<SavedCar>, car: HomeCar, callLive: Boolean, picks: CarPicks, adapter: AdapterLamp, onGo: (Route) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = OttoSize.topBar).padding(start = OttoSpace.row, end = OttoSize.backInset),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        CarPicker(cars, car, locked = callLive, picks, Modifier.weight(1f, fill = false).padding(end = OttoSpace.near))
        Row {
            AdapterLampButton(adapter, onClick = { onGo(Route.Adapter) })
            IconButton(onClick = { onGo(Route.Garage) }) {
                Icon(OttoIcons.Garage, contentDescription = stringResource(R.string.garage_title), tint = OttoTheme.colors.ink)
            }
            IconButton(onClick = { onGo(Route.Settings) }) {
                Icon(OttoIcons.Settings, contentDescription = stringResource(R.string.settings), tint = OttoTheme.colors.ink)
            }
        }
    }
}

@Composable
private fun BuildOffer(car: HomeCar, onClosed: (CarId) -> Unit) {
    val own = (car as? HomeCar.Own)?.car ?: return
    own.buildFactsToTell()?.let { BuildOfferBlock(it, onClose = { onClosed(own.id) }) }
}

@Composable
private fun callAbout(car: HomeCar): String? = when (car) {
    is HomeCar.Own -> stringResource(R.string.home_call_about, car.car.name)
    is HomeCar.Another -> car.known?.name?.let { stringResource(R.string.home_call_about, it) } ?: stringResource(R.string.home_call_about_another)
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
        val fill = fillParts.single()
        val fillHeight = maxOf(least.roundToPx(), fill.minIntrinsicHeight(width), constraints.minHeight - top.height - gapPx)
        val bottom = fill.measure(Constraints.fixed(width, fillHeight))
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
            picks = CarPicks(onPick = {}, onAnotherCar = {}, onAddCar = {}),
            adapter = AdapterLamp.Connected,
            scan = ScanState.Idle,
            checkActions = CarCheckActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, ScanActions({}, {}, {}, {}, {})),
            rateAsk = null,
            onRate = { _, _ -> },
            onBuildOfferClosed = {},
            onCall = {},
            onGo = {},
            onShown = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
