package app.otto.ui

import androidx.annotation.StringRes
import app.otto.R
import app.otto.voice.CallState
import app.otto.voice.HoldCause
import kotlin.time.Duration

enum class MeterMotion { Ringing, Talking, Listening, Thinking, Still }

data class CallLook(@param:StringRes val word: Int, val motion: MeterMotion)

fun callLook(screen: CallScreenState): CallLook =
    if (screen.heldCause != null) CallLook(R.string.call_on_hold, MeterMotion.Still) else callLook(screen.call)

@StringRes
fun holdHint(screen: CallScreenState): Int? = when (screen.heldCause) {
    HoldCause.Loss, HoldCause.Refused -> R.string.call_hold_tap_speaker
    HoldCause.LossTransient, null -> null
}

fun callLook(state: CallState): CallLook = when (state) {
    CallState.PickingUp -> CallLook(R.string.call_ringing, MeterMotion.Ringing)
    CallState.Listening -> CallLook(R.string.call_listening, MeterMotion.Listening)
    CallState.Thinking -> CallLook(R.string.call_thinking, MeterMotion.Thinking)
    CallState.Speaking -> CallLook(R.string.call_talking, MeterMotion.Talking)
    CallState.Ended -> CallLook(R.string.call_ended, MeterMotion.Still)
    CallState.Dropped -> CallLook(R.string.call_dropped, MeterMotion.Still)
}

fun callTime(elapsed: Duration): String = "%d:%02d".format(elapsed.inWholeMinutes, elapsed.inWholeSeconds % 60)
