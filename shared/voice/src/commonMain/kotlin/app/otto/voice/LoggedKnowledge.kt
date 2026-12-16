package app.otto.voice

import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.TimeoutCancellationException

class LoggedKnowledge(private val knowledge: VehicleKnowledge, private val log: VoiceLog, private val clock: TimeSource) : VehicleKnowledge {
    override suspend fun lookUp(vehicle: VehicleKey): KnowledgeLookup {
        val started = clock.markNow()
        val lookup = try {
            knowledge.lookUp(vehicle)
        } catch (timedOut: TimeoutCancellationException) {
            write("timeout", started)
            throw timedOut
        }
        write(outcome(lookup), started, (lookup as? KnowledgeLookup.Unavailable)?.reason)
        return lookup
    }

    private fun write(outcome: String, started: TimeMark, reason: String? = null) {
        val why = reason?.let { " reason=$it" }.orEmpty()
        log.write("known_issues lookup=$outcome ms=${started.elapsedNow().inWholeMilliseconds}$why")
    }

    private fun outcome(lookup: KnowledgeLookup): String = when (lookup) {
        is KnowledgeLookup.Found -> "found"
        KnowledgeLookup.NotMatched -> "not_matched"
        KnowledgeLookup.Loading -> "loading"
        is KnowledgeLookup.Unavailable -> "unavailable"
    }
}
