package app.otto.background

import android.app.Application
import app.otto.obd.DebugLog
import kotlinx.coroutines.flow.MutableStateFlow

class FakeBackgroundApp : Application(), BackgroundHost {
    val work = MutableStateFlow(BackgroundWork.None)
    val lines = mutableListOf<String>()
    var hungUp = 0
    var disconnected = 0

    override val background = BackgroundControls(
        work = work,
        hangUp = {
            hungUp++
            work.value = work.value.copy(call = null)
        },
        disconnect = {
            disconnected++
            work.value = work.value.copy(watching = null)
        },
        log = DebugLog { topic, message -> lines += "${topic.tag} $message" },
        gate = LinkGate(),
    )
}
