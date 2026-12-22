package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.ble.DongleCompanion
import app.otto.garage.Garage
import app.otto.garage.lamp
import app.otto.model.Units
import app.otto.voice.check.CarChecker

@Composable
fun HomeRoute(
    garage: Garage,
    car: HomeCar,
    viewModel: GarageViewModel,
    checker: CarChecker,
    history: PastCallsViewModel,
    companion: DongleCompanion,
    units: Units,
    callLive: Boolean,
    onCall: () -> Unit,
    onGo: (Route) -> Unit,
    onShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val link by viewModel.link.collectAsStateWithLifecycle()
    val scan by viewModel.scan.collectAsStateWithLifecycle()
    val rateAsk by history.rateAsk.collectAsStateWithLifecycle()
    HomeScreen(
        cars = garage.cars,
        car = car,
        units = units,
        callLive = callLive,
        picks = CarPicks(onPick = viewModel::select, onAnotherCar = viewModel::selectAnotherCar, onAddCar = { onGo(Route.AddCar(Route.Home)) }),
        adapter = link.lamp,
        scan = scan,
        checkActions = rememberCarCheckActions(checker, viewModel, companion, onGo),
        rateAsk = rateAsk,
        onRate = history::rate,
        onBuildOfferClosed = viewModel::closeBuildOffer,
        onCall = onCall,
        onGo = onGo,
        onShown = onShown,
        modifier = modifier,
    )
}
