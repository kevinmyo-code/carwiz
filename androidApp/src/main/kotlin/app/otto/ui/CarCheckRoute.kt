package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.cartools.leakCheck
import app.otto.garage.SavedCar
import app.otto.voice.CallAsk

@Composable
fun CarCheckRoute(page: Route.CheckPage, car: SavedCar, view: AppView, actions: AppActions, models: AppModels, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val go = actions.onGo
    when (page) {
        is Route.Recalls -> RecallsRoute(car, models.checks, onEditDetails = { go(Route.EditDetails(car.id, page)) }, onBack = onBack, modifier = modifier)
        is Route.TestResults -> TestResultsRoute(car, models.checks, onAdapter = { go(Route.Adapter(back = page)) }, onBack, modifier)
        is Route.LeakCheck -> LeakCheckScreen(remember(car.details) { leakCheck(car.details) }, onPick = { go(Route.LeakPlaces(car.id, it)) }, onBack = onBack, modifier = modifier)
        is Route.LeakPlaces -> LeakPlacesScreen(
            car.name,
            remember(car.details, page.fluid) { leakCheck(car.details).first { it.fluid == page.fluid } },
            onOpenGuide = { go(Route.RepairGuide(car.id, it, back = page)) },
            onBack = onBack,
            modifier = modifier,
        )
        is Route.TroubleCode -> TroubleCodeRoute(
            car,
            page.code,
            view.choices.units,
            models.checks,
            trendOf = { models.driveHistory.trend(car, page.code, it) },
            onDeeperLook = { actions.onAskAbout(car.id, CallAsk.deeperLook(listOf(page.code.value))) }.takeUnless { view.callLive },
            onBack = onBack,
            modifier = modifier,
        )
        is Route.EditDetails -> EditDetailsScreen(
            car,
            view.choices.units,
            onSave = { start, form ->
                models.garage.editDetails(car.id, start, form, view.choices.units)
                go(if (page.back is Route.Recalls) page.back else Route.Car(car.id))
            },
            onBack = onBack,
            modifier = modifier,
        )
    }
}

@Composable
private fun RecallsRoute(car: SavedCar, checks: OwnCarCheckPages, onEditDetails: () -> Unit, onBack: () -> Unit, modifier: Modifier) {
    val screen = rememberCoroutineScope()
    val page = remember(checks, car.id) { checks.recalls(car.id, screen) }
    val shown by page.shown.collectAsStateWithLifecycle()
    RecallsScreen(car, shown, onTryAgain = page::tryAgain, onEditDetails = onEditDetails, onBack = onBack, modifier = modifier)
}

@Composable
private fun TestResultsRoute(car: SavedCar, checks: OwnCarCheckPages, onAdapter: () -> Unit, onBack: () -> Unit, modifier: Modifier) {
    val screen = rememberCoroutineScope()
    val page = remember(checks, car.id) { checks.testResults(car.id, screen) }
    val shown by page.shown.collectAsStateWithLifecycle()
    TestResultsScreen(shown, onReadAgain = page::readAgain, onAdapter = onAdapter, onBack = onBack, modifier = modifier)
}
