package app.otto.voice

import android.content.Context
import app.otto.ble.BluetoothUse
import app.otto.ble.grants
import app.otto.ble.permissionsFor
import app.otto.graph.CallParts
import app.otto.obd.DebugLog
import app.otto.voice.turn.TurnModels

fun phoneCall(context: Context, wiring: VendorWiring, parts: CallParts, clipSets: ClipSets, turnModels: TurnModels, log: DebugLog, first: AudioMode, car: CallCar): OttoCall {
    val voice = CallLog(voiceLog(log))
    val route = callAudioRouting(context, voice) { context.grants(permissionsFor(BluetoothUse.Connect)) }
    val vendors = wiring.vendors(context, voice, turnModels)
    val clips = clipSets.of(vendors.clips)
    val audio = CallAudio(AudioRecordMicrophone(context, voice), AudioTrackSpeaker(clips.sounds, voice), route.routing, route.routing.holds, route.bluetooth, route.refusals)
    return parts.call(first, audio, vendors, clips.picker, wiring.vehicleKnowledge(context), voice, car)
}
