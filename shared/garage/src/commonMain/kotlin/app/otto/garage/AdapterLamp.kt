package app.otto.garage

enum class AdapterLamp { NoAdapter, Waiting, Connected, Stopped }

val LinkState.lamp: AdapterLamp
    get() = when (this) {
        LinkState.Idle -> AdapterLamp.NoAdapter
        is LinkState.Connecting, is LinkState.Reconnecting, is LinkState.Paused -> AdapterLamp.Waiting
        is LinkState.Connected -> AdapterLamp.Connected
        is LinkState.Asleep, is LinkState.Lost -> AdapterLamp.Stopped
    }
