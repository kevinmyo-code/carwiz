package app.otto.voice

sealed interface CallHold {
    data class Held(val cause: HoldCause) : CallHold

    data object Released : CallHold
}

enum class HoldCause(val wire: String) {
    Loss("loss"),
    LossTransient("loss_transient"),
    Refused("refused"),
}
