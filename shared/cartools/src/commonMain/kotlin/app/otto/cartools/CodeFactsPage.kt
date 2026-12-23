package app.otto.cartools

import app.otto.garage.CallRead
import app.otto.garage.SavedCar
import app.otto.garage.ScreenRead
import app.otto.garage.scanHistory
import app.otto.model.CarId
import app.otto.voice.PlaybookLookup
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

sealed interface CodeFactsShown {
    data object Loading : CodeFactsShown

    data class Shown(val lookup: PlaybookLookup) : CodeFactsShown
}

class CodeFactsPage(val car: CarId, val code: String, screen: CoroutineScope, private val reads: CarCheckReads) {
    val shown: StateFlow<CodeFactsShown> = channelFlow {
        var holding: Job? = null
        combine(reads.saved(car), reads.sightOf(car), ::Pair).collectLatest { (saved, sight) ->
            val atOnce = lookUpNow(saved, sight)
            send(CodeFactsShown.Shown(atOnce))
            if (!atOnce.hasTest) return@collectLatest
            if (holding == null) holding = this@channelFlow.launch { reads.readFor(ScreenRead.entries.toSet()) }
            while (sight == AdapterSight.OnThisCar) {
                val seen = liveProgress()
                send(CodeFactsShown.Shown(lookUpFresh(saved)))
                withTimeoutOrNull(REFRESH_EVERY) { reads.live.map { liveProgress() }.first { it != seen } }
            }
        }
    }.stateIn(screen, SharingStarted.WhileSubscribed(), CodeFactsShown.Loading)

    private suspend fun lookUpNow(saved: SavedCar, sight: AdapterSight): PlaybookLookup {
        val tests = reads.testsSeen(sight)
        val live = if (sight == AdapterSight.OnThisCar && tests !is CallRead.Done) CarCheckReads.starting else reads.liveSeen(sight)
        val elsewhere = (sight as? AdapterSight.Elsewhere)?.why
        return GarageCodePlaybooks({ saved.details }, saved::scanHistory, { live }, { _, _ -> tests }, reads.units, { elsewhere }).lookUp(code)
    }

    private suspend fun lookUpFresh(saved: SavedCar): PlaybookLookup =
        GarageCodePlaybooks({ saved.details }, saved::scanHistory, { reads.liveSeen(AdapterSight.OnThisCar) }, reads.settledTests, reads.units, { null }).lookUp(code)

    private fun liveProgress() = reads.live.value.let { it.status::class to it.samples.isEmpty() }

    companion object {
        val REFRESH_EVERY = 5.seconds
    }
}

private val PlaybookLookup.hasTest: Boolean get() = (this as? PlaybookLookup.Found)?.playbook?.test != null
