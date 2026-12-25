package app.otto.garage

sealed interface LinkState {
    data object Idle : LinkState
    data class Connecting(val adapter: NearbyAdapter, val restored: Boolean = false) : LinkState
    data class Connected(val adapter: NearbyAdapter) : LinkState
    data class Reconnecting(val adapter: NearbyAdapter, val attempt: Int) : LinkState
    data class Paused(val adapter: NearbyAdapter) : LinkState
    data class Asleep(val adapter: NearbyAdapter) : LinkState
    data class Lost(val adapter: NearbyAdapter, val problem: ScanProblem) : LinkState
}

val LinkState.heldAdapter: NearbyAdapter?
    get() = when (this) {
        is LinkState.Connecting -> adapter
        is LinkState.Connected -> adapter
        is LinkState.Reconnecting -> adapter
        is LinkState.Paused -> adapter
        is LinkState.Asleep -> adapter
        LinkState.Idle, is LinkState.Lost -> null
    }

val LinkState.activeAdapter: NearbyAdapter?
    get() = when (this) {
        is LinkState.Connecting -> adapter
        is LinkState.Connected -> adapter
        is LinkState.Reconnecting -> adapter
        is LinkState.Paused -> adapter
        LinkState.Idle, is LinkState.Asleep, is LinkState.Lost -> null
    }

internal val LinkState.letsAnotherStandIn: Boolean
    get() = this is LinkState.Asleep || this is LinkState.Reconnecting && attempt >= STAND_IN_FROM_ATTEMPT

private const val STAND_IN_FROM_ATTEMPT = 2
