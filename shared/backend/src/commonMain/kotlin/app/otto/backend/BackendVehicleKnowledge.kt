package app.otto.backend

import app.otto.voice.KnowledgeLookup
import app.otto.voice.VehicleKey
import app.otto.voice.VehicleKnowledge

class BackendVehicleKnowledge(private val http: Http, backend: String) : VehicleKnowledge {
    private val knowledge = "${backend.trimEnd('/')}/vehicle_knowledge"

    override suspend fun lookUp(vehicle: VehicleKey): KnowledgeLookup {
        val query = listOf("make" to vehicle.make, "model" to vehicle.model, "model_year" to vehicle.year.toString())
        val answer = try {
            http.send(HttpRequest(HttpMethod.Get, knowledge, query))
        } catch (_: TransportException) {
            return KnowledgeLookup.Unavailable("the backend could not be reached")
        }
        return knowledgeLookup(answer.status, answer.body)
    }
}
