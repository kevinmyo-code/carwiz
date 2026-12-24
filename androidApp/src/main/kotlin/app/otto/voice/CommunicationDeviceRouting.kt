package app.otto.voice

import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.annotation.RequiresApi

@RequiresApi(Build.VERSION_CODES.S)
class CommunicationDeviceRouting(
    private val audio: AudioManager,
    private val log: VoiceLog,
    private val bluetoothAllowed: () -> Boolean,
    private val bluetoothRefused: () -> Unit,
    private val earpiece: (inUse: Boolean) -> Unit,
) : AudioRouting {
    override fun route(mode: AudioMode): Boolean {
        if (!mode.spoken) {
            release()
            return true
        }
        val available = audio.availableCommunicationDevices
        val candidates = preferredDevices(mode).mapNotNull { type -> available.firstOrNull { it.type == type } }
        if (candidates.isEmpty()) {
            log.write("route mode=${mode.name} failed: no ${mode.name.lowercase()} on this phone")
            return false
        }
        audio.mode = AudioManager.MODE_IN_COMMUNICATION
        val (bluetooth, phone) = candidates.partition { it.type in bluetoothCallDevices }
        if (bluetooth.any { select(mode, it) }) return true
        if (bluetooth.isEmpty()) return phone.any { select(mode, it) }
        bluetoothRefused()
        return available.firstOrNull { it.type == bluetoothFallback }?.let { select(mode, it) } ?: false
    }

    override fun release() {
        earpiece(false)
        audio.clearCommunicationDevice()
        audio.mode = AudioManager.MODE_NORMAL
        log.write("route released")
    }

    private fun select(mode: AudioMode, device: AudioDeviceInfo): Boolean {
        val routed = audio.communicationDevice?.type == device.type || audio.setCommunicationDevice(device)
        val permission = if (bluetoothAllowed()) "" else " bluetooth_connect=denied"
        log.write("route mode=${mode.name} device=${deviceName(device.type)} ok=$routed$permission")
        if (routed) earpiece(device.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE)
        return routed
    }
}
