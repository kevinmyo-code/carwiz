package app.otto.voice

import android.content.Context
import android.media.AudioManager
import app.otto.obd.DebugLog
import app.otto.voice.onnx.TurnModels

fun phoneCall(context: Context, tools: CarTools, clips: ClipPicker, turnModels: TurnModels, log: DebugLog, first: AudioMode): OttoCall {
    val voice = voiceLog(log)
    val audio = CallAudio(
        AudioRecordMicrophone(context, voice),
        AudioTrackSpeaker(VendorWiring.clipSounds, voice),
        callAudioRouting(context.getSystemService(AudioManager::class.java), voice),
    )
    return OttoCall(first, audio, VendorWiring.vendors(context, voice, turnModels), clips, tools, VendorWiring.memory, voice)
}
