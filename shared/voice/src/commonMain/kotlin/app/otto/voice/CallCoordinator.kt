package app.otto.voice

import app.otto.voice.demo.NoBuildFactsBook
import app.otto.voice.demo.NoIntro
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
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
) {
    private val callState = MutableStateFlow(CallState.PickingUp)
    val state: StateFlow<CallState> = callState.asStateFlow()
    private val accountStop = MutableStateFlow<AccountStop?>(null)
    val stop: StateFlow<AccountStop?> = accountStop.asStateFlow()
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
    private val replies = OttoReplies(answerer, speechOut, lines, timer, recovery, notices, textOnly, { hold == LineHold.Live }) { callState.value = it }
    private val drives = DriveTurnCheck(textOnly) { holds.send(it) }
    private val said = CallLines(speechOut, answerer, lines, timer, recovery, IntroCall(intro, answerer, timer), BuildFactsCall(builds, timer), textOnly) { callState.value = it }
    private val resays = ResayAfterHold(timer, answerer, RESAY_WITHIN) { answer, count, asker, speaking -> replies.replyUntilPaused(answer, count, asker, heard = null, speaking) }

    suspend fun call(ask: CallAsk? = null) {
        var end = CallState.Ended
        try {
            route(ask)
        } catch (limit: DailyLimitReached) {
            said.sayGoodbye(guard?.goodbye(limit) ?: Goodbye.DailyLimit)
        } catch (hangUp: OttoHangsUp) {
            said.sayGoodbye(hangUp.goodbye)
        } catch (_: AskedToHangUp) {
            hangUp.done()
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
            unheardReply()?.let { it.cutAt(CutReason.HangUp, it.spokenChars, it.count.heardChars) }
            callState.value = if (checked.exceptionOrNull().let { it != null && it !is CancellationException }) CallState.Dropped else end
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

    fun alerted(raised: RaisedAlert, promised: Boolean): Boolean = holds.send(TurnEvent.Alerted(raised, promised))

    fun hold() {
        holds.send(TurnEvent.Held)
    }

    fun resume() {
        holds.send(TurnEvent.Resumed)
    }

    private suspend fun route(ask: CallAsk?) = coroutineScope {
        timer.callStarted()
        val background = CoroutineScope(coroutineContext + Job(coroutineContext[Job]))
        if (ask == null) reply = opening(background) else type(ask.words)
        val warmed = recovery.warmUp(this)
        val feed = SpeechToTextFeed(speechToText, timer)
        val heard = turns.events(microphone.windows().onEach(feed::heard)) { speechOut.playing }
        val guarding = launch { guard?.watch(timer::callTime, ::activity, said::askStillThere) }
        val leaving = launch { hangUp.watch { !userBusy() && activity() == LineActivity.Quiet } }
        val saying = launch { speechToText.heardSoFar.collect { this@coroutineScope.heardSoFar(it) } }
        val following = Job(coroutineContext[Job]).also { replies.playedSoFar = it }
        answerer.runToolsIn(background) { holds.send(TurnEvent.ToolsBack) }
        if (ask == null) background.launch { primer.primeOnceWarm(warmed) }
        var last: TurnEvent? = null
        holds.merged(heard, sent.receiveAsFlow()).collect { event ->
            holds.handled(event)
            when (event) {
                TurnEvent.BargeIn -> {
                    val held = reply?.takeIf { it.resumable }
                    if (held == null) answerer.interrupted() else held.pause(timer.stopwatch())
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
                    (turn as? UserTurn.Talking)?.let { turn = it.copy(paused = true) }
                    feed.userPaused()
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
                    endTurn()
                    question.forget()
                    drives.cutOff(reply) { speechOut.playing }
                    pauseOrCut()
                    speechOut.stop()
                }
                TurnEvent.Resumed -> {
                    val owed = openingOwed()
                    hold = LineHold.Live
                    if (owed) reply = opening(background) else reply?.takeIf { it.paused }?.let { reply = resays.start(this, it) }
                    notices.quiet()
                }
                is TurnEvent.Sent -> {
                    stopGuessing()
                    if (hold is LineHold.OnHold) hold = LineHold.OnHold(openingOwed = false)
                    endTurn()
                    cutOff()
                    if (speechOut.playing) unheardReply()?.pause(timer.stopwatch())
                    reply?.cancel(CutReason.Typed)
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
                TurnEvent.ToolsBack -> {
                    notices.toolsBack()
                    noticed()
                }
            }
            last = event
        }
        guarding.cancel()
        leaving.cancel()
        saying.cancel()
        following.cancel()
        background.cancel()
    }

    private fun activity(): LineActivity = when {
        turn is UserTurn.Talking -> LineActivity.User
        speechOut.playing -> if (reply?.asker == TurnAsker.Drive) LineActivity.Alert else LineActivity.Otto
        reply?.active == true || turn is UserTurn.Settling -> LineActivity.Answering
        else -> LineActivity.Quiet
    }

    private fun userBusy(): Boolean = turn != UserTurn.Quiet || question.unasked || hold is LineHold.OnHold

    private fun openingOwed(): Boolean = (hold as? LineHold.OnHold)?.openingOwed == true

    private fun greetingUnsaid(): Boolean = reply?.let { it === greeting && !it.cut && it.spokenChars == 0 } ?: false

    private fun endTurn() {
        (turn as? UserTurn.Settling)?.job?.cancel()
        turn = UserTurn.Quiet
    }

    private fun letOttoGo() {
        turn = when (val now = turn) {
            UserTurn.Quiet -> now
            is UserTurn.Talking -> now.copy(overOtto = null)
            is UserTurn.Settling -> now.copy(overOtto = null)
        }
    }

    private fun CoroutineScope.turnStarted(event: TurnEvent.UserStarted, last: TurnEvent?) {
        timer.turnStarted(callState.value, event.via, event.quiet, event.fromEchoTail)
        stopGuessing()
        userStarted(if (last == TurnEvent.BargeIn) CutReason.BargeIn else CutReason.TurnStart)
    }

    private suspend fun CoroutineScope.turnFinished(finalText: suspend (overOtto: Boolean, soFar: (String) -> Unit, interimSeen: () -> Boolean) -> String) {
        val overOtto = turn.overOtto ?: CutReason.TurnStart.takeIf { reply?.active == true || reply?.paused == true }
        turn = UserTurn.Quiet
        if (overOtto != null) {
            stopGuessing()
            question.paused(this, {}) { interimSeen, soFar -> finalText(true, soFar, interimSeen) }
            turn = UserTurn.Settling(overOtto, settle(this))
            return
        }
        guess()
        val turnGuesses = guesses
        guesses = SpeculationSlot(answerer)
        question.paused(this, { words -> guessLate(turnGuesses, words) }) { interimSeen, soFar -> finalText(false, soFar, interimSeen) }
        reply = replies.answer(this, TurnAsker.User, question::whole, question::asked, turnGuesses, acknowledged = true)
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
        val settling = turn as? UserTurn.Settling
        settling?.job?.cancel()
        val overOtto = turn.overOtto ?: when {
            answering && question.unasked -> {
                cut(reason)
                null
            }
            answering && !speechOut.playing -> reason.also { holdSilentReply() }
            answering || speechOut.playing || reply?.paused == true -> reason
            else -> {
                cut(reason)
                null
            }
        }
        turn = UserTurn.Talking(paused = false, overOtto = overOtto)
        question.resumed(stillUnasked = overOtto != null || answering || settling != null)
    }

    private fun holdSilentReply() {
        reply?.takeIf { it.resumable && it.asker != TurnAsker.Drive }?.pause(timer.stopwatch())
    }

    private fun CoroutineScope.opening(background: CoroutineScope): OttoTalk {
        val count = TalkCount()
        return OttoTalk(launch { said.open(count, background) }, count, TurnAsker.User, replies.trimOnCut(timer::greetingCut)).also { greeting = it }
    }

    private fun pauseOrCut() {
        val talk = reply
        if (talk == null || talk.asker == TurnAsker.Drive || !talk.resumable || !(talk.active || replies.seen(talk.count.shownChars, talk.count.heardChars) < talk.count.shownChars)) return cut(CutReason.Hold)
        talk.pause(timer.stopwatch())
        callState.value = CallState.Listening
        talk.tellHeard(talk.spokenChars, talk.count.heardChars)
    }

    private fun unheardReply(): OttoTalk? =
        reply?.takeIf { it.resumable && replies.seen(it.count.shownChars, it.count.heardChars) < it.count.text.trimEnd().length }

    private fun CoroutineScope.heardSoFar(text: String) {
        words.heard(text)
        if (text.isNotBlank()) turn.overOtto?.let(::cutHeld)
        question.saying(text)
        guessWhilePaused()
    }

    private fun settle(scope: CoroutineScope): Job = scope.launch {
        val missing = question.missingWords()
        val reason = turn.overOtto
        if (reason != null && missing != null) {
            letOttoGo()
            timer.turnLetGo(missing)
            question.forget()
            reply?.takeIf { it.paused }?.let { reply = resays.start(scope, it) }
        } else {
            reason?.let(::cutHeld)
            reply = replies.answer(scope, TurnAsker.User, question::whole, question::asked, acknowledged = true)
        }
        if ((turn as? UserTurn.Settling)?.job === coroutineContext[Job]) turn = UserTurn.Quiet
    }.also { it.invokeOnCompletion { notices.quiet() } }

    private fun cutHeld(reason: CutReason) {
        letOttoGo()
        cut(reason)
        if (speechOut.playing) speechOut.stop()
    }

    private fun cut(reason: CutReason) {
        cutOff()
        reply?.cancel(reason)
        callState.value = CallState.Listening
    }

    private fun cutOff() {
        if (reply?.active == true || reply?.paused == true || speechOut.playing) answerer.interrupted()
    }

    private suspend fun warmUp() {
        coroutineScope {
            launch { speechToText.warmUp() }
            launch { speechOut.warmUp() }
            launch { answerer.warmUp() }
        }
    }

    companion object {
        val RESAY_WITHIN = 2.minutes
    }
}
