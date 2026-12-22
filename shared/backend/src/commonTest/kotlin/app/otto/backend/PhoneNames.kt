package app.otto.backend

import app.otto.model.UserName
import app.otto.voice.NameBook

class PhoneNames(var name: UserName = UserName.NotAsked) : NameBook {
    var unreadable = false
    var full = false

    override suspend fun name(): UserName = if (unreadable) error("the garage file did not read") else name

    override suspend fun save(name: UserName) {
        check(!full) { "the phone is full" }
        this.name = name
    }
}
