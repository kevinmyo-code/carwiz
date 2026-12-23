package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest

internal class ShownState(private val playing: () -> Boolean) {
    private val step = MutableStateFlow(Step(CallState.PickingUp))
    private val shown = MutableStateFlow(CallState.PickingUp)
    val state: StateFlow<CallState> = shown.asStateFlow()

    fun show(state: CallState) {
        step.value = Step(state)
        shown.value = if (state == CallState.Listening && playing()) CallState.Speaking else state
    }

    suspend fun followVoice(): Nothing = step.collectLatest { step ->
        when (step.state) {
            CallState.Listening -> listenOnceQuiet()
            CallState.Speaking -> thinkInLongGaps()
            else -> shown.value = step.state
        }
    }

    private suspend fun listenOnceQuiet() {
        while (playing()) delay(CHECK_EVERY)
        shown.value = CallState.Listening
    }

    private suspend fun thinkInLongGaps() {
        var quiet = Duration.ZERO
        while (true) {
            delay(CHECK_EVERY)
            quiet = if (playing()) Duration.ZERO else quiet + CHECK_EVERY
            shown.value = if (quiet >= A_BREATH) CallState.Thinking else CallState.Speaking
        }
    }

    private class Step(val state: CallState)

    private companion object {
        val CHECK_EVERY = 50.milliseconds
        val A_BREATH = 500.milliseconds
    }
}
