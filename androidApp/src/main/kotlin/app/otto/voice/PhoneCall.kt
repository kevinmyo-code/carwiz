package app.otto.voice

import ai.onnxruntime.OrtSession
import android.content.Context
import app.otto.ble.BluetoothUse
import app.otto.ble.grants
import app.otto.ble.permissionsFor
import app.otto.obd.DebugLog
import app.otto.voice.onnx.TurnModels
import kotlinx.datetime.TimeZone

fun phoneCall(context: Context, wiring: VendorWiring, tools: CarTools, guestReads: GuestReads, clipSets: ClipSets, turnModels: TurnModels<OrtSession>, memory: Memory, log: DebugLog, first: AudioMode, car: CallCar, choice: CarChoice, intro: IntroBook, names: NameBook): OttoCall {
    val voice = CallLog(voiceLog(log))
    val route = callAudioRouting(context, voice) { context.grants(permissionsFor(BluetoothUse.Connect)) }
    val vendors = wiring.vendors(context, voice, turnModels)
    val clips = clipSets.of(vendors.clips)
    val audio = CallAudio(AudioRecordMicrophone(context, voice), AudioTrackSpeaker(clips.sounds, voice), route.routing, route.routing.holds, route.bluetooth, route.refusals)
    return OttoCall(first, audio, vendors, clips.picker, tools, guestReads, wiring.vehicleKnowledge(context), memory, voice, TimeZone::currentSystemDefault, start = car, choice = choice, intro = intro, names = names)
}
