package app.otto.background

import android.app.Application
import app.otto.obd.DebugLog
import kotlinx.coroutines.flow.MutableStateFlow

class FakeBackgroundApp : Application(), BackgroundHost {
    val work = MutableStateFlow<BackgroundWork?>(BackgroundWork.None)
    val keepsPhoneAwake = MutableStateFlow(false)
    val lines = mutableListOf<String>()
    var hungUp = 0
    var disconnected = 0
    val nearby = mutableListOf<String>()

    override val background = BackgroundControls(
        workOnceKnown = work,
        keepsPhoneAwake = keepsPhoneAwake,
        hangUp = {
            hungUp++
            work.value = work.value?.copy(call = null)
        },
        disconnect = {
            disconnected++
            work.value = work.value?.copy(watching = null)
        },
        adapterNearby = { nearby += it },
        log = DebugLog { topic, message -> lines += "${topic.tag} $message" },
        gate = LinkGate(),
    )
}
