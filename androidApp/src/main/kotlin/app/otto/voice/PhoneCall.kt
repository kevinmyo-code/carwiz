package app.otto.voice

import ai.onnxruntime.OrtSession
import android.content.Context
import android.media.AudioManager
import app.otto.ble.BluetoothUse
import app.otto.ble.grants
import app.otto.ble.permissionsFor
import app.otto.model.Units
import app.otto.obd.DebugLog
import app.otto.voice.onnx.TurnModels

fun phoneCall(context: Context, tools: CarTools, clips: ClipPicker, sounds: ClipSounds, turnModels: TurnModels<OrtSession>, units: Units, log: DebugLog, first: AudioMode): OttoCall {
    val voice = voiceLog(log)
    val audio = CallAudio(
        AudioRecordMicrophone(context, voice),
        AudioTrackSpeaker(sounds, voice),
        callAudioRouting(context.getSystemService(AudioManager::class.java), voice) { context.grants(permissionsFor(BluetoothUse.Connect)) },
    )
    val vendors = VendorWiring.vendors(context, voice, turnModels, units)
    return OttoCall(first, audio, vendors, clips, tools, VendorWiring.vehicleKnowledge(context), VendorWiring.memory, voice)
}
