package app.otto.voice

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class FakeVehicleKnowledge(
    private val answer: KnowledgeLookup = KnowledgeLookup.NotMatched,
    private val takesMs: Long = 0,
    private val ignoresCancellation: Boolean = false,
    private val askedAgain: KnowledgeLookup = answer,
) : VehicleKnowledge {
    val asked = mutableListOf<VehicleKey>()

    override suspend fun lookUp(vehicle: VehicleKey): KnowledgeLookup {
        asked += vehicle
        if (ignoresCancellation) withContext(NonCancellable) { delay(takesMs) } else delay(takesMs)
        return if (asked.size == 1) answer else askedAgain
    }
}
