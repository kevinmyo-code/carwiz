package app.otto.voice

fun interface VehicleKnowledge {
    suspend fun lookUp(vehicle: VehicleKey): KnowledgeLookup
}

sealed interface KnowledgeLookup {
    data class Found(val pack: KnowledgePack) : KnowledgeLookup

    data object NotMatched : KnowledgeLookup

    data object Loading : KnowledgeLookup

    data class Unavailable(val reason: String) : KnowledgeLookup
}
