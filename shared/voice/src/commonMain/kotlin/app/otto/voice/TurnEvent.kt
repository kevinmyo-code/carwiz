package app.otto.voice

import kotlin.time.Duration

sealed interface TurnEvent {
    data class UserStarted(
        val preRollWindows: Int = BargeInGate.PRE_ROLL_WINDOWS,
        val via: TurnStartVia = TurnStartVia.Vad,
        val quiet: Duration? = null,
        val fromEchoTail: EchoTailStart? = null,
    ) : TurnEvent

    data class UserFinished(val reason: TurnEndReason) : TurnEvent

    data object BargeIn : TurnEvent

    data class Injected(val words: String) : TurnEvent

    data class Sent(val turn: ModelMessage.FromUser) : TurnEvent

    data class Noticed(val turn: ModelMessage.AppNoticed.BluetoothAllowed) : TurnEvent

    class Alerted(val raised: RaisedAlert, val promised: Boolean) : TurnEvent

    class Unsaid internal constructor(internal val taken: TakenAlerts, val failed: Boolean) : TurnEvent

    data object NoticeDue : TurnEvent

    data object Held : TurnEvent

    data object Resumed : TurnEvent

    data object MicCut : TurnEvent
}
