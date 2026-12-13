package app.otto.voice

import android.content.Context
import android.media.AudioManager
import android.os.Build

fun callAudioRouting(context: Context, log: VoiceLog, bluetoothAllowed: () -> Boolean): AudioFocusRouting {
    val audio = context.getSystemService(AudioManager::class.java)
    val platform = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) CommunicationDeviceRouting(audio, log, bluetoothAllowed) else SpeakerphoneRouting(context, audio, log)
    return AudioFocusRouting(BluetoothRerouting(platform, audio, log), audio, log)
}
