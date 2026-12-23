package app.otto.voice

import kotlin.time.Instant

enum class ClearStop(val line: String) {
    GuestCar("I only clear codes on your own car, so I left this one alone."),
    NoCar("There's no car in the app yet, so I can't clear any codes. Scan your car first, then ask me again."),
    NoAdapter("The adapter's not connected, so I couldn't clear anything. Plug it in with the ignition on and ask me again."),
    AnotherCar("The adapter's in a different car, so I didn't clear anything."),
    CarUnknown("I can't tell if the adapter's in this car, so I didn't clear anything. Forget the adapter on the OBD adapter page, scan this car, and ask me again."),
    NotAnswering("The car's not answering, so I didn't clear anything."),
    NothingStored("There aren't any codes stored, so there's nothing to clear."),
    Moving("You're moving, so I'm leaving it for now. Ask me again once you're parked."),
    SpeedUnknown("The car didn't tell me its speed, so I can't be sure you're parked, and I didn't clear anything. Park with the ignition on and ask me again."),
    CarRefused("The car said no, so nothing got erased. A lot of cars only clear with the engine off and the key on. Try that and ask me again."),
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
