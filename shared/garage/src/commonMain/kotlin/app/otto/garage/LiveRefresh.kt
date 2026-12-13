package app.otto.garage

import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

private val REFRESH_EVERY = 5.minutes

suspend fun keepFresh(link: Flow<LinkState>, refresh: suspend (NearbyAdapter) -> Unit) {
    var cameBack = false
    link.collectLatest { state ->
        val readNow = cameBack
        cameBack = cameBackAfter(state, cameBack)
        if (state !is LinkState.Connected) return@collectLatest
        if (readNow) refresh(state.adapter)
        while (true) {
            delay(REFRESH_EVERY)
            refresh(state.adapter)
        }
    }
}

private fun cameBackAfter(state: LinkState, wasAway: Boolean) = when (state) {
    is LinkState.Reconnecting, is LinkState.Paused, is LinkState.Asleep -> true
    is LinkState.Connecting -> wasAway
    LinkState.Idle, is LinkState.Connected, is LinkState.Lost -> false
}
