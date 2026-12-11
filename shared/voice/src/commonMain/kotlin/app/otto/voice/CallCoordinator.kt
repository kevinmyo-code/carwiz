package app.otto.voice

import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class CallCoordinator(
    private val microphone: Microphone,
    private val turns: TurnDetection,
    private val speechToText: SpeechToText,
    private val answerer: Answerer,
    private val speechOut: SpeechOut,
    private val memory: Memory,
    private val timer: TurnTimer,
) {
    private val callState = MutableStateFlow(CallState.PickingUp)
    val state: StateFlow<CallState> = callState.asStateFlow()

    suspend fun call() {
        try {
            route()
        } finally {
            speechOut.stop()
            callState.value = CallState.Ended
        }
    }

    private suspend fun route() = coroutineScope {
        timer.callStarted()
        speechOut.pickUp()
        var warmedUp = async { warmedUp() }
        callState.value = CallState.Listening
        val feed = SpeechToTextFeed(speechToText)
        var reply: Job? = null
        turns.events(microphone.windows().onEach(feed::heard)) { speechOut.playing }.collect { event ->
            when (event) {
                TurnEvent.BargeIn -> speechOut.stop()
                TurnEvent.UserStarted -> {
                    reply?.cancel()
                    feed.userStarted()
                    callState.value = CallState.Listening
                }
                is TurnEvent.UserFinished -> {
                    feed.userFinished()
                    if (warmedUp.isCompleted && !warmedUp.await()) warmedUp = async { warmedUp() }
                    val thisTurnsWarmUp = warmedUp
                    reply = launch { reply(thisTurnsWarmUp) }
                }
            }
        }
    }

    private suspend fun warmedUp(): Boolean = try {
        timer.within(VendorWait.WarmUp) { warmUp() }
        true
    } catch (timeout: VendorTimeout) {
        speechOut.apologise()
        false
    }

    private suspend fun warmUp() {
        coroutineScope {
            launch { speechToText.warmUp() }
            launch { speechOut.warmUp() }
            launch { answerer.warmUp(memory.recall()) }
        }
    }

    private suspend fun reply(warmedUp: Deferred<Boolean>) {
        callState.value = CallState.Thinking
        try {
            speechOut.speak(answer(warmedUp)) { callState.value = CallState.Speaking }
        } catch (timeout: VendorTimeout) {
            speechOut.apologise()
        }
        callState.value = CallState.Listening
    }

    private fun answer(warmedUp: Deferred<Boolean>): Flow<String> = flow {
        if (warmedUp.await()) emitAll(answerer.answer(speechToText.finishTurn()))
    }
}
