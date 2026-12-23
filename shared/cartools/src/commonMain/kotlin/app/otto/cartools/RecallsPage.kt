package app.otto.cartools

import app.otto.garage.Garage
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.voice.KnowledgeLookup
import app.otto.voice.KnowledgePack
import app.otto.voice.VehicleKey
import app.otto.voice.VehicleKnowledge
import app.otto.voice.mostUrgentFirst
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update

sealed interface RecallsShown {
    data class DetailsNeeded(val missing: List<CriticalDetail>) : RecallsShown

    data object Loading : RecallsShown

    data class Shown(val vehicle: VehicleKey, val pack: KnowledgePack) : RecallsShown

    data class NotMatched(val vehicle: VehicleKey) : RecallsShown

    data class Unavailable(val vehicle: VehicleKey) : RecallsShown
}

@OptIn(ExperimentalCoroutinesApi::class)
class RecallsPage(val car: CarId, screen: CoroutineScope, garage: Flow<Garage?>, private val knowledge: VehicleKnowledge) {
    private val timesAsked = MutableStateFlow(0)

    private val wanted = garage.mapNotNull { it?.car(car)?.details }.distinctUntilChanged { old, new -> VehicleLookup.of(old) == VehicleLookup.of(new) }

    val shown: StateFlow<RecallsShown> = combine(wanted, timesAsked) { details, _ -> VehicleLookup.of(details) }.transformLatest { lookup ->
        when (lookup) {
            is VehicleLookup.DetailsNeeded -> emit(RecallsShown.DetailsNeeded(lookup.missing))
            is VehicleLookup.Ready -> {
                emit(RecallsShown.Loading)
                emit(recallsOf(lookup.vehicle))
            }
        }
    }.stateIn(screen, SharingStarted.Lazily, RecallsShown.Loading)

    fun tryAgain() {
        if (shown.value is RecallsShown.Unavailable) timesAsked.update { it + 1 }
    }

    private suspend fun recallsOf(vehicle: VehicleKey): RecallsShown = when (val answer = answerFor(vehicle)) {
        is KnowledgeLookup.Found -> RecallsShown.Shown(vehicle, answer.pack.copy(recalls = answer.pack.recalls.mostUrgentFirst()))
        KnowledgeLookup.NotMatched -> RecallsShown.NotMatched(vehicle)
        KnowledgeLookup.Loading, is KnowledgeLookup.Unavailable -> RecallsShown.Unavailable(vehicle)
    }

    private suspend fun answerFor(vehicle: VehicleKey): KnowledgeLookup {
        ASK_AGAIN_AFTER.forEach { wait ->
            val answer = knowledge.lookUp(vehicle)
            if (answer != KnowledgeLookup.Loading) return answer
            delay(wait)
        }
        return knowledge.lookUp(vehicle)
    }

    companion object {
        val ASK_AGAIN_AFTER = listOf(3.seconds, 5.seconds, 8.seconds, 13.seconds, 20.seconds)
    }
}
