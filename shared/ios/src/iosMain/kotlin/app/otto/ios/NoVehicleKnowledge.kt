package app.otto.ios

import app.otto.voice.KnowledgeLookup
import app.otto.voice.VehicleKey
import app.otto.voice.VehicleKnowledge

internal object NoVehicleKnowledge : VehicleKnowledge {
    override suspend fun lookUp(vehicle: VehicleKey): KnowledgeLookup =
        KnowledgeLookup.Unavailable("this iPhone build cannot look up recalls yet")
}
