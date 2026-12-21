package app.otto.ios

import app.otto.voice.AudioMode
import app.otto.voice.AudioRouting
import app.otto.voice.CallHold
import app.otto.voice.HoldCause
import app.otto.voice.VoiceLog
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionAllowBluetooth
import platform.AVFAudio.AVAudioSessionCategoryPlayAndRecord
import platform.AVFAudio.AVAudioSessionInterruptionNotification
import platform.AVFAudio.AVAudioSessionInterruptionTypeBegan
import platform.AVFAudio.AVAudioSessionInterruptionTypeEnded
import platform.AVFAudio.AVAudioSessionInterruptionTypeKey
import platform.AVFAudio.AVAudioSessionModeVoiceChat
import platform.AVFAudio.AVAudioSessionPortOverrideNone
import platform.AVFAudio.AVAudioSessionPortOverrideSpeaker
import platform.AVFAudio.setActive
import platform.Foundation.NSNotification
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber

@OptIn(ExperimentalForeignApi::class)
internal class AvAudioRouting(private val graph: CallAudioGraph, private val log: VoiceLog) : AudioRouting {
    private val lock = SynchronizedObject()
    private var spokenMode: AudioMode? = null

    val holds: Flow<CallHold> = callbackFlow {
        val interruptions = NSNotificationCenter.defaultCenter.addObserverForName(AVAudioSessionInterruptionNotification, AVAudioSession.sharedInstance(), null) { note ->
            interrupted(note)?.let { trySend(it) }
        }
        awaitClose { NSNotificationCenter.defaultCenter.removeObserver(interruptions) }
    }

    override fun route(mode: AudioMode): Boolean = synchronized(lock) {
        if (!mode.spoken) {
            release()
            return@synchronized true
        }
        val audio = AVAudioSession.sharedInstance()
        val port = if (mode == AudioMode.Speaker) AVAudioSessionPortOverrideSpeaker else AVAudioSessionPortOverrideNone
        try {
            tried("setting the call audio category") {
                audio.setCategory(AVAudioSessionCategoryPlayAndRecord, mode = AVAudioSessionModeVoiceChat, options = AVAudioSessionCategoryOptionAllowBluetooth, error = it)
            }
            tried("choosing the call audio output") { audio.overrideOutputAudioPort(port, it) }
            tried("starting the call audio") { audio.setActive(true, it) }
            spokenMode = mode
            log.write("route mode=${mode.name}")
            true
        } catch (e: IllegalStateException) {
            log.write("route failed: ${e.message}")
            false
        }
    }

    override fun release() = synchronized(lock) {
        spokenMode = null
        graph.stop()
        try {
            tried("releasing the call audio") { AVAudioSession.sharedInstance().setActive(false, it) }
            log.write("route released")
        } catch (e: IllegalStateException) {
            log.write("route not released: ${e.message}")
        }
    }

    private fun interrupted(note: NSNotification?): CallHold? = synchronized(lock) {
        val mode = spokenMode
        val type = (note?.userInfo?.get(AVAudioSessionInterruptionTypeKey) as? NSNumber)?.unsignedLongValue
        when {
            mode == null -> {
                log.write("audio interruption type=$type after the call routed nothing")
                null
            }
            type == AVAudioSessionInterruptionTypeBegan -> {
                log.write("audio interrupted, holding the call")
                graph.stop()
                CallHold.Held(HoldCause.LossTransient)
            }
            type == AVAudioSessionInterruptionTypeEnded && route(mode) -> {
                log.write("audio interruption over, rerouted mode=${mode.name}")
                CallHold.Released
            }
            else -> {
                log.write("audio interruption type=$type, the call stays held")
                null
            }
        }
    }
}
