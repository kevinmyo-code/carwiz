package app.otto.garage

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

suspend fun keepFresh(link: Flow<LinkState>, awake: StateFlow<Boolean>, refresh: suspend (NearbyAdapter) -> CarAnswered) {
    var cameBack = false
    link.collectLatest { state ->
        val readNow = cameBack
        cameBack = cameBackAfter(state, cameBack)
        if (state !is LinkState.Connected) return@collectLatest
        var car = if (readNow) refresh(state.adapter) else CarAnswered.No
        while (true) {
            waitToRefresh(car, awake)
            car = refresh(state.adapter)
        }
    }
}

private suspend fun waitToRefresh(car: CarAnswered, awake: StateFlow<Boolean>) {
    if (car == CarAnswered.Yes) return delay(WatchIntervals.REFRESH_EVERY)
    withTimeoutOrNull(WatchIntervals.REFRESH_EVERY) {
        awake.first { it }
        delay(WatchIntervals.SILENT_CAR_EVERY)
    }
}

private fun cameBackAfter(state: LinkState, wasAway: Boolean) = when (state) {
    is LinkState.Reconnecting, is LinkState.Paused, is LinkState.Asleep -> true
    is LinkState.Connecting -> wasAway || state.restored
    LinkState.Idle, is LinkState.Connected, is LinkState.Lost -> false
}
