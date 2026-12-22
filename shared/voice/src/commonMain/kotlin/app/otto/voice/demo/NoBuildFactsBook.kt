package app.otto.voice.demo

import app.otto.model.CarId
import app.otto.voice.BuildFactsBook

object NoBuildFactsBook : BuildFactsBook {
    override suspend fun told(car: CarId) = Unit
}
