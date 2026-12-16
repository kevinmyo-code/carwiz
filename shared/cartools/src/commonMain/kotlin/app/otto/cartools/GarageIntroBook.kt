package app.otto.cartools

import app.otto.garage.Garage
import app.otto.garage.SavedGarage
import app.otto.voice.IntroBook

class GarageIntroBook(private val garage: SavedGarage) : IntroBook {
    override suspend fun due(): Boolean = !garage.load().introduced

    override suspend fun introduced() = garage.update(Garage::introduce)
}
