package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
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
    private val lines = Transcript(timer::callTime)
    val transcript: StateFlow<List<TranscriptLine>> = lines.lines
    private val question = SpokenQuestion(lines)
    private val sent = Channel<ModelMessage.FromUser>(Channel.UNLIMITED)
    private val recovery = TimeoutRecovery(speechOut, timer, ::warmUp)

    suspend fun call() {
        var end = CallState.Ended
        try {
            route()
        } catch (limit: DailyLimitReached) {
            sayLimitReached()
        } catch (e: Exception) {
            if (e !is CancellationException) end = CallState.Dropped
            throw e
        } finally {
            speechOut.stop()
            speechToText.close()
            callState.value = end
        }
    }

    fun type(text: String) {
        sent.trySend(ModelMessage.UserSaid(text))
    }

    fun show(photo: Photo) {
        sent.trySend(ModelMessage.UserShowed(photo))
    }

    private suspend fun route() = coroutineScope {
        timer.callStarted()
        var reply: Job? = launch { open() }
        recovery.warmUp(this)
        val feed = SpeechToTextFeed(speechToText, timer)
        val heard = turns.events(microphone.windows().onEach(feed::heard)) { speechOut.playing }
        val saying = launch { speechToText.heardSoFar.collect(question::saying) }
        heardOrSent(heard).collect { event ->
            when (event) {
                TurnEvent.BargeIn -> {
                    answerer.interrupted()
                    speechOut.stop()
                }
                TurnEvent.UserStarted -> {
                    cutOff(reply)
                    question.resumed(stillUnasked = reply?.isActive == true)
                    reply?.cancel()
                    feed.userStarted()
                    callState.value = CallState.Listening
                }
                is TurnEvent.UserFinished -> {
                    feed.userFinished()
                    val guess = question.guess()
                    question.paused(this, feed::finalText)
                    reply = answer(question::whole, question::asked, guess)
                }
                is TurnEvent.Sent -> {
                    cutOff(reply)
                    reply?.cancel()
                    question.forget()
                    speechOut.stop()
                    timer.typedTurnStarted()
                    lines.userSent(event.turn)
                    reply = answer({ event.turn })
                }
            }
        }
        saying.cancel()
    }

    private fun cutOff(reply: Job?) {
        if (reply?.isActive == true || speechOut.playing) answerer.interrupted()
    }

    private fun heardOrSent(heard: Flow<TurnEvent>): Flow<TurnEvent> = channelFlow {
        val sending = launch { sent.receiveAsFlow().collect { send(TurnEvent.Sent(it)) } }
        heard.collect { send(it) }
        sending.cancel()
    }

    private suspend fun CoroutineScope.answer(
        turn: suspend () -> ModelMessage.FromUser,
        asking: () -> Unit = {},
        guess: ModelMessage.UserSaid? = null,
    ): Job {
        val early = guess?.takeIf { recovery.warm }?.let { answerer.speculate(this, it) }
        val answering = recovery.answerOnceWarm(this, turn) { asked ->
            asking()
            answerer.answer(asked, early)
        }
        val replying = launch { reply(lines.ottoSaying(answering)) }
        if (early != null) replying.invokeOnCompletion { early.drop() }
        return replying
    }

    private suspend fun open() {
        speechOut.ring()
        recovery.skipOpeningWhenVendorFails {
            val opening = answerer.opening()
            val greeting = speechOut.greeting(opening)
            speechOut.say(greeting) { heardIn ->
                lines.ottoSaid(greeting.words)
                timer.pickupHanded(heardIn)
                callState.value = CallState.Speaking
            }
            if (opening is Opening.OttoAsks) {
                speechOut.say(OttoLine.Spoken(opening.question)) {
                    lines.ottoSaid(opening.question)
                    answerer.asked(opening.question)
                }
            }
        }
        callState.value = CallState.Listening
    }

    private suspend fun sayLimitReached() {
        val line = speechOut.limitReached()
        lines.ottoSaid(line.words)
        callState.value = CallState.Speaking
        speechOut.say(line) {}
        speechOut.finishPlaying()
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
        recovery.apologiseWhenVendorFails(answerer::interrupted) { speechOut.speak(answer) { callState.value = CallState.Speaking } }
        callState.value = CallState.Listening
    }
}
