package app.otto.voice

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.TimeZone

class KnownIssues(private val knowledge: VehicleKnowledge, private val clock: TimeSource = TimeSource.Monotonic) {
    private class Looked(val lookup: KnowledgeLookup, val at: TimeMark)

    private val wanted = MutableStateFlow<VehicleKey?>(null)
    private val looked = MutableStateFlow<Map<VehicleKey, Looked>>(emptyMap())

    internal fun want(car: CarSnapshot) {
        VehicleKey.of(car.details)?.let { wanted.value = it }
    }

    internal suspend fun keepLooking() {
        wanted.filterNotNull().collectLatest { vehicle ->
            if (vehicle !in looked.value) lookUp(vehicle)
        }
    }

    internal suspend fun report(car: CarSnapshot, zone: TimeZone): String = answer(car, zone).told

    internal suspend fun answer(car: CarSnapshot, zone: TimeZone): ToolAnswer {
        val vehicle = VehicleKey.of(car.details) ?: return ToolAnswer.Told(KnownIssuesReport.notLookedUp(car.details))
        want(car)
        val lookup = withTimeoutOrNull(WAIT_FOR_LOOKUP) { loaded(vehicle) } ?: KnowledgeLookup.Loading
        return ToolAnswer.Told(KnownIssuesReport.of(vehicle, lookup, zone), LookUpCards.recalls(vehicle, lookup))
    }

    private suspend fun loaded(vehicle: VehicleKey): KnowledgeLookup {
        while (true) {
            val lookup = answer(vehicle)
            if (lookup !is KnowledgeLookup.Loading) return lookup
        }
    }

    private suspend fun answer(vehicle: VehicleKey): KnowledgeLookup {
        val held = looked.map { it[vehicle] }.filterNotNull().first()
        if (held.lookup is KnowledgeLookup.Settled) return held.lookup
        delay(ASK_AGAIN_AFTER - held.at.elapsedNow())
        return lookUp(vehicle)
    }

    private suspend fun lookUp(vehicle: VehicleKey): KnowledgeLookup =
        knowledge.lookUp(vehicle).also { lookup -> looked.update { it + (vehicle to Looked(lookup, clock.markNow())) } }

    internal fun glance(car: CarSnapshot): String {
        val vehicle = VehicleKey.of(car.details) ?: return KnownIssuesGlance.notLookedUp(car.details)
        return KnownIssuesGlance.of(vehicle, looked.value[vehicle]?.lookup)
    }

    companion object {
        internal val WAIT_FOR_LOOKUP = (TOOL_TIMEOUT_MS - 2_000).milliseconds
        internal val ASK_AGAIN_AFTER = 3.seconds
    }
}
