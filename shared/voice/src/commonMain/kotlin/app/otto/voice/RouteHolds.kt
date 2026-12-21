package app.otto.voice

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RouteHolds(private val log: VoiceLog) {
    private val holding = MutableStateFlow<CallHold>(CallHold.Released)
    val holds: StateFlow<CallHold> = holding.asStateFlow()
    private var spokenMode: AudioMode? = null

    val heldMode: AudioMode? get() = spokenMode.takeIf { holding.value is CallHold.Held }

    fun routed(mode: AudioMode) {
        if (!mode.spoken) return unrouted()
        spokenMode = mode
        if (holding.value == CallHold.Released) return
        log.write("call audio is back on mode=${mode.name}, the hold ends")
        holding.value = CallHold.Released
    }

    fun unrouted() {
        spokenMode = null
    }

    fun lost(cause: HoldCause): Boolean {
        if (spokenMode == null) return false
        holding.value = CallHold.Held(cause)
        return true
    }
}
