package app.otto.voice

import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper

class BluetoothRerouting(
    private val inner: AudioRouting,
    private val audio: AudioManager,
    private val log: VoiceLog,
    private val handler: Handler = Handler(Looper.getMainLooper()),
) : AudioRouting {
    private var spokenMode: AudioMode? = null

    private val watch = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) = changed("added", added)

        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) = changed("removed", removed)
    }

    @Synchronized
    override fun route(mode: AudioMode): Boolean {
        val routed = inner.route(mode)
        if (!mode.spoken) stopWatching() else if (routed) startWatching(mode)
        return routed
    }

    @Synchronized
    override fun release() {
        stopWatching()
        inner.release()
    }

    private fun startWatching(mode: AudioMode) {
        val watching = spokenMode != null
        spokenMode = mode
        if (!watching) audio.registerAudioDeviceCallback(watch, handler)
    }

    private fun stopWatching() {
        if (spokenMode == null) return
        spokenMode = null
        audio.unregisterAudioDeviceCallback(watch)
    }

    @Synchronized
    private fun changed(what: String, devices: Array<out AudioDeviceInfo>) {
        val mode = spokenMode ?: return
        val bluetooth = devices.filter { it.type in bluetoothCallDevices }
        if (bluetooth.isEmpty()) return
        log.write("bluetooth $what device=${bluetooth.joinToString(",") { deviceName(it.type) }}, rerouting mode=${mode.name}")
        inner.route(mode)
    }
}
