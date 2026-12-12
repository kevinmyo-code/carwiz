package app.otto.ios

import app.otto.voice.AudioMode
import app.otto.voice.AudioRouting
import app.otto.voice.VoiceLog
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionAllowBluetooth
import platform.AVFAudio.AVAudioSessionCategoryPlayAndRecord
import platform.AVFAudio.AVAudioSessionModeVoiceChat
import platform.AVFAudio.AVAudioSessionPortOverrideNone
import platform.AVFAudio.AVAudioSessionPortOverrideSpeaker
import platform.AVFAudio.setActive

@OptIn(ExperimentalForeignApi::class)
internal class AvAudioRouting(private val log: VoiceLog) : AudioRouting {
    override fun route(mode: AudioMode): Boolean {
        if (!mode.spoken) {
            release()
            return true
        }
        val audio = AVAudioSession.sharedInstance()
        val port = if (mode == AudioMode.Speaker) AVAudioSessionPortOverrideSpeaker else AVAudioSessionPortOverrideNone
        return try {
            tried("setting the call audio category") {
                audio.setCategory(AVAudioSessionCategoryPlayAndRecord, mode = AVAudioSessionModeVoiceChat, options = AVAudioSessionCategoryOptionAllowBluetooth, error = it)
            }
            tried("choosing the call audio output") { audio.overrideOutputAudioPort(port, it) }
            tried("starting the call audio") { audio.setActive(true, it) }
            log.write("route mode=${mode.name}")
            true
        } catch (e: IllegalStateException) {
            log.write("route failed: ${e.message}")
            false
        }
    }

    override fun release() {
        try {
            tried("releasing the call audio") { AVAudioSession.sharedInstance().setActive(false, it) }
            log.write("route released")
        } catch (e: IllegalStateException) {
            log.write("route not released: ${e.message}")
        }
    }
}
