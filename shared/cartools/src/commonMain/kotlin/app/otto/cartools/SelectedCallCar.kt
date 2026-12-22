package app.otto.cartools

import app.otto.garage.Garage
import app.otto.garage.SelectedCar
import app.otto.voice.CallCar
import app.otto.voice.GuestCar

fun Garage.callCar(guest: GuestCar): CallCar = when (selected) {
    is SelectedCar.AnotherCar -> CallCar.Guest(guest)
    is SelectedCar.Own, null -> CallCar.Garage
}
