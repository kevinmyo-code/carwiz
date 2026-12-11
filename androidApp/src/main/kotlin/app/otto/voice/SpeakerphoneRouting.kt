package app.otto.voice

import android.media.AudioManager

class SpeakerphoneRouting(private val audio: AudioManager, private val log: VoiceLog) : AudioRouting {
    override fun route(mode: AudioMode) {
        if (!mode.spoken) return release()
        audio.mode = AudioManager.MODE_IN_COMMUNICATION
        setSpeakerphone(mode == AudioMode.Speaker)
        log.write("route mode=${mode.name} speakerphone=${mode == AudioMode.Speaker}")
    }

    override fun release() {
        setSpeakerphone(false)
        audio.mode = AudioManager.MODE_NORMAL
        log.write("route released")
    }

    @Suppress("DEPRECATION")
    private fun setSpeakerphone(on: Boolean) {
        audio.isSpeakerphoneOn = on
    }
}
