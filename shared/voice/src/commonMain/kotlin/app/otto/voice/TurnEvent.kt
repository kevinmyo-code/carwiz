package app.otto.voice

sealed interface TurnEvent {
    data class UserStarted(val preRollWindows: Int = BargeInGate.PRE_ROLL_WINDOWS) : TurnEvent

    data class UserFinished(val reason: TurnEndReason) : TurnEvent

    data object BargeIn : TurnEvent

    data class Sent(val turn: ModelMessage.FromUser) : TurnEvent

    data object Held : TurnEvent
}
