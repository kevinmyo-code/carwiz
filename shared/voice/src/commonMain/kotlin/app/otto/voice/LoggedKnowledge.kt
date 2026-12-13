package app.otto.voice

import kotlin.time.TimeSource

class LoggedKnowledge(private val knowledge: VehicleKnowledge, private val log: VoiceLog, private val clock: TimeSource) : VehicleKnowledge {
    override suspend fun lookUp(vehicle: VehicleKey): KnowledgeLookup {
        val started = clock.markNow()
        val lookup = knowledge.lookUp(vehicle)
        log.write("known_issues ${outcome(lookup)} ms=${started.elapsedNow().inWholeMilliseconds}${reason(lookup)}")
        return lookup
    }

    private fun outcome(lookup: KnowledgeLookup): String = when (lookup) {
        is KnowledgeLookup.Found -> "lookup=found"
        KnowledgeLookup.NotMatched -> "lookup=not_matched"
        is KnowledgeLookup.Unavailable -> "lookup=unavailable"
    }

    private fun reason(lookup: KnowledgeLookup): String = if (lookup is KnowledgeLookup.Unavailable) " reason=${lookup.reason}" else ""
}
