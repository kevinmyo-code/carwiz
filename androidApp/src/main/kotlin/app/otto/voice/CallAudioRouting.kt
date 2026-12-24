package app.otto.voice

import android.content.Context
import android.media.AudioManager
import android.os.Build
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class CallAudioRoute(val routing: AudioFocusRouting, val bluetooth: StateFlow<Boolean>, val refusals: Flow<Unit>)

fun callAudioRouting(context: Context, log: VoiceLog, bluetoothAllowed: () -> Boolean): CallAudioRoute {
    val audio = context.getSystemService(AudioManager::class.java)
    lateinit var watch: BluetoothWatch
    val screen = ScreenAtEar(context, log)
    val refused = { watch.refused() }
    val platform = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) CommunicationDeviceRouting(audio, log, bluetoothAllowed, refused, screen::earpiece) else SpeakerphoneRouting(context, audio, log, refused, { watch.refusedBefore }, screen::earpiece)
    watch = BluetoothWatch(platform, audio, log)
    return CallAudioRoute(AudioFocusRouting(watch, audio, log), watch.connected, watch.refusals)
}
