package app.otto.ios

import app.otto.voice.VoiceLog
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionPortBuiltInReceiver
import platform.AVFAudio.AVAudioSessionPortDescription
import platform.AVFAudio.AVAudioSessionRouteChangeNotification
import platform.AVFAudio.currentRoute
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIDevice
import platform.darwin.NSObjectProtocol
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

internal class ScreenAtEar(private val log: VoiceLog) {
    private var routeChanges: NSObjectProtocol? = null

    fun start() = dispatch_async(dispatch_get_main_queue()) {
        if (routeChanges == null) {
            routeChanges = NSNotificationCenter.defaultCenter.addObserverForName(AVAudioSessionRouteChangeNotification, AVAudioSession.sharedInstance(), NSOperationQueue.mainQueue) { _ -> look() }
        }
        look()
    }

    fun stop() = dispatch_async(dispatch_get_main_queue()) {
        routeChanges?.let(NSNotificationCenter.defaultCenter::removeObserver)
        routeChanges = null
        goDarkAtTheEar(false)
    }

    private fun look() {
        if (routeChanges != null) goDarkAtTheEar(onTheEarpiece())
    }

    private fun goDarkAtTheEar(on: Boolean) {
        val device = UIDevice.currentDevice
        if (device.proximityMonitoringEnabled == on) return
        device.proximityMonitoringEnabled = on
        log.write("screen goes dark at the ear=${device.proximityMonitoringEnabled}")
    }

    private fun onTheEarpiece(): Boolean =
        AVAudioSession.sharedInstance().currentRoute.outputs.any { (it as? AVAudioSessionPortDescription)?.portType == AVAudioSessionPortBuiltInReceiver }
}
