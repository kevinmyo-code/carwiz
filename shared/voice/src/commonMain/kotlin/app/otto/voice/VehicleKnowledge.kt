package app.otto.voice

fun interface VehicleKnowledge {
    suspend fun lookUp(vehicle: VehicleKey): KnowledgeLookup
}

sealed interface KnowledgeLookup {
    sealed interface Settled : KnowledgeLookup

    data class Found(val pack: KnowledgePack) : Settled

    data object NotMatched : Settled

    data object Loading : KnowledgeLookup

    data class Unavailable(val reason: String) : KnowledgeLookup
}
