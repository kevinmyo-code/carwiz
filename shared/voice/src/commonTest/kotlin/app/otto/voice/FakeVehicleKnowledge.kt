package app.otto.voice

import kotlinx.coroutines.delay

class FakeVehicleKnowledge(
    private val answer: KnowledgeLookup = KnowledgeLookup.NotMatched,
    private val takesMs: Long = 0,
) : VehicleKnowledge {
    val asked = mutableListOf<VehicleKey>()

    override suspend fun lookUp(vehicle: VehicleKey): KnowledgeLookup {
        asked += vehicle
        delay(takesMs)
        return answer
    }
}
