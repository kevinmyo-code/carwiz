package app.otto.garage

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal enum class CarReach(val settlesWithin: Duration?) {
    FirstTries(null),
    TryingAgain(10.seconds),
    Linked(20.seconds),
    Away(null),
}

internal val LinkState.carReach: CarReach
    get() = when (this) {
        is LinkState.Connecting -> CarReach.FirstTries
        is LinkState.Reconnecting -> if (attempt == 1) CarReach.FirstTries else CarReach.TryingAgain
        is LinkState.Connected -> CarReach.Linked
        LinkState.Idle, is LinkState.Paused, is LinkState.Asleep, is LinkState.Lost -> CarReach.Away
    }
