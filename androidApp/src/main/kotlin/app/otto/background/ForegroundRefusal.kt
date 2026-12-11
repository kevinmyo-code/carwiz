package app.otto.background

import app.otto.obd.DebugLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ForegroundRefusal(private val log: DebugLog) {
    private val notice = MutableStateFlow(false)

    val raised: StateFlow<Boolean> = notice.asStateFlow()

    fun tryTwice(work: BackgroundWork, what: String, start: () -> Unit): Boolean {
        repeat(TRIES) { tried ->
            try {
                start()
                notice.value = false
                return true
            } catch (e: RuntimeException) {
                if (e !is IllegalStateException && e !is SecurityException) throw e
                log.write(work, "$what refused on try ${tried + 1}: $e")
            }
        }
        notice.value = true
        return false
    }

    fun clear() {
        notice.value = false
    }

    private companion object {
        const val TRIES = 2
    }
}
