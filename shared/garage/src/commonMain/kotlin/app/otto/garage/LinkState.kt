package app.otto.garage

sealed interface LinkState {
    data object Idle : LinkState
    data class Connecting(val adapter: NearbyAdapter) : LinkState
    data class Connected(val adapter: NearbyAdapter) : LinkState
    data class Reconnecting(val adapter: NearbyAdapter, val attempt: Int) : LinkState
    data class Lost(val adapter: NearbyAdapter, val problem: ScanProblem) : LinkState
}

val LinkState.heldAdapter: NearbyAdapter?
    get() = when (this) {
        is LinkState.Connecting -> adapter
        is LinkState.Connected -> adapter
        is LinkState.Reconnecting -> adapter
        LinkState.Idle, is LinkState.Lost -> null
    }
