package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.Garage
import app.otto.garage.SavedCar
import app.otto.garage.SelectedCar
import app.otto.voice.check.CarCheck

sealed interface HomeCar {
    data class Own(val car: SavedCar) : HomeCar

    data class Another(val check: CarCheck) : HomeCar

    data object None : HomeCar
}

fun Garage.homeCar(check: CarCheck): HomeCar = when (val picked = selected) {
    is SelectedCar.AnotherCar -> HomeCar.Another(check)
    is SelectedCar.Own -> car(picked.car)?.let(HomeCar::Own) ?: HomeCar.None
    null -> HomeCar.None
}

val HomeCar.Another.known: CarCheck.Known? get() = check as? CarCheck.Known

@Composable
fun HomeCar.name(): String? = when (this) {
    is HomeCar.Own -> car.name
    is HomeCar.Another -> known?.name ?: stringResource(R.string.another_car)
    HomeCar.None -> null
}
