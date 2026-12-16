package app.otto.cartools

import app.otto.garage.SavedGarage
import app.otto.model.UserName
import app.otto.voice.NameBook

class GarageNameBook(private val garage: SavedGarage) : NameBook {
    override suspend fun name(): UserName = garage.load().userName

    override suspend fun save(name: UserName) = garage.update { it.name(name) }
}
