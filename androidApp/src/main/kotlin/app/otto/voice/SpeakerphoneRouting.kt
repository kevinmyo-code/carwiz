package app.otto.voice

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import kotlin.time.Duration.Companion.seconds

internal val scoConnectWait = 4.seconds

class SpeakerphoneRouting(
    private val context: Context,
    private val audio: AudioManager,
    private val log: VoiceLog,
    private val bluetoothRefused: () -> Unit,
    private val refusedBefore: () -> Boolean,
    private val earpiece: (inUse: Boolean) -> Unit,
    private val handler: Handler = Handler(Looper.getMainLooper()),
) : AudioRouting {
    private var sco = Sco.Off
    private val giveUp = Runnable { scoFailed("no_connect_after_ms=${scoConnectWait.inWholeMilliseconds}") }

    private val scoState = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = scoChanged(intent.getIntExtra(AudioManager.EXTRA_SCO_AUDIO_STATE, AudioManager.SCO_AUDIO_STATE_ERROR))
    }

    @Synchronized
    override fun route(mode: AudioMode): Boolean {
        if (!mode.spoken) {
            release()
            return true
        }
        audio.mode = AudioManager.MODE_IN_COMMUNICATION
        val carListed = mode == AudioMode.Handset &&
            audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }
        if (carListed) {
            earpiece(false)
            if (refusedBefore()) skipSco() else startSco()
            return true
        }
        stopSco()
        setSpeakerphone(mode == AudioMode.Speaker)
        val device = if (mode == AudioMode.Speaker) AudioDeviceInfo.TYPE_BUILTIN_SPEAKER else wiredHeadset() ?: AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
        earpiece(device == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE)
        log.write("route mode=${mode.name} device=${deviceName(device)}")
        return true
    }

    @Synchronized
    override fun release() {
        earpiece(false)
        stopSco()
        setSpeakerphone(false)
        audio.mode = AudioManager.MODE_NORMAL
        log.write("route released")
    }

    private fun wiredHeadset(): Int? = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.type in wiredCallDevices }?.type

    @Suppress("DEPRECATION")
    private fun startSco() {
        if (sco != Sco.Off) return
        sco = Sco.Asked
        setSpeakerphone(false)
        context.registerReceiver(scoState, IntentFilter(AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED))
        handler.postDelayed(giveUp, scoConnectWait.inWholeMilliseconds)
        audio.startBluetoothSco()
        log.write("route mode=Handset device=bluetooth_sco sco=asked")
    }

    private fun skipSco() {
        stopSco()
        setSpeakerphone(true)
        log.write("route mode=Handset device=speaker sco skipped=refused_before")
        bluetoothRefused()
    }

    @Suppress("DEPRECATION")
    private fun stopSco() {
        if (sco == Sco.Off) return
        sco = Sco.Off
        handler.removeCallbacks(giveUp)
        context.unregisterReceiver(scoState)
        audio.stopBluetoothSco()
        audio.isBluetoothScoOn = false
    }

    @Synchronized
    private fun scoChanged(state: Int) {
        if (sco == Sco.Off) return
        log.write("sco state=${scoStateName(state)}")
        when (state) {
            AudioManager.SCO_AUDIO_STATE_CONNECTING -> sco = Sco.Connecting
            AudioManager.SCO_AUDIO_STATE_CONNECTED -> scoConnected()
            AudioManager.SCO_AUDIO_STATE_DISCONNECTED -> if (sco != Sco.Asked) scoFailed("disconnected")
            else -> scoFailed(scoStateName(state))
        }
    }

    @Suppress("DEPRECATION")
    private fun scoConnected() {
        sco = Sco.Connected
        handler.removeCallbacks(giveUp)
        audio.isBluetoothScoOn = true
        setSpeakerphone(false)
        log.write("route mode=Handset device=bluetooth_sco sco=connected")
    }

    @Synchronized
    private fun scoFailed(why: String) {
        if (sco == Sco.Off) return
        stopSco()
        setSpeakerphone(true)
        log.write("route mode=Handset device=speaker sco=$why")
        bluetoothRefused()
    }

    @Suppress("DEPRECATION")
    private fun setSpeakerphone(on: Boolean) {
        audio.isSpeakerphoneOn = on
    }

    private enum class Sco { Off, Asked, Connecting, Connected }
}

private fun scoStateName(state: Int): String = when (state) {
    AudioManager.SCO_AUDIO_STATE_CONNECTING -> "connecting"
    AudioManager.SCO_AUDIO_STATE_CONNECTED -> "connected"
    AudioManager.SCO_AUDIO_STATE_DISCONNECTED -> "disconnected"
    AudioManager.SCO_AUDIO_STATE_ERROR -> "error"
    else -> "unknown_$state"
}
