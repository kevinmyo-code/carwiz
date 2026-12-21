package app.otto.graph

import app.otto.backend.WantedBuildsSource

fun interface AppStore {
    suspend fun canUpdate(prompt: UpdatePrompt): Boolean
}

interface DeclinedBuild {
    fun read(): Int?

    fun keep(build: Int)
}

class UpdatePorts(val wanted: WantedBuildsSource, val store: AppStore, val declined: DeclinedBuild)
