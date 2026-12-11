package app.otto.garage

import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

private val REFRESH_EVERY = 5.minutes

suspend fun keepFresh(link: Flow<LinkState>, refresh: suspend (NearbyAdapter) -> Unit) {
    var previous: LinkState = LinkState.Idle
    link.collectLatest { state ->
        val reconnected = previous is LinkState.Reconnecting
        previous = state
        if (state !is LinkState.Connected) return@collectLatest
        if (reconnected) refresh(state.adapter)
        while (true) {
            delay(REFRESH_EVERY)
            refresh(state.adapter)
        }
    }
}
