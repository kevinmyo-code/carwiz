package app.otto.garage

internal enum class CarReach { Trying, Linked, Away }

internal val LinkState.carReach: CarReach
    get() = when (this) {
        is LinkState.Connecting -> CarReach.Trying
        is LinkState.Reconnecting -> if (attempt == 1) CarReach.Trying else CarReach.Away
        is LinkState.Connected -> CarReach.Linked
        LinkState.Idle, is LinkState.Paused, is LinkState.Asleep, is LinkState.Lost -> CarReach.Away
    }
