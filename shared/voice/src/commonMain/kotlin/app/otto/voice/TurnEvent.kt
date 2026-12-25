package app.otto.voice

import kotlin.time.Duration

sealed interface TurnEvent {
    sealed interface Queued : TurnEvent

    data class UserStarted(
        val preRollWindows: Int = BargeInGate.PRE_ROLL_WINDOWS,
        val via: TurnStartVia = TurnStartVia.Vad,
        val quiet: Duration? = null,
        val fromEchoTail: EchoTailStart? = null,
    ) : TurnEvent

    data object UserPaused : TurnEvent

    data object UserKeptTalking : TurnEvent

    data class UserFinished(val reason: TurnEndReason) : TurnEvent

    data object BargeIn : TurnEvent

    data class Injected(val words: String) : Queued

    data class Sent(val turn: ModelMessage.FromUser) : TurnEvent

    data class Noticed(val turn: ModelMessage.AppNoticed.BluetoothAllowed) : Queued

    class Alerted(val raised: RaisedAlert, val promised: Boolean) : Queued

    class Unsaid internal constructor(internal val taken: TakenAlerts, val failed: Boolean) : Queued

    data object NoticeDue : Queued

    data object CarMoved : Queued

    data object ToolsBack : Queued

    data object Held : Queued

    data object Resumed : Queued

    data object MicCut : TurnEvent
}
