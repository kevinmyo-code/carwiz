package app.otto.voice

import app.otto.model.CarId

sealed interface CardOwner {
    data object NoCar : CardOwner

    data class Guest(val number: Int) : CardOwner

    data class Own(val id: CarId) : CardOwner

    companion object {
        fun of(car: CarSnapshot): CardOwner = when (car) {
            CarSnapshot.NoCar -> NoCar
            is CarSnapshot.Guest -> Guest(0)
            is CarSnapshot.NotScanned -> Own(car.id)
            is CarSnapshot.Scanned -> Own(car.id)
        }
    }
}
