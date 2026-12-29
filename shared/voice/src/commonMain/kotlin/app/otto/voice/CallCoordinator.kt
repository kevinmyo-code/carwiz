package app.otto.voice

import app.otto.voice.demo.NoBuildFactsBook
import app.otto.voice.demo.NoIntro
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    builds: BuildFactsBook = NoBuildFactsBook,
    private val hangUp: CallHangUp = CallHangUp(),
    private val accounts: AccountWatch = AccountWatch {},
) {
    private val shown = ShownState { speechOut.playing }
    val state: StateFlow<CallState> = shown.state
    private val accountStop = MutableStateFlow<AccountStop?>(null)
    val stop: StateFlow<AccountStop?> = accountStop.asStateFlow()
    private val brokenBy = MutableStateFlow<CallBreak?>(null)
    val broken: StateFlow<CallBreak?> = brokenBy.asStateFlow()
    private val lines = Transcript(timer::callTime)
    val transcript: StateFlow<List<TranscriptLine>> = lines.lines
    private val question = SpokenQuestion(lines, timer, words)
    private val sent = Channel<ModelMessage.FromUser>(Channel.UNLIMITED)
    private val holds = CallInbox()
    private val recovery = TimeoutRecovery(speechOut, timer, ::warmUp)
    private val primer = ModelPrimer(answerer, timer)
    private val rewarm = ModelRewarm(answerer, speechOut, timer)
    private var reply: OttoTalk? = null
    private var turn: UserTurn = UserTurn.Quiet
    private var hold: LineHold = LineHold.Live
    private var greeting: OttoTalk? = null
    private var guesses = SpeculationSlot(answerer)
    private val notices = AppNotices(answerer, speechOut, timer::stopwatch) { holds.send(TurnEvent.NoticeDue) }
    private val replies = OttoReplies(answerer, speechOut, lines, timer, recovery, notices, textOnly, { hold == LineHold.Live || question.due }, shown::show)
    private val stops = ReplyStops(speechOut, answerer, timer, replies::seen, shown::show)
    private val drives = DriveTurnCheck(textOnly) { holds.send(it) }
    private val said = CallLines(speechOut, answerer, lines, timer, recovery, IntroCall(intro, answerer, timer), BuildFactsCall(builds, timer), textOnly, shown::show)
    private val resays = ResayAfterHold(timer, answerer, RESAY_WITHIN) { answer, count, asker, speaking -> replies.replyUntilPaused(answer, count, asker, heard = null, speaking = speaking) }

    suspend fun call(ask: CallAsk? = null) {
        var end = CallState.Ended
        try {
            route(ask)
        } catch (limit: DailyLimitReached) {
            said.sayGoodbye(guard?.goodbye(limit) ?: Goodbye.DailyLimit)
        } catch (hangUp: OttoHangsUp) {
            if (!recovery.warm) brokenBy.value = CallBreak.NeverConnected
            said.sayGoodbye(hangUp.goodbye)
        } catch (_: AskedToHangUp) {
            hangUp.done()
        } catch (refused: AccountRefused) {
            timer.callStopped(refused.stop)
            accountStop.value = refused.stop
            accounts.stopped(refused.stop)
            said.sayGoodbye(Goodbye.CannotTalk)
        } catch (e: Exception) {
            if (e !is CancellationException) {
                end = CallState.Dropped
                brokenBy.value = CallBreak.BrokeOff
            }
            throw e
        } finally {
            guard?.ended()
            val checked = runCatching { drives.cutOff(reply) { speechOut.playing } }
            notices.ended(unhandled = holds.close())
            speechOut.stop()
            speechToText.close()
            stops.cutUnheard(reply)
            shown.show(if (checked.exceptionOrNull().let { it != null && it !is CancellationException }) CallState.Dropped else end)
            checked.getOrThrow()
        }
    }

    fun type(text: String) {
        sent.trySend(ModelMessage.UserSaid(TypedMessage.capped(text)))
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

    fun carMoved() {
        holds.send(TurnEvent.CarMoved)
    }

    fun alerted(raised: RaisedAlert, promised: Boolean): Boolean = holds.send(TurnEvent.Alerted(raised, promised))

    fun hold() {
        holds.send(TurnEvent.Held)
    }

    fun resume() {
        holds.send(TurnEvent.Resumed)
    }

    private suspend fun route(ask: CallAsk?) = try {
        coroutineScope { converse(ask) }
    } finally {
        endTurn()
        setVolume()
    }

    private suspend fun CoroutineScope.converse(ask: CallAsk?) {
        timer.callStarted()
        val background = CoroutineScope(coroutineContext + Job(coroutineContext[Job]))
        if (ask == null) reply = opening(background) else type(ask.words)
        val warmed = recovery.warmUp(this)
        val feed = SpeechToTextFeed(speechToText, timer)
        val heard = turns.events(microphone.windows().onEach(feed::heard)) { speechOut.playing }
        val guarding = launch { guard?.watch(timer::callTime, ::activity, said::askStillThere) }
        val leaving = launch { hangUp.watch { !userBusy() && activity().mayLeave } }
        val saying = launch { speechToText.heardSoFar.collect { this@converse.heardSoFar(it) } }
        val showing = launch { shown.followVoice() }
        val following = Job(coroutineContext[Job]).also { replies.playedSoFar = it }
        answerer.runToolsIn(background) { holds.send(TurnEvent.ToolsBack) }
        if (ask == null) background.launch { primer.primeOnceWarm(warmed) }
        var last: TurnEvent? = null
        holds.merged(heard, sent.receiveAsFlow().onEach { while (answerDue()) delay(DUE_CHECK) }).collect { event ->
            holds.handled(event)
            when (event) {
                TurnEvent.BargeIn -> stops.stop(reply)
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
                    (turn as? UserTurn.Talking)?.let { turn = it.copy(paused = true) }
                    feed.userPaused(ottoTalks = speechOut.playing)
                    guessWhilePaused()
                }
                TurnEvent.UserKeptTalking -> {
                    stopGuessing(SpeculationLoss.KeptTalking)
                    feed.userKeptTalking()
                }
                TurnEvent.MicCut -> {
                    stopGuessing()
                    feed.micCut()
                }
                TurnEvent.Held -> {
                    stopGuessing()
                    hold = LineHold.OnHold(openingOwed = openingOwed() || greetingUnsaid())
                    if (!answerDue()) {
                        endTurn()
                        question.forget()
                    }
                    drives.cutOff(reply) { speechOut.playing }
                    stops.pauseOrCut(reply)
                    speechOut.stop()
                }
                TurnEvent.Resumed -> {
                    val owed = openingOwed()
                    hold = LineHold.Live
                    if (owed) reply = opening(background) else talkOn(this)
                    notices.quiet()
                }
                is TurnEvent.Sent -> {
                    stopGuessing()
                    if (hold is LineHold.OnHold) hold = LineHold.OnHold(openingOwed = false)
                    endTurn()
                    stops.typedOver(reply)
                    question.forget()
                    speechOut.stop()
                    timer.typedTurnStarted()
                    lines.userSent(event.turn)
                    reply = replies.answer(this, TurnAsker.User, { event.turn })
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
                TurnEvent.CarMoved -> {
                    notices.carMoved()
                    noticed()
                }
                TurnEvent.ToolsBack -> {
                    notices.toolsBack()
                    noticed()
                }
            }
            last = event
            setVolume()
        }
        guarding.cancel()
        leaving.cancel()
        saying.cancel()
        showing.cancel()
        following.cancel()
        background.cancel()
    }

    private fun activity(): LineActivity = when {
        turn is UserTurn.Talking -> LineActivity.User
        speechOut.playing -> if (reply?.asker == TurnAsker.Drive) LineActivity.Alert else LineActivity.Otto
        reply?.active == true || turn is UserTurn.Settling -> LineActivity.Answering
        answerer.lookingUp -> LineActivity.LookingUp
        else -> LineActivity.Quiet
    }

    private fun userBusy(): Boolean = turn != UserTurn.Quiet || question.unasked || hold is LineHold.OnHold

    private fun answerDue(): Boolean = question.due && (reply?.active == true || turn is UserTurn.Settling)

    private fun openingOwed(): Boolean = (hold as? LineHold.OnHold)?.openingOwed == true

    private fun greetingUnsaid(): Boolean = reply?.let { it === greeting && !it.cut && it.spokenChars == 0 } ?: false

    private fun endTurn() {
        (turn as? UserTurn.Settling)?.job?.cancel()
        letOttoGo()
        turn = UserTurn.Quiet
    }

    private fun letOttoGo() {
        timer.bargeInOver()
        turn = turn.notOverOtto()
    }

    private fun CoroutineScope.turnStarted(event: TurnEvent.UserStarted, last: TurnEvent?) {
        val startedIn = if (last == TurnEvent.BargeIn) CallState.Speaking else state.value
        val nod = NodMeaning.of(reply)
        val whileHeTalks = event.via == TurnStartVia.Gate && speechOut.playing
        if (whileHeTalks && nod == NodMeaning.Answers) stops.stop(reply)
        timer.turnStarted(startedIn, event.via, event.quiet, event.fromEchoTail)
        stopGuessing()
        userStarted(OverOtto(if (whileHeTalks || last == TurnEvent.BargeIn) CutReason.BargeIn else CutReason.TurnStart, nod))
    }

    private suspend fun CoroutineScope.turnFinished(finalText: suspend (overOtto: Boolean, soFar: (String) -> Unit, interimSeen: () -> Boolean) -> String) {
        val overOtto = turn.overOtto ?: OverOtto(CutReason.TurnStart, NodMeaning.of(reply)).takeIf { stops.talking(reply) }
        turn = UserTurn.Quiet
        if (overOtto != null) {
            stopGuessing()
            question.paused(this, { heardOverOtto() }) { interimSeen, soFar -> finalText(true, soFar, interimSeen) }
            turn = UserTurn.Settling(overOtto, settle(this))
            return
        }
        guess()
        val turnGuesses = guesses
        guesses = SpeculationSlot(answerer)
        question.paused(this, { words -> guessLate(turnGuesses, words) }) { interimSeen, soFar -> finalText(false, soFar, interimSeen) }
        reply = replies.answer(this, TurnAsker.User, question::whole, question::asked, turnGuesses, acknowledged = true)
        holdAnswer()
    }

    private fun CoroutineScope.guessLate(turnGuesses: SpeculationSlot, words: ModelMessage.UserSaid) {
        if (turn !is UserTurn.Talking && turn.overOtto == null && hold == LineHold.Live && recovery.warm) turnGuesses.guess(this, words)
    }

    private fun CoroutineScope.guessWhilePaused() {
        val pausedClear = (turn as? UserTurn.Talking)?.let { it.paused && it.overOtto == null } == true
        if (pausedClear && hold == LineHold.Live) guess()
    }

    private fun CoroutineScope.guess() {
        if (!recovery.warm) return
        question.guess()?.let { guesses.guess(this, it) }
    }

    private fun stopGuessing(loss: SpeculationLoss = SpeculationLoss.Unused) {
        (turn as? UserTurn.Talking)?.let { turn = it.copy(paused = false) }
        guesses.drop(loss)
    }

    private suspend fun CoroutineScope.noticed() {
        val due = notices.due(this, userBusy(), reply) ?: return
        timer.appTurnStarted()
        reply = replies.answer(this, TurnAsker.of(due.turn), { due.turn }).also { talk ->
            if (due is TakenAlerts) {
                drives.watch(due, talk)
                alertAsked()
            }
        }
    }

    private fun userStarted(over: OverOtto) {
        val answering = reply?.active == true
        val settling = turn as? UserTurn.Settling
        settling?.job?.cancel()
        val overOtto = turn.overOtto?.copy(nod = over.nod) ?: when {
            answering && question.unasked -> {
                stops.talkedOver(reply, over.reason)
                null
            }
            answering || speechOut.playing || reply?.paused == true -> over
            else -> {
                stops.cut(reply, over.reason)
                null
            }
        }
        if (overOtto == null) timer.bargeInOver() else stops.holdSilent(reply)
        turn = UserTurn.Talking(paused = false, overOtto = overOtto)
        question.resumed(stillUnasked = overOtto != null || answering || settling != null)
    }

    private fun CoroutineScope.opening(background: CoroutineScope): OttoTalk {
        val count = TalkCount()
        return OttoTalk(launch { said.open(count, background) }, count, TurnAsker.User, replies.trimOnCut(timer::greetingCut)).also { greeting = it }
    }

    private fun CoroutineScope.heardSoFar(text: String) {
        words.heard(text)
        question.saying(text)
        if (text.isNotBlank()) heardOverOtto()
        guessWhilePaused()
    }

    private fun heardOverOtto() {
        turn.overOtto?.let { if (it.nod == NodMeaning.Answers || !question.mayBecomeNod) cutHeld(it.reason) }
        setVolume()
    }

    private fun setVolume() = speechOut.lower(turn.overOtto != null && !(turn.paused && question.isNod))

    private fun settle(scope: CoroutineScope): Job = scope.launch {
        val missing = question.missingWords()
        reply?.letGo()
        val over = turn.overOtto
        val nod = over?.nod?.takeIf { missing == null && question.isNod }
        when {
            over != null && missing != null -> {
                timer.turnLetGo(missing)
                question.forget()
                talkOn(scope)
            }
            nod == NodMeaning.GoesBy || nod == NodMeaning.WaitsForTheEnd && hold != LineHold.Live -> {
                timer.nodWentBy()
                val nodded = question.wentBy()
                talkOn(scope)
                if (hold == LineHold.Live && reply?.hasAsked == true) {
                    letOttoGo()
                    answerNod(scope, TIME_TO_ANSWER, { nodded })
                }
            }
            nod == NodMeaning.WaitsForTheEnd && reply?.paused == false -> answerNod(scope, Duration.ZERO, question::whole, question::asked)
            else -> {
                over?.let { cutHeld(it.reason) }
                reply = replies.answer(scope, TurnAsker.User, question::whole, question::asked, acknowledged = true)
                holdAnswer()
            }
        }
        letOttoGo()
        if ((turn as? UserTurn.Settling)?.job === coroutineContext[Job]) turn = UserTurn.Quiet
        setVolume()
    }.also { it.invokeOnCompletion { notices.quiet() } }

    private fun holdAnswer() {
        if (hold == LineHold.Live) return
        hold = LineHold.OnHold(openingOwed = false)
        reply?.pause(timer.stopwatch())
    }

    private suspend fun answerNod(scope: CoroutineScope, afterHeStops: Duration, words: suspend () -> ModelMessage.UserSaid, asking: () -> Unit = {}) {
        question.waitsForOttoToFinish()
        setVolume()
        val known = timer.stopwatch()
        speechOut.finishSaying(reply)
        delay(afterHeStops)
        timer.nodWaited(known)
        answerer.interrupted()
        reply = replies.answer(scope, TurnAsker.User, words, asking)
    }

    private fun talkOn(scope: CoroutineScope) {
        if (hold == LineHold.Live) reply?.takeIf { it.paused }?.let { held ->
            reply = resays.start(scope, held)?.also { drives.saidAgain(held, it) }
        }
    }

    private fun cutHeld(reason: CutReason) {
        stops.talkedOver(reply, reason)
        letOttoGo()
    }

    private suspend fun warmUp() = coroutineScope<Unit> {
        launch { speechToText.warmUp() }
        launch { speechOut.warmUp() }
        launch { answerer.warmUp() }
        launch { WordRules.build() }
    }

    companion object {
        val RESAY_WITHIN = 2.minutes
        private val DUE_CHECK = 20.milliseconds
    }
}
