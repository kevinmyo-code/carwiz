package app.otto.voice

import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    private val recovery = TimeoutRecovery(speechOut, timer, ::warmUp)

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
        recovery.warmUp(this)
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
                    val answer = recovery.answerOnceWarm(this) { answerer.answer(speechToText.finishTurn()) }
                    reply = launch { reply(answer) }
                }
            }
        }
    }

    private suspend fun warmUp() {
        coroutineScope {
            launch { speechToText.warmUp() }
            launch { speechOut.warmUp() }
            launch { answerer.warmUp(memory.recall()) }
        }
    }

    private suspend fun reply(answer: Flow<String>) {
        callState.value = CallState.Thinking
        recovery.apologiseOnTimeout { speechOut.speak(answer) { callState.value = CallState.Speaking } }
        callState.value = CallState.Listening
    }
}
