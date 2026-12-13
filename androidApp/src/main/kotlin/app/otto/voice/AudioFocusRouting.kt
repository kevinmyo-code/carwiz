package app.otto.voice

import android.media.AudioFocusRequest
import android.media.AudioManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AudioFocusRouting(private val inner: AudioRouting, private val audio: AudioManager, private val log: VoiceLog) : AudioRouting {
    private val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(callAudioAttributes)
        .setOnAudioFocusChangeListener(::focusChanged)
        .build()
    private var requested = false
    private var spokenMode: AudioMode? = null
    private val holding = MutableStateFlow<CallHold>(CallHold.Released)
    val holds: StateFlow<CallHold> = holding.asStateFlow()

    @Synchronized
    override fun route(mode: AudioMode): Boolean {
        if (!mode.spoken) {
            spokenMode = null
            return inner.route(mode).also { giveBack() }
        }
        val held = requested
        if (!take()) {
            spokenMode = mode
            return true
        }
        val routed = inner.route(mode)
        if (routed) spokenMode = mode else if (!held) giveBack()
        return routed
    }

    @Synchronized
    override fun release() {
        spokenMode = null
        try {
            inner.release()
        } finally {
            giveBack()
        }
    }

    @Synchronized
    private fun focusChanged(change: Int) {
        val mode = spokenMode
        val cause = holdCauses[change]
        when {
            mode == null -> log.write("focus changed to ${focusChangeName(change)} after the call routed nothing")
            cause != null -> {
                log.write("focus changed to ${focusChangeName(change)}, holding the call")
                holding.value = CallHold.Held(cause)
                inner.release()
            }
            change == AudioManager.AUDIOFOCUS_GAIN -> {
                log.write("focus changed to gain, rerouting mode=${mode.name}")
                inner.route(mode)
                holding.value = CallHold.Released
            }
            else -> log.write("focus changed to ${focusChangeName(change)}, the call goes on")
        }
    }

    private fun take(): Boolean {
        if (requested && holding.value == CallHold.Released) return true
        requested = true
        val result = audio.requestAudioFocus(request)
        log.write("focus gain=transient result=${focusResultName(result)}")
        val granted = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        holding.value = if (granted) CallHold.Released else CallHold.Held(HoldCause.Refused)
        return granted
    }

    private fun giveBack() {
        if (!requested) return
        requested = false
        audio.abandonAudioFocusRequest(request)
        log.write("focus abandoned")
    }
}

private val holdCauses = mapOf(
    AudioManager.AUDIOFOCUS_LOSS to HoldCause.Loss,
    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT to HoldCause.LossTransient,
)

private fun focusResultName(result: Int): String = when (result) {
    AudioManager.AUDIOFOCUS_REQUEST_GRANTED -> "granted"
    AudioManager.AUDIOFOCUS_REQUEST_DELAYED -> "delayed"
    AudioManager.AUDIOFOCUS_REQUEST_FAILED -> "FAILED, holding the call"
    else -> "unknown_$result"
}

private fun focusChangeName(change: Int): String = when (change) {
    AudioManager.AUDIOFOCUS_GAIN -> "gain"
    AudioManager.AUDIOFOCUS_LOSS -> "loss"
    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> "loss_transient"
    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> "loss_transient_can_duck"
    else -> "unknown_$change"
}
