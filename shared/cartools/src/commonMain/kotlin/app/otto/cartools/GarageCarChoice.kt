package app.otto.cartools

import app.otto.garage.Garage
import app.otto.garage.SavedGarage
import app.otto.garage.SelectedCar
import app.otto.voice.CarChoice
import app.otto.voice.CarPick

class GarageCarChoice(private val garage: SavedGarage) : CarChoice {
    override fun current(): CarPick =
        if (garage.garage.value?.selected is SelectedCar.AnotherCar) CarPick.AnotherCar else CarPick.OwnCar

    override suspend fun choose(pick: CarPick) = garage.update(
        when (pick) {
            CarPick.OwnCar -> Garage::returnToOwnCar
            CarPick.AnotherCar -> Garage::selectAnotherCar
        },
    )
}
