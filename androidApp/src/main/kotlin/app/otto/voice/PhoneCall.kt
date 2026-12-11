package app.otto.voice

import android.content.Context
import android.media.AudioManager
import app.otto.obd.DebugLog
import kotlinx.coroutines.flow.StateFlow

fun phoneCall(context: Context, car: StateFlow<CarSnapshot>, log: DebugLog, first: AudioMode): OttoCall {
    val voice = voiceLog(log)
    val audio = CallAudio(
        AudioRecordMicrophone(context, voice),
        AudioTrackSpeaker(VendorWiring.clipSounds, voice),
        callAudioRouting(context.getSystemService(AudioManager::class.java), voice),
    )
    return OttoCall(first, audio, VendorWiring.vendors(voice), SnapshotCarTools(car), VendorWiring.memory, voice)
}
