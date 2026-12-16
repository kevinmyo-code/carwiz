package app.otto.voice

import app.otto.model.UserName

interface NameBook {
    suspend fun name(): UserName

    suspend fun save(name: UserName)
}
