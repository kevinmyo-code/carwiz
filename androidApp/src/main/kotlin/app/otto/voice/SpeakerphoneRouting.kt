package app.otto.voice

import android.media.AudioManager

class SpeakerphoneRouting(private val audio: AudioManager, private val log: VoiceLog) : AudioRouting {
    override fun route(mode: AudioMode): Boolean {
        if (!mode.spoken) {
            release()
            return true
        }
        audio.mode = AudioManager.MODE_IN_COMMUNICATION
        setSpeakerphone(mode == AudioMode.Speaker)
        log.write("route mode=${mode.name} speakerphone=${mode == AudioMode.Speaker}")
        return true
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
