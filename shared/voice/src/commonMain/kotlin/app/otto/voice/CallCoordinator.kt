package app.otto.voice

import app.otto.voice.demo.NoIntro
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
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
    private val timer: TurnTimer,
    private val textOnly: () -> Boolean = { false },
    intro: IntroBook = NoIntro,
    private val guard: CallGuard? = null,
    private val words: WordsSoFar = WordsSoFar(),
    private val alertAsked: () -> Unit = {},
) {
    private val callState = MutableStateFlow(CallState.PickingUp)
    val state: StateFlow<CallState> = callState.asStateFlow()
    private val accountStop = MutableStateFlow<AccountStop?>(null)
    val stop: StateFlow<AccountStop?> = accountStop.asStateFlow()
    private val lines = Transcript(timer::callTime)
    val transcript: StateFlow<List<TranscriptLine>> = lines.lines
    private val question = SpokenQuestion(lines, timer)
    private val sent = Channel<ModelMessage.FromUser>(Channel.UNLIMITED)
    private val holds = CallInbox()
    private val recovery = TimeoutRecovery(speechOut, timer, ::warmUp)
    private val rewarm = ModelRewarm(answerer, speechOut, timer)
    private var reply: OttoTalk? = null
    private var held: CutReason? = null
    private var playedSoFar: CoroutineContext = EmptyCoroutineContext
    private var settling: Job? = null
    private var onHold = false
    private var greeting: OttoTalk? = null
    private var openingOwed = false
    private var userTalking = false
    private var guesses = SpeculationSlot(answerer)
    private var userPaused = false
    private val notices = AppNotices(answerer, speechOut, timer::stopwatch) { holds.send(TurnEvent.NoticeDue) }
    private val drives = DriveTurnCheck(textOnly) { holds.send(it) }
    private val intro = IntroCall(intro, answerer, timer)
    private val resays = ResayAfterHold(timer, answerer, RESAY_WITHIN) { answer, count, asker, speaking -> replyUntilPaused(answer, count, asker, heard = null, speaking) }

    suspend fun call(ask: CallAsk? = null) {
        var end = CallState.Ended
        try {
            route(ask)
        } catch (limit: DailyLimitReached) {
            sayGoodbye(guard?.goodbye(limit) ?: Goodbye.DailyLimit)
        } catch (hangUp: OttoHangsUp) {
            sayGoodbye(hangUp.goodbye)
        } catch (refused: AccountRefused) {
            timer.callStopped(refused.stop)
            accountStop.value = refused.stop
        } catch (e: Exception) {
            if (e !is CancellationException) end = CallState.Dropped
            throw e
        } finally {
            guard?.ended()
            val checked = runCatching { drives.cutOff(reply) { speechOut.playing } }
            reportUnsaid()
            speechOut.stop()
            speechToText.close()
            cutUnheard()
            callState.value = if (checked.exceptionOrNull().let { it != null && it !is CancellationException }) CallState.Dropped else end
            checked.getOrThrow()
        }
    }

    fun type(text: String) {
        sent.trySend(ModelMessage.UserSaid(text))
    }

    fun inject(words: String) {
        require(words.isNotBlank()) { "an injected turn needs words" }
        holds.send(TurnEvent.Injected(words))
    }

    fun show(photo: Photo) {
        sent.trySend(ModelMessage.UserShowed(photo))
    }

    fun notice(turn: ModelMessage.AppNoticed.BluetoothAllowed) {
        holds.send(TurnEvent.Noticed(turn))
    }

    fun alerted(raised: RaisedAlert, promised: Boolean): Boolean = holds.send(TurnEvent.Alerted(raised, promised))

    fun hold() {
        holds.send(TurnEvent.Held)
    }

    fun resume() {
        holds.send(TurnEvent.Resumed)
    }

    private suspend fun route(ask: CallAsk?) = coroutineScope {
        timer.callStarted()
        if (ask == null) reply = opening() else type(ask.words)
        recovery.warmUp(this)
        val feed = SpeechToTextFeed(speechToText, timer)
        val heard = turns.events(microphone.windows().onEach(feed::heard).onEach { guard?.let { guarded(it) } }) { speechOut.playing }
        val saying = launch { speechToText.heardSoFar.collect { this@coroutineScope.heardSoFar(it) } }
        val following = Job(coroutineContext[Job]).also { playedSoFar = it }
        val background = CoroutineScope(coroutineContext + Job(coroutineContext[Job])).also { answerer.runToolsIn(it) { holds.send(TurnEvent.ToolsBack) } }
        var last: TurnEvent? = null
        heardOrSent(heard).collect { event ->
            holds.handled(event)
            when (event) {
                TurnEvent.BargeIn -> {
                    answerer.interrupted()
                    speechOut.stop()
                    reply?.let { it.tellHeard(it.spokenChars, it.count.heardChars) }
                }
                is TurnEvent.UserStarted -> {
                    turnStarted(event, last)
                    rewarm.turnStarted(this)
                    feed.userStarted(event.preRollWindows)
                }
                is TurnEvent.UserFinished -> {
                    feed.userFinished()
                    turnFinished(feed::finalText)
                }
                is TurnEvent.Injected -> {
                    turnStarted(TurnEvent.UserStarted(via = TurnStartVia.Injected), last)
                    timer.turnEnded(TurnEndReason.Injected, Duration.ZERO)
                    turnFinished { _, _, _ -> event.words }
                }
                TurnEvent.UserPaused -> {
                    userPaused = true
                    feed.userPaused()
                    guessWhilePaused()
                }
                TurnEvent.UserKeptTalking -> stopGuessing(SpeculationLoss.KeptTalking)
                TurnEvent.MicCut -> {
                    stopGuessing()
                    feed.micCut()
                }
                TurnEvent.Held -> {
                    stopGuessing()
                    onHold = true
                    userTalking = false
                    settling?.cancel()
                    held = null
                    question.forget()
                    openingOwed = openingOwed || (reply?.let { it === greeting && !it.cut && it.spokenChars == 0 } ?: false)
                    drives.cutOff(reply) { speechOut.playing }
                    pauseOrCut()
                    speechOut.stop()
                }
                TurnEvent.Resumed -> {
                    onHold = false
                    if (openingOwed) reply = opening() else reply?.takeIf { it.paused }?.let { reply = resays.start(this, it) }
                    openingOwed = false
                    notices.quiet()
                }
                is TurnEvent.Sent -> {
                    stopGuessing()
                    openingOwed = false
                    userTalking = false
                    settling?.cancel()
                    held = null
                    cutOff()
                    reply?.cancel(CutReason.Typed)
                    question.forget()
                    speechOut.stop()
                    timer.typedTurnStarted()
                    lines.userSent(event.turn)
                    reply = answer(TurnAsker.User, { event.turn })
                }
                is TurnEvent.Noticed -> {
                    notices.allowed()
                    noticed()
                }
                is TurnEvent.Alerted -> {
                    notices.alerted(event.raised, event.promised)
                    noticed()
                }
                is TurnEvent.Unsaid -> {
                    notices.unsaid(event.taken, event.failed)
                    noticed()
                }
                TurnEvent.NoticeDue -> noticed()
                TurnEvent.ToolsBack -> {
                    notices.toolsBack()
                    noticed()
                }
            }
            last = event
        }
        saying.cancel()
        following.cancel()
        background.cancel()
    }

    private fun CoroutineScope.guarded(guard: CallGuard) {
        when (val check = guard.heard(activity(), timer.callTime())) {
            LineCheck.CarryOn -> Unit
            LineCheck.AskStillThere -> launch { askStillThere() }
            is LineCheck.HangUp -> throw OttoHangsUp(check.goodbye)
        }
    }

    private fun activity(): LineActivity = when {
        userTalking -> LineActivity.User
        speechOut.playing -> if (reply?.asker == TurnAsker.Drive) LineActivity.Alert else LineActivity.Otto
        reply?.active == true || settling?.isActive == true || held != null -> LineActivity.Answering
        else -> LineActivity.Quiet
    }

    private fun CoroutineScope.turnStarted(event: TurnEvent.UserStarted, last: TurnEvent?) {
        timer.turnStarted(callState.value, event.via, event.quiet, event.fromEchoTail)
        stopGuessing()
        userTalking = true
        userStarted(if (last == TurnEvent.BargeIn) CutReason.BargeIn else CutReason.TurnStart)
    }

    private suspend fun CoroutineScope.turnFinished(finalText: suspend (overOtto: Boolean, soFar: (String) -> Unit, interimSeen: () -> Boolean) -> String) {
        userTalking = false
        userPaused = false
        if (held != null) {
            stopGuessing()
            question.paused(this, {}) { interimSeen, soFar -> finalText(true, soFar, interimSeen) }
            settling = settle(this)
            return
        }
        guess()
        val turnGuesses = guesses
        guesses = SpeculationSlot(answerer)
        question.paused(this, { words -> guessLate(turnGuesses, words) }) { interimSeen, soFar -> finalText(false, soFar, interimSeen) }
        reply = answer(TurnAsker.User, question::whole, question::asked, turnGuesses, acknowledged = true)
    }

    private fun CoroutineScope.guessLate(turnGuesses: SpeculationSlot, words: ModelMessage.UserSaid) {
        if (!userTalking && held == null && !onHold && recovery.warm) turnGuesses.guess(this, words)
    }

    private fun CoroutineScope.guessWhilePaused() {
        if (userPaused && held == null && !onHold) guess()
    }

    private fun CoroutineScope.guess() {
        if (!recovery.warm) return
        question.guess()?.let { guesses.guess(this, it) }
    }

    private fun stopGuessing(loss: SpeculationLoss = SpeculationLoss.Unused) {
        userPaused = false
        guesses.drop(loss)
    }

    private suspend fun CoroutineScope.noticed() {
        val userBusy = userTalking || held != null || question.unasked || settling?.isActive == true || onHold
        val due = notices.due(this, userBusy, reply) ?: return
        timer.appTurnStarted()
        reply = answer(TurnAsker.of(due.turn), { due.turn }).also { talk ->
            if (due is TakenAlerts) {
                drives.watch(due, talk)
                alertAsked()
            }
        }
    }

    private fun reportUnsaid() {
        holds.close().forEach { event ->
            when (event) {
                is TurnEvent.Alerted -> notices.alerted(event.raised, event.promised)
                is TurnEvent.Unsaid -> notices.unsaid(event.taken, event.failed)
                else -> Unit
            }
        }
        notices.ended()
    }

    private fun userStarted(reason: CutReason) {
        val answering = reply?.active == true
        when {
            held != null -> settling?.cancel()
            answering && question.unasked -> cut(reason)
            answering || speechOut.playing -> held = reason
            else -> cut(reason)
        }
        question.resumed(stillUnasked = held != null || answering)
    }

    private fun CoroutineScope.opening(): OttoTalk {
        val count = TalkCount()
        return OttoTalk(launch { open(count) }, count, TurnAsker.User, trimOnCut(timer::greetingCut)).also { greeting = it }
    }

    private fun pauseOrCut() {
        val talk = reply
        if (talk == null || talk.asker == TurnAsker.Drive || !talk.resumable || !(talk.active || seen(talk.count.shownChars, talk.count.heardChars) < talk.count.shownChars)) return cut(CutReason.Hold)
        talk.pause(timer.stopwatch())
        callState.value = CallState.Listening
        talk.tellHeard(talk.spokenChars, talk.count.heardChars)
    }

    private fun cutUnheard() {
        val talk = reply?.takeIf { it.resumable } ?: return
        if (seen(talk.count.shownChars, talk.count.heardChars) < talk.count.text.trimEnd().length) talk.cutAt(CutReason.HangUp, talk.spokenChars, talk.count.heardChars)
    }

    private fun CoroutineScope.heardSoFar(text: String) {
        words.heard(text)
        if (text.isNotBlank()) held?.let(::cutHeld)
        question.saying(text)
        guessWhilePaused()
    }

    private fun settle(scope: CoroutineScope): Job = scope.launch {
        val missing = question.missingWords()
        val reason = held
        if (reason != null && missing != null) {
            held = null
            timer.turnLetGo(missing)
            question.forget()
            if (reason == CutReason.BargeIn) reply?.let(::heardWholeAtEnd)
        } else {
            reason?.let(::cutHeld)
            reply = scope.answer(TurnAsker.User, question::whole, question::asked, acknowledged = true)
        }
    }.also { it.invokeOnCompletion { notices.quiet() } }

    private fun heardWholeAtEnd(talk: OttoTalk) = talk.onEnd { cause ->
        if (cause == null && !talk.count.isFrozen) talk.tellHeard(talk.count.shownChars, talk.count.shownChars)
    }

    private fun cutHeld(reason: CutReason) {
        held = null
        cut(reason)
    }

    private fun cut(reason: CutReason) {
        cutOff()
        reply?.cancel(reason)
        callState.value = CallState.Listening
    }

    private fun cutOff() {
        if (reply?.active == true || speechOut.playing) answerer.interrupted()
    }

    private fun trimOnCut(mark: (reason: CutReason, shownChars: Int, spokenChars: Int) -> Unit): (CutReason, Int, Int, Int) -> Unit {
        val firstLine = lines.nextLine
        return { reason, shownChars, spokenChars, _ ->
            mark(reason, shownChars, spokenChars)
            lines.ottoCut(firstLine, seen(shownChars, spokenChars))
        }
    }

    private fun seen(shownChars: Int, spokenChars: Int): Int = if (textOnly()) shownChars else spokenChars

    private fun heardOrSent(heard: Flow<TurnEvent>): Flow<TurnEvent> = channelFlow {
        val sending = launch { sent.receiveAsFlow().collect { send(TurnEvent.Sent(it)) } }
        val holding = launch { holds.relay(::send) }
        heard.collect { send(it) }
        sending.cancel()
        holding.cancel()
    }

    private suspend fun CoroutineScope.answer(
        asker: TurnAsker,
        turn: suspend () -> ModelMessage.FromUser,
        asking: () -> Unit = {},
        early: SpeculationSlot? = null,
        acknowledged: Boolean = false,
    ): OttoTalk {
        val heard = if (acknowledged) CompletableDeferred<String>() else null
        var answered: ModelMessage.FromUser? = null
        var guessed: Speculation? = null
        val count = TalkCount()
        val tellHeard: (Int, Int) -> Unit = { spoken, heard -> answered?.let { answerer.heard(it, seen(count.shownChars, spoken), seen(count.shownChars, heard)) } }
        val answering = recovery.answerOnceWarm(this, asker, turn) { asked ->
            asking()
            answered = asked
            (asked as? ModelMessage.UserSaid)?.let { heard?.complete(it.text) }
            guessed = early?.take()
            answerer.answer(asked, guessed)
        }
        val trim = trimOnCut(timer::replyCut)
        val onCut: (CutReason, Int, Int, Int) -> Unit = { reason, shownChars, spokenChars, heardChars ->
            trim(reason, shownChars, spokenChars, heardChars)
            tellHeard(spokenChars, heardChars)
        }
        var speaking: Job? = null
        val replying = launch {
            val shown = lines.ottoSaying(answering).onEach { reply ->
                count.shown(reply)
                if (count.isFrozen) tellHeard(count.spokenChars, count.heardChars)
            }
            replyUntilPaused(shown, count, asker, heard) { voice ->
                speaking = voice
                if (count.isFrozen) voice.cancel()
            }
        }
        launch(playedSoFar) { count.followHeard(replying, { speechOut.playing }, { seen(count.shownChars, count.heardChars) }) { heard -> answered?.let { answerer.played(it, heard) } } }
        if (early != null) {
            replying.invokeOnCompletion {
                early.drop()
                guessed?.discard(SpeculationLoss.Unused)
            }
        }
        replying.invokeOnCompletion { notices.quiet() }
        return OttoTalk(replying, count, asker, onCut, canResume = !onHold, silence = { speaking?.cancel() }, tellHeard = tellHeard)
    }

    private suspend fun open(count: TalkCount) {
        speechOut.ring()
        recovery.skipOpeningWhenVendorFails {
            val introducing = intro.due()
            val greeting = answerer.opening().let { if (introducing) speechOut.introduction(it) else speechOut.greeting(it) }
            lateinit var pickupHeard: TimeMark
            speechOut.say(greeting.pickup, count::spoken) { heardIn ->
                pickupHeard = timer.stopwatch() + heardIn
                lines.ottoSaid(greeting.pickup.words)
                count.shown(ReplyText(greeting.pickup.words, Tone.Advisor))
                timer.pickupHanded(heardIn)
                callState.value = CallState.Speaking
            }
            if (introducing) intro.heard(greeting.pickup, from = pickupHeard)
            greeting.followUp?.let { sayFollowUp(it, pickupHeard + FOLLOW_UP_WINDOW, count) }
        }
        callState.value = CallState.Listening
    }

    private suspend fun sayFollowUp(line: OttoLine.Spoken, readyBy: TimeMark, count: TalkCount) = coroutineScope {
        var ready = false
        var asked = false
        val ask = {
            if (!asked) answerer.said(line.words)
            asked = true
        }
        val saying = launch {
            speechOut.say(line, { sentence -> count.spoken(sentence).also { ask() } }) {
                ready = true
                lines.ottoSaid(line.words)
                count.shown(ReplyText(line.words, line.tone))
                if (textOnly()) ask()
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

    private suspend fun askStillThere() {
        val line = speechOut.stillThere()
        lines.ottoSaid(line.words)
        answerer.said(line.words)
        timer.askedStillThere()
        speechOut.say(line) {}
    }

    private suspend fun sayGoodbye(goodbye: Goodbye) {
        val said = speechOut.goodbye(goodbye)
        lines.ottoSaid(said.joinToString(" ") { it.words })
        callState.value = CallState.Speaking
        said.forEach { speechOut.say(it) {} }
        timer.saidGoodbye(goodbye)
        speechOut.finishPlaying()
    }

    private suspend fun warmUp() {
        coroutineScope {
            launch { speechToText.warmUp() }
            launch { speechOut.warmUp() }
            launch { answerer.warmUp() }
        }
    }

    private suspend fun replyUntilPaused(answer: Flow<ReplyText>, count: TalkCount, asker: TurnAsker, heard: Deferred<String>?, speaking: (Job) -> Unit) {
        callState.value = CallState.Thinking
        recovery.apologiseWhenVendorFails(asker, answerer::interrupted) {
            coroutineScope {
                val words = Channel<ReplyText>(Channel.UNLIMITED)
                speaking(launch { speechOut.speak(words.receiveAsFlow(), count::spoken, count.guard, asker, heard) { callState.value = CallState.Speaking } })
                try {
                    answer.collect { words.send(it) }
                } finally {
                    words.close()
                }
            }
        }
        callState.value = CallState.Listening
    }

    companion object {
        val FOLLOW_UP_WINDOW = 2_500.milliseconds
        val RESAY_WITHIN = 2.minutes
    }
}
