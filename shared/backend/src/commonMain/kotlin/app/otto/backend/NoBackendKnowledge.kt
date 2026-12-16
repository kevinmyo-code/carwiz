package app.otto.backend

import app.otto.voice.KnowledgeLookup
import app.otto.voice.VehicleKey
import app.otto.voice.VehicleKnowledge

object NoBackendKnowledge : VehicleKnowledge {
    override suspend fun lookUp(vehicle: VehicleKey): KnowledgeLookup =
        KnowledgeLookup.Unavailable("this build has no backend URL, so it cannot look up recalls")
}
