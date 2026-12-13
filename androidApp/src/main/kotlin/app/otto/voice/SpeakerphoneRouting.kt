package app.otto.voice

import android.media.AudioDeviceInfo
import android.media.AudioManager

class SpeakerphoneRouting(private val audio: AudioManager, private val log: VoiceLog) : AudioRouting {
    private var bluetoothOn = false

    override fun route(mode: AudioMode): Boolean {
        if (!mode.spoken) {
            release()
            return true
        }
        val bluetooth = mode == AudioMode.Speaker &&
            audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }
        audio.mode = AudioManager.MODE_IN_COMMUNICATION
        setBluetooth(bluetooth)
        setSpeakerphone(mode == AudioMode.Speaker && !bluetooth)
        val device = when {
            bluetooth -> AudioDeviceInfo.TYPE_BLUETOOTH_SCO
            mode == AudioMode.Speaker -> AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            else -> AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
        }
        log.write("route mode=${mode.name} device=${deviceName(device)}")
        return true
    }

    override fun release() {
        setBluetooth(false)
        setSpeakerphone(false)
        audio.mode = AudioManager.MODE_NORMAL
        log.write("route released")
    }

    @Suppress("DEPRECATION")
    private fun setBluetooth(on: Boolean) {
        if (on == bluetoothOn) return
        bluetoothOn = on
        if (on) audio.startBluetoothSco() else audio.stopBluetoothSco()
        audio.isBluetoothScoOn = on
    }

    @Suppress("DEPRECATION")
    private fun setSpeakerphone(on: Boolean) {
        audio.isSpeakerphoneOn = on
    }
}
