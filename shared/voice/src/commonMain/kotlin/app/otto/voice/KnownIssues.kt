package app.otto.voice

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull

class KnownIssues(private val knowledge: VehicleKnowledge) {
    private val wanted = MutableStateFlow<VehicleKey?>(null)
    private val looked = MutableStateFlow<Map<VehicleKey, KnowledgeLookup>>(emptyMap())

    internal fun want(car: CarSnapshot) {
        VehicleKey.of(car.details)?.let { wanted.value = it }
    }

    internal suspend fun keepLooking() {
        wanted.filterNotNull().collectLatest { vehicle ->
            if (vehicle !in looked.value) {
                val lookup = knowledge.lookUp(vehicle)
                looked.update { it + (vehicle to lookup) }
            }
        }
    }

    internal suspend fun report(car: CarSnapshot): String {
        val vehicle = VehicleKey.of(car.details) ?: return KnownIssuesReport.notLookedUp(car.details)
        want(car)
        val lookup = withTimeoutOrNull(WAIT_FOR_LOOKUP) { looked.map { it[vehicle] }.filterNotNull().first() }
        return lookup?.let { KnownIssuesReport.of(vehicle, it) } ?: KnownIssuesReport.stillLooking(vehicle)
    }

    internal fun glance(car: CarSnapshot): String {
        val vehicle = VehicleKey.of(car.details) ?: return KnownIssuesGlance.notLookedUp(car.details)
        return KnownIssuesGlance.of(vehicle, looked.value[vehicle])
    }

    companion object {
        internal val WAIT_FOR_LOOKUP = 5.seconds
    }
}
