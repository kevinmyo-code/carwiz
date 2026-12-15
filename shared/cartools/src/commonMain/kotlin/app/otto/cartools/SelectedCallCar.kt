package app.otto.cartools

import app.otto.garage.Garage
import app.otto.garage.SelectedCar
import app.otto.voice.CallCar

fun Garage.callCar(): CallCar = when (selected) {
    is SelectedCar.AnotherCar -> anotherCarCall
    is SelectedCar.Own, null -> CallCar.Garage
}
