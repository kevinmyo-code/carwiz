package app.otto.voice

import ai.onnxruntime.OrtSession
import android.content.Context
import app.otto.ble.BluetoothUse
import app.otto.ble.grants
import app.otto.ble.permissionsFor
import app.otto.model.Units
import app.otto.obd.DebugLog
import app.otto.voice.onnx.TurnModels
import kotlinx.datetime.TimeZone

fun phoneCall(context: Context, wiring: VendorWiring, tools: CarTools, guestReads: GuestReads, clips: ClipPicker, sounds: ClipSounds, turnModels: TurnModels<OrtSession>, units: Units, memory: Memory, log: DebugLog, first: AudioMode, car: CallCar, choice: CarChoice, intro: IntroBook): OttoCall {
    val voice = voiceLog(log)
    val route = callAudioRouting(context, voice) { context.grants(permissionsFor(BluetoothUse.Connect)) }
    val audio = CallAudio(AudioRecordMicrophone(context, voice), AudioTrackSpeaker(sounds, voice), route.routing, route.routing.holds, route.bluetooth, route.refusals)
    val vendors = wiring.vendors(context, voice, turnModels, units)
    return OttoCall(first, audio, vendors, clips, tools, guestReads, wiring.vehicleKnowledge(context), memory, voice, TimeZone::currentSystemDefault, start = car, choice = choice, intro = intro)
}
