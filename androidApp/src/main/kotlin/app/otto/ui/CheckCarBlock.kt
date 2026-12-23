package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.model.CarId

enum class CarCheck(@StringRes internal val title: Int, @StringRes internal val about: Int) {
    Recalls(R.string.recalls, R.string.recalls_about),
    OwnTests(R.string.own_tests, R.string.own_tests_about),
    FluidLeak(R.string.leak_check, R.string.leak_check_about),
    ;

    fun route(car: CarId): Route = when (this) {
        Recalls -> Route.Recalls(car)
        OwnTests -> Route.TestResults(car)
        FluidLeak -> Route.LeakCheck(car)
    }
}

@Composable
fun CheckCarBlock(onOpen: (CarCheck) -> Unit, modifier: Modifier = Modifier) {
    ListBlock(modifier, head = stringResource(R.string.check_car)) {
        Ruled(CarCheck.entries) { OpenRow(stringResource(it.title), stringResource(it.about), onOpen = { onOpen(it) }) }
    }
}
