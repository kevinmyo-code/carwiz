package app.otto.voice

import android.media.AudioManager
import android.os.Build

fun callAudioRouting(audio: AudioManager, log: VoiceLog, bluetoothAllowed: () -> Boolean): AudioRouting {
    val platform = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) CommunicationDeviceRouting(audio, log, bluetoothAllowed) else SpeakerphoneRouting(audio, log)
    return AudioFocusRouting(BluetoothRerouting(platform, audio, log), audio, log)
}
