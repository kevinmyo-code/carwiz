package app.otto.ios

import app.otto.voice.AudioMode
import app.otto.voice.AudioRouting
import app.otto.voice.CallHold
import app.otto.voice.HoldCause
import app.otto.voice.RouteHolds
import app.otto.voice.VoiceLog
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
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
import platform.AVFAudio.AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation
import platform.AVFAudio.setActive
import platform.Foundation.NSNotification
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber
import platform.UIKit.UIApplicationDidBecomeActiveNotification

@OptIn(ExperimentalForeignApi::class)
internal class AvAudioRouting(private val graph: CallAudioGraph, private val log: VoiceLog) : AudioRouting {
    private val lock = SynchronizedObject()
    private val tracked = RouteHolds(log)

    val holds: Flow<CallHold> = callbackFlow {
        val center = NSNotificationCenter.defaultCenter
        val interruptions = center.addObserverForName(AVAudioSessionInterruptionNotification, AVAudioSession.sharedInstance(), null) { note -> interrupted(note) }
        val returns = center.addObserverForName(UIApplicationDidBecomeActiveNotification, null, null) { _ -> bringBack("the app is on screen again") }
        launch { tracked.holds.collect { send(it) } }
        awaitClose {
            center.removeObserver(interruptions)
            center.removeObserver(returns)
        }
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
            log.write("route mode=${mode.name}")
            tracked.routed(mode)
            true
        } catch (e: IllegalStateException) {
            log.write("route failed: ${e.message}")
            false
        }
    }

    override fun release() = synchronized(lock) {
        tracked.unrouted()
        graph.stop()
        try {
            tried("releasing the call audio") {
                AVAudioSession.sharedInstance().setActive(false, withOptions = AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation, error = it)
            }
            log.write("route released")
        } catch (e: IllegalStateException) {
            log.write("route not released: ${e.message}")
        }
    }

    private fun interrupted(note: NSNotification?) = synchronized(lock) {
        when (val type = (note?.userInfo?.get(AVAudioSessionInterruptionTypeKey) as? NSNumber)?.unsignedLongValue) {
            AVAudioSessionInterruptionTypeBegan -> hold()
            AVAudioSessionInterruptionTypeEnded -> bringBack("the audio interruption is over")
            else -> log.write("audio interruption type=$type, nothing changes")
        }
    }

    private fun hold() {
        if (!tracked.lost(HoldCause.Loss)) return log.write("audio interrupted after the call routed nothing")
        log.write("audio interrupted, holding the call")
        graph.stop()
    }

    private fun bringBack(why: String) = synchronized(lock) {
        val mode = tracked.heldMode ?: return@synchronized
        if (!route(mode)) log.write("$why, but the call audio did not come back, so the call stays held")
    }
}
