package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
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
        val opening = TalkCount()
        var reply: OttoTalk? = OttoTalk(launch { open(opening) }, opening, timer::greetingCut)
        recovery.warmUp(this)
        val feed = SpeechToTextFeed(speechToText, timer)
        val heard = turns.events(microphone.windows().onEach(feed::heard)) { speechOut.playing }
        val saying = launch { speechToText.heardSoFar.collect(question::saying) }
        var last: TurnEvent? = null
        heardOrSent(heard).collect { event ->
            when (event) {
                TurnEvent.BargeIn -> {
                    answerer.interrupted()
                    speechOut.stop()
                }
                TurnEvent.UserStarted -> {
                    timer.turnStarted(callState.value)
                    cutOff(reply)
                    question.resumed(stillUnasked = reply?.active == true)
                    reply?.cancel(if (last == TurnEvent.BargeIn) CutReason.BargeIn else CutReason.TurnStart)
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
                    reply?.cancel(CutReason.Typed)
                    question.forget()
                    speechOut.stop()
                    timer.typedTurnStarted()
                    lines.userSent(event.turn)
                    reply = answer({ event.turn })
                }
            }
            last = event
        }
        saying.cancel()
    }

    private fun cutOff(reply: OttoTalk?) {
        if (reply?.active == true || speechOut.playing) answerer.interrupted()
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
    ): OttoTalk {
        val early = guess?.takeIf { recovery.warm }?.let { answerer.speculate(this, it) }
        val answering = recovery.answerOnceWarm(this, turn) { asked ->
            asking()
            answerer.answer(asked, early)
        }
        val count = TalkCount()
        val replying = launch { reply(lines.ottoSaying(answering).onEach(count::shown), count) }
        if (early != null) replying.invokeOnCompletion { early.drop() }
        return OttoTalk(replying, count, timer::replyCut)
    }

    private suspend fun open(count: TalkCount) {
        speechOut.ring()
        recovery.skipOpeningWhenVendorFails {
            val opening = answerer.opening()
            val greeting = speechOut.greeting(opening)
            lateinit var pickupHeard: TimeMark
            speechOut.say(greeting.pickup, count::spoken) { heardIn ->
                pickupHeard = timer.stopwatch() + heardIn
                lines.ottoSaid(greeting.pickup.words)
                count.shown(greeting.pickup.words)
                timer.pickupHanded(heardIn)
                callState.value = CallState.Speaking
            }
            greeting.followUp?.let { sayFollowUp(it, pickupHeard + FOLLOW_UP_WINDOW, count) }
        }
        callState.value = CallState.Listening
    }

    private suspend fun sayFollowUp(line: OttoLine.Spoken, readyBy: TimeMark, count: TalkCount) = coroutineScope {
        var ready = false
        val saying = launch {
            speechOut.say(line, count::spoken) {
                ready = true
                lines.ottoSaid(line.words)
                count.shown(line.words)
                answerer.asked(line.words)
            }
        }
        val window = launch {
            delay(-readyBy.elapsedNow())
            if (!ready) {
                saying.cancel()
                timer.followUpMissed(FOLLOW_UP_WINDOW)
            }
        }
        saying.join()
        window.cancel()
    }

    private suspend fun sayLimitReached() {
        val line = speechOut.limitReached()
        lines.ottoSaid(line.words)
        callState.value = CallState.Speaking
        speechOut.say(line) {}
        timer.apologyPlayed(ApologyReason.DailyLimit)
        speechOut.finishPlaying()
    }

    private suspend fun warmUp() {
        coroutineScope {
            launch { speechToText.warmUp() }
            launch { speechOut.warmUp() }
            launch { answerer.warmUp(memory.recall()) }
        }
    }

    private suspend fun reply(answer: Flow<String>, count: TalkCount) {
        callState.value = CallState.Thinking
        recovery.apologiseWhenVendorFails(answerer::interrupted) { speechOut.speak(answer, count::spoken) { callState.value = CallState.Speaking } }
        callState.value = CallState.Listening
    }

    companion object {
        val FOLLOW_UP_WINDOW = 2_500.milliseconds
    }
}
