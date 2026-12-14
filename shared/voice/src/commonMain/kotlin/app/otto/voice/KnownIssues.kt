package app.otto.voice

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.TimeZone

class KnownIssues(private val knowledge: VehicleKnowledge) {
    private val wanted = MutableStateFlow<VehicleKey?>(null)
    private val looked = MutableStateFlow<Map<VehicleKey, KnowledgeLookup>>(emptyMap())

    internal fun want(car: CarSnapshot) {
        VehicleKey.of(car.details)?.let { wanted.value = it }
    }

    internal suspend fun keepLooking() {
        wanted.filterNotNull().collectLatest { vehicle ->
            if (vehicle !in looked.value) lookUp(vehicle)
        }
    }

    internal suspend fun report(car: CarSnapshot, zone: TimeZone): String {
        val vehicle = VehicleKey.of(car.details) ?: return KnownIssuesReport.notLookedUp(car.details)
        want(car)
        val lookup = withTimeoutOrNull(WAIT_FOR_LOOKUP) {
            if (looked.value[vehicle] is KnowledgeLookup.Unavailable) lookUp(vehicle) else looked.map { it[vehicle] }.filterNotNull().first()
        }
        return lookup?.let { KnownIssuesReport.of(vehicle, it, zone) } ?: KnownIssuesReport.stillLooking(vehicle)
    }

    private suspend fun lookUp(vehicle: VehicleKey): KnowledgeLookup =
        knowledge.lookUp(vehicle).also { lookup -> looked.update { it + (vehicle to lookup) } }

    internal fun glance(car: CarSnapshot): String {
        val vehicle = VehicleKey.of(car.details) ?: return KnownIssuesGlance.notLookedUp(car.details)
        return KnownIssuesGlance.of(vehicle, looked.value[vehicle])
    }

    companion object {
        internal val WAIT_FOR_LOOKUP = 5.seconds
    }
}
