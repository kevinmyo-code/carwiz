package app.otto.ios

import app.otto.voice.VoiceLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionPortBluetoothHFP
import platform.AVFAudio.AVAudioSessionPortBluetoothLE
import platform.AVFAudio.AVAudioSessionPortCarAudio
import platform.AVFAudio.AVAudioSessionPortDescription
import platform.AVFAudio.AVAudioSessionRouteChangeNotification
import platform.AVFAudio.availableInputs
import platform.Foundation.NSNotificationCenter
import platform.darwin.NSObjectProtocol

private val callDevices = setOf(AVAudioSessionPortBluetoothHFP, AVAudioSessionPortBluetoothLE, AVAudioSessionPortCarAudio)

internal class AvBluetoothWatch(private val log: VoiceLog) {
    private val listed = MutableStateFlow(callDeviceListed())
    val connected: StateFlow<Boolean> = listed.asStateFlow()
    private var routeChanges: NSObjectProtocol? = null

    fun start() {
        look()
        if (routeChanges != null) return
        routeChanges = NSNotificationCenter.defaultCenter.addObserverForName(AVAudioSessionRouteChangeNotification, AVAudioSession.sharedInstance(), null) { _ -> look() }
    }

    fun stop() {
        routeChanges?.let(NSNotificationCenter.defaultCenter::removeObserver)
        routeChanges = null
    }

    private fun look() {
        val now = callDeviceListed()
        if (listed.value == now) return
        log.write("bluetooth connected=$now")
        listed.value = now
    }

    private fun callDeviceListed(): Boolean =
        AVAudioSession.sharedInstance().availableInputs.orEmpty().any { (it as? AVAudioSessionPortDescription)?.portType in callDevices }
}
