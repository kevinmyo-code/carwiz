package app.otto.voice

sealed interface TurnEvent {
    data object UserStarted : TurnEvent

    data class UserFinished(val reason: TurnEndReason) : TurnEvent

    data object BargeIn : TurnEvent

    data class Typed(val text: String) : TurnEvent
}
