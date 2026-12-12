package app.otto.voice

import kotlin.time.Duration

sealed interface TurnMark {
    data class Pickup(val afterCallStart: Duration) : TurnMark

    data class EndOfTurn(val reason: TurnEndReason, val afterLastWord: Duration) : TurnMark

    data class SpeechToTextSetUpWait(val took: Duration) : TurnMark

    data class SpeechToTextTail(val step: SpeechToTextStep, val afterTurnEnd: Duration) : TurnMark

    data class ModelRequest(val afterTurnEnd: Duration) : TurnMark

    data class ModelFirstToken(val round: Int, val afterRequest: Duration) : TurnMark

    data class ToolTime(val tool: String, val took: Duration) : TurnMark

    data class FirstAudio(val afterLastWord: Duration) : TurnMark

    data class BargeInStop(val took: Duration) : TurnMark

    data class TimedOut(val wait: VendorWait, val after: Duration) : TurnMark

    data class VendorFailed(val wait: VendorWait, val after: Duration, val cause: String) : TurnMark

    data class HeardNoWords(val after: Duration) : TurnMark
}
