package app.otto.ui

import androidx.annotation.StringRes
import app.otto.R
import app.otto.voice.CallFace
import app.otto.voice.CallState

enum class MeterMotion { Ringing, Talking, Listening, Thinking, Still }

data class CallLook(@param:StringRes val word: Int, val motion: MeterMotion)

fun callLook(screen: CallScreenState): CallLook = look(screen.face)

@StringRes
fun holdHint(screen: CallScreenState): Int? = if (screen.resumesOnTap) R.string.call_hold_tap_speaker else null

fun callLook(state: CallState): CallLook = look(CallFace.of(state))

private fun look(face: CallFace): CallLook = when (face) {
    CallFace.OnHold -> CallLook(R.string.call_on_hold, MeterMotion.Still)
    CallFace.Muted -> CallLook(R.string.call_muted, MeterMotion.Still)
    CallFace.Ringing -> CallLook(R.string.call_ringing, MeterMotion.Ringing)
    CallFace.Listening -> CallLook(R.string.call_listening, MeterMotion.Listening)
    CallFace.Thinking -> CallLook(R.string.call_thinking, MeterMotion.Thinking)
    CallFace.Talking -> CallLook(R.string.call_talking, MeterMotion.Talking)
    CallFace.Ended -> CallLook(R.string.call_ended, MeterMotion.Still)
    CallFace.Dropped -> CallLook(R.string.call_dropped, MeterMotion.Still)
}
