package app.otto.cartools

import app.otto.garage.SavedGarage
import app.otto.garage.buildFactsTold
import app.otto.model.CarId
import app.otto.voice.BuildFactsBook
import kotlin.time.Instant

class GarageBuildFactsBook(private val garage: SavedGarage, private val now: () -> Instant) : BuildFactsBook {
    override suspend fun told(car: CarId) = garage.update { it.buildFactsTold(car, now()) }
}
