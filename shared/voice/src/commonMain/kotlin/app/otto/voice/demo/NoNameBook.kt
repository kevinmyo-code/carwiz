package app.otto.voice.demo

import app.otto.model.UserName
import app.otto.voice.NameBook

object NoNameBook : NameBook {
    override suspend fun name(): UserName = UserName.Declined

    override suspend fun save(name: UserName) = Unit
}
