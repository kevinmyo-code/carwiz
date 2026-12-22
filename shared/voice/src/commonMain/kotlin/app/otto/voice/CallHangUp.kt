package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

internal class AskedToHangUp : Exception("the user asked for the call to end")

class CallHangUp {
    private val asked = MutableStateFlow(false)
    private val hung = MutableStateFlow(false)
    val hungUp: StateFlow<Boolean> = hung.asStateFlow()

    fun ask() {
        asked.value = true
    }

    fun callOff() {
        asked.value = false
    }

    internal fun done() {
        hung.value = true
    }

    internal suspend fun watch(lineIsQuiet: () -> Boolean): Nothing {
        while (true) {
            asked.first { it }
            if (goodbyePlayed(lineIsQuiet)) throw AskedToHangUp()
        }
    }

    private suspend fun goodbyePlayed(lineIsQuiet: () -> Boolean): Boolean {
        var quiet = Duration.ZERO
        while (asked.value) {
            delay(CHECK_EVERY)
            quiet = if (lineIsQuiet()) quiet + CHECK_EVERY else Duration.ZERO
            if (asked.value && quiet >= QUIET_AFTER_GOODBYE) return true
        }
        return false
    }

    private companion object {
        val CHECK_EVERY = AudioWindow.MS.milliseconds
        val QUIET_AFTER_GOODBYE = 600.milliseconds
    }
}
