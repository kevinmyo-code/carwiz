package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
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

typealias OwnCarPage = @Composable (car: SavedCar, asks: (@Composable () -> Unit)?, modifier: Modifier) -> Unit

@Composable
fun HomeScreen(
    cars: List<SavedCar>,
    car: HomeCar,
    notMine: HomeCar.Another?,
    units: Units,
    callLive: Boolean,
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
    otherCar: SavedCar? = null,
    ownCar: OwnCarPage,
) {
    WhenShown(onShown)
    Column(modifier) {
        HomeTopBar(cars, car, notMine, callLive, adapter, onGo)
        val body = Modifier.fillMaxWidth().weight(1f)
        val asks = homeAsk(car, otherCar, rateAsk, onGo, onRate, onBuildOfferClosed).takeUnless { callLive }
        if (car is HomeCar.Own) {
            key(car.car.id) { ownCar(car.car, asks, body) }
        } else {
            Column(body.homeScroll(), verticalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
                NotOwnCarBlocks(car, scan, units, callLive, checkActions)
                asks?.invoke()
            }
        }
        CallFoot(callAbout(car), callLive, onCall)
    }
}

@Composable
private fun Modifier.homeScroll(): Modifier =
    verticalScroll(rememberScrollState()).padding(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.tight, bottom = OttoSpace.row)

@Composable
private fun HomeTopBar(cars: List<SavedCar>, car: HomeCar, notMine: HomeCar.Another?, callLive: Boolean, adapter: AdapterLamp, onGo: (Route) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = OttoSize.topBar).padding(start = OttoSpace.row, end = OttoSize.backInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val start = Modifier.weight(1f).padding(end = OttoSpace.near)
        if (car is HomeCar.Own && cars.size == 1 && notMine == null) {
            OnlyCarName(car.car.name, start)
        } else {
            CarNames(cars, car, notMine, onGo, onAddCar = { onGo(Route.AddCar) }.takeUnless { callLive }, start)
        }
        AdapterLampButton(adapter, onClick = { onGo(Route.Adapter()) })
        IconButton(onClick = { onGo(Route.Settings) }) {
            Icon(OttoIcons.Settings, contentDescription = stringResource(R.string.settings), tint = OttoTheme.colors.ink)
        }
    }
}

@Composable
private fun OnlyCarName(name: String, modifier: Modifier = Modifier) {
    Text(
        name,
        modifier.padding(start = OttoSpace.near).semantics { heading() },
        style = OttoTheme.type.title,
        color = OttoTheme.colors.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private fun homeAsk(
    car: HomeCar,
    otherCar: SavedCar?,
    rateAsk: RateAsk?,
    onGo: (Route) -> Unit,
    onRate: (RateAsk, CallRating) -> Unit,
    onBuildOfferClosed: (CarId) -> Unit,
): (@Composable () -> Unit)? {
    if (otherCar != null && car is HomeCar.Own) return { SwitchCarBlock(otherCar.name, onSwitch = { onGo(Route.Car(otherCar.id)) }) }
    if (rateAsk != null) return { CallRatingBlock(rateAsk.question, onRate = { onRate(rateAsk, it) }) }
    val own = (car as? HomeCar.Own)?.car ?: return null
    val facts = own.buildFactsToTell() ?: return null
    return { BuildOfferBlock(facts, onClose = { onBuildOfferClosed(own.id) }) }
}

@Composable
private fun callAbout(car: HomeCar): String? = when (car) {
    is HomeCar.Own -> stringResource(R.string.home_call_about, car.car.name)
    is HomeCar.Another -> car.known?.name?.let { stringResource(R.string.home_call_about, it) } ?: stringResource(R.string.home_call_about_another)
    HomeCar.None -> null
}

@PreviewLightDark
@Composable
private fun HomePreview() {
    OttoTheme {
        val cars = listOf("Daily driver", "Weekend truck").map { SavedCar(CarId(it), it, null, emptyList()) }
        HomeScreen(
            cars = cars,
            car = HomeCar.Own(cars.first()),
            notMine = null,
            units = Units.UsCustomary,
            callLive = false,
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
            ownCar = { car, _, body -> Column(body) { CarHealth(car, Units.UsCustomary) } },
        )
    }
}
