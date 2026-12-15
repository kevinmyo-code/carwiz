package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.Garage
import app.otto.garage.SavedCar
import app.otto.garage.SelectedCar

sealed interface HomeCar {
    data class Own(val car: SavedCar) : HomeCar

    data object Another : HomeCar

    data object None : HomeCar
}

fun Garage.homeCar(): HomeCar = when (val picked = selected) {
    is SelectedCar.AnotherCar -> HomeCar.Another
    is SelectedCar.Own -> car(picked.car)?.let(HomeCar::Own) ?: HomeCar.None
    null -> HomeCar.None
}

@Composable
fun HomeCar.name(): String? = when (this) {
    is HomeCar.Own -> car.name
    HomeCar.Another -> stringResource(R.string.another_car)
    HomeCar.None -> null
}
