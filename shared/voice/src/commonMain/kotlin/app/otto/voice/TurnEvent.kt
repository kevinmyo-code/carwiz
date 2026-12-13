package app.otto.voice

sealed interface TurnEvent {
    data object UserStarted : TurnEvent

    data class UserFinished(val reason: TurnEndReason) : TurnEvent

    data object BargeIn : TurnEvent

    data class Sent(val turn: ModelMessage.FromUser) : TurnEvent

    data object Held : TurnEvent

    data object Resumed : TurnEvent

    data object MicCut : TurnEvent
}
