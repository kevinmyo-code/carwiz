package app.otto.voice

import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.annotation.RequiresApi

@RequiresApi(Build.VERSION_CODES.S)
class CommunicationDeviceRouting(private val audio: AudioManager, private val log: VoiceLog) : AudioRouting {
    override fun route(mode: AudioMode): Boolean {
        val type = when (mode) {
            AudioMode.Speaker -> AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            AudioMode.Earpiece -> AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
            AudioMode.ChatOnly -> {
                release()
                return true
            }
        }
        val device = audio.availableCommunicationDevices.firstOrNull { it.type == type }
        if (device == null) {
            log.write("route mode=${mode.name} failed: no ${mode.name.lowercase()} on this phone")
            return false
        }
        audio.mode = AudioManager.MODE_IN_COMMUNICATION
        val routed = audio.setCommunicationDevice(device)
        log.write("route mode=${mode.name} device=$type ok=$routed")
        return routed
    }

    override fun release() {
        audio.clearCommunicationDevice()
        audio.mode = AudioManager.MODE_NORMAL
        log.write("route released")
    }
}
