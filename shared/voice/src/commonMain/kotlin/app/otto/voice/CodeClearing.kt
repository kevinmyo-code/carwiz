package app.otto.voice

import kotlin.time.Instant

enum class ClearStop(val line: String) {
    GuestCar("I only clear codes on your own car, so I didn't clear anything on this one."),
    NoCar("There's no car saved in the app yet, so I can't clear codes."),
    NoAdapter("No adapter is connected, so I didn't clear anything. Plug it in with the ignition on and ask me again."),
    AnotherCar("The adapter is reading a different car than this one, so I didn't clear anything."),
    CarUnknown("I can't tell if the adapter is in this car, so I didn't clear anything. Disconnect the adapter in the garage, scan from this car's page, and ask me again."),
    NotAnswering("The car isn't answering, so I didn't send it anything."),
    NothingStored("The car has no stored codes, so there's nothing to clear."),
    Moving("The car is moving, so I didn't clear anything. Ask me again once you're parked."),
    SpeedUnknown("The car didn't give its speed, so I can't tell that it's parked, and I didn't clear anything. Park with the ignition on and ask me again."),
    CarRefused("The car turned the clear down, so nothing was erased. Many cars only clear with the engine off and the key on. Switch the engine off, leave the ignition on, and ask me again."),
}

sealed interface ClearStart {
    data class Ready(val codes: List<String>) : ClearStart

    data class Stopped(val why: ClearStop) : ClearStart
}

sealed interface ClearSent {
    data object Cleared : ClearSent

    data class CameBack(val codes: List<String>) : ClearSent

    data object Unconfirmed : ClearSent
}

sealed interface ClearOutcome {
    data class Stopped(val why: ClearStop) : ClearOutcome

    data class Sent(val sent: ClearSent) : ClearOutcome
}

data class LastClear(val at: Instant, val codes: List<String>, val sent: ClearSent)
