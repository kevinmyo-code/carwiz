package app.otto.voice

import app.otto.model.CarId

sealed interface CardOwner {
    data object NoCar : CardOwner

    data object Guest : CardOwner

    data class Own(val id: CarId) : CardOwner

    companion object {
        fun of(car: CarSnapshot): CardOwner = when (car) {
            CarSnapshot.NoCar -> NoCar
            is CarSnapshot.Guest -> Guest
            is CarSnapshot.NotScanned -> Own(car.id)
            is CarSnapshot.Scanned -> Own(car.id)
        }
    }
}
