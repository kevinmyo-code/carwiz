package app.otto.voice

import android.media.AudioFocusRequest
import android.media.AudioManager

class AudioFocusRouting(private val inner: AudioRouting, private val audio: AudioManager, private val log: VoiceLog) : AudioRouting {
    private val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(callAudioAttributes)
        .setOnAudioFocusChangeListener { change -> log.write("focus changed to ${focusChangeName(change)}, the call goes on") }
        .build()
    private var requested = false

    override fun route(mode: AudioMode): Boolean {
        if (!mode.spoken) return inner.route(mode).also { giveBack() }
        val held = requested
        take()
        val routed = inner.route(mode)
        if (!routed && !held) giveBack()
        return routed
    }

    override fun release() {
        try {
            inner.release()
        } finally {
            giveBack()
        }
    }

    private fun take() {
        if (requested) return
        requested = true
        val result = audio.requestAudioFocus(request)
        log.write("focus gain=transient result=${focusResultName(result)}")
    }

    private fun giveBack() {
        if (!requested) return
        requested = false
        audio.abandonAudioFocusRequest(request)
        log.write("focus abandoned")
    }
}

private fun focusResultName(result: Int): String = when (result) {
    AudioManager.AUDIOFOCUS_REQUEST_GRANTED -> "granted"
    AudioManager.AUDIOFOCUS_REQUEST_DELAYED -> "delayed"
    AudioManager.AUDIOFOCUS_REQUEST_FAILED -> "FAILED, other audio may keep playing"
    else -> "unknown_$result"
}

private fun focusChangeName(change: Int): String = when (change) {
    AudioManager.AUDIOFOCUS_GAIN -> "gain"
    AudioManager.AUDIOFOCUS_LOSS -> "loss"
    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> "loss_transient"
    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> "loss_transient_can_duck"
    else -> "unknown_$change"
}
