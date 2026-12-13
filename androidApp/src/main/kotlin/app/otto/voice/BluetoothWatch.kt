package app.otto.voice

import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class BluetoothWatch(
    private val inner: AudioRouting,
    private val audio: AudioManager,
    private val log: VoiceLog,
    private val handler: Handler = Handler(Looper.getMainLooper()),
) : AudioRouting {
    private val listed = MutableStateFlow(bluetoothListed())
    val connected: StateFlow<Boolean> = listed.asStateFlow()
    private val refusedCalls = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    val refusals: SharedFlow<Unit> = refusedCalls.asSharedFlow()
    private var watching = false
    @Volatile
    var refusedBefore = false
        private set
    private var spokenMode: AudioMode? = null

    private val watch = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) = changed("added", added)

        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) = changed("removed", removed)
    }

    @Synchronized
    override fun route(mode: AudioMode): Boolean {
        startWatching()
        spokenMode = mode.takeIf { it.spoken }
        return inner.route(mode)
    }

    fun refused() {
        refusedBefore = true
        log.write("bluetooth refused the call")
        refusedCalls.tryEmit(Unit)
    }

    @Synchronized
    override fun release() {
        stopWatching()
        inner.release()
    }

    private fun startWatching() {
        if (watching) return
        watching = true
        refusedBefore = false
        listed.value = bluetoothListed()
        audio.registerAudioDeviceCallback(watch, handler)
    }

    private fun stopWatching() {
        spokenMode = null
        if (!watching) return
        watching = false
        audio.unregisterAudioDeviceCallback(watch)
    }

    @Synchronized
    private fun changed(what: String, devices: Array<out AudioDeviceInfo>) {
        if (!watching) return
        val bluetooth = devices.filter { it.type in bluetoothCallDevices }
        if (bluetooth.isEmpty()) return
        log.write("bluetooth $what device=${bluetooth.joinToString(",") { deviceName(it.type) }}")
        refusedBefore = false
        val stillListed = bluetoothListed()
        if (stillListed && listed.value && spokenMode == AudioMode.Handset) inner.route(AudioMode.Handset)
        listed.value = stillListed
    }

    private fun bluetoothListed(): Boolean = callDevices().any { it.type in bluetoothCallDevices }

    private fun callDevices(): List<AudioDeviceInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) audio.availableCommunicationDevices else audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
}
