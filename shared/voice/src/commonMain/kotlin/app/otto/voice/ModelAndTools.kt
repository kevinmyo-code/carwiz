package app.otto.voice

import app.otto.voice.demo.NoAppControl
import app.otto.voice.demo.NoForgetDesk
import app.otto.voice.demo.NoLineControl
import app.otto.voice.demo.NoNameBook
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.TimeZone

class ModelAndTools(
    private val model: LanguageModel,
    private val tools: CarTools,
    private val issues: KnownIssues,
    private val memory: Memory,
    private val timer: TurnTimer,
    consultant: Consultant,
    log: VoiceLog,
    private val confirmations: SaveConfirmations,
    private val feedback: FeedbackTool,
    private val zone: () -> TimeZone,
    watch: DriveCallWatch = DriveCallWatch(),
    private val cards: CallCards = CallCards(),
    names: NameBook = NoNameBook,
    private val control: AppControlTool = AppControlTool(NoAppControl, NoLineControl, CallHangUp(), tools, log),
    forget: ForgetDesk = NoForgetDesk,
    private val voice: () -> OttoVoice = { OttoVoice.Standard },
    private val now: () -> Instant = Clock.System::now,
) : Answerer {
    private val name = CallName(names, log)
    private val consult = ConsultTool(consultant, tools, issues, log, zone)
    private val quickCheck = QuickCheckCall()
    private val clearCodes = ClearCodesTool(tools, log)
    private val asking = AskingTools(clearCodes, DeleteServiceTool(tools, zone, log), SetIntervalTool(tools, log), ManageCarTool(tools, log), control, ForgetTool(forget, zone, log))
    private val background = BackgroundTools(log)
    private val lookAhead = LookAhead(tools, issues, timer, cards)
    private val toolAnswers = ToolAnswers(tools, issues, timer, consult, feedback, watch, cards, asking)
    private val conversation = mutableListOf<ModelMessage>()
    private val confirmed = ConfirmedActions(tools, cards, background, conversation)
    private val heardTurn = HeardThisTurn()
    private var answering: ModelMessage.FromUser? = null
    private var emitted = 0
    private var ottoSpokeThisTurn = false
    private var spokeThisRound = false
    private var checkedInThisTurn = false
    private var answeredThisTurn = false
    private var confirming: Confirming? = null
    private val laughs = LaughLimit()
    private var userTurns = 0
    private var userSaid: String? = null
    private var replyTone: Tone? = null
    private var wordlessTag: ToneRead? = null
    private var cue: CueRead? = null
    private var roundWords: RoundWords? = null
    private var reporting = false

    override val lookingUp: Boolean get() = background.lookingUp

    override suspend fun warmUp() = model.warmUp()

    override suspend fun prime() = model.prime(PromptStart.of(BriefState(tools.car(), tools.adapter(), tools.units(), voice()), conversation))

    override suspend fun opening(): Opening {
        val recall = memory.recall()
        return OpeningQuestion.opening(tools.car(), name.read().takeIf { recall != Recall.Off }, recall)
            .also { cards.opened(it, tools.onCall(), recall, tools.units(), zone()) }
    }

    override fun said(words: String) {
        voidQuestions()
        feedback.voided()
        conversation += ModelMessage.OttoSaid(words)
    }

    override fun speculate(scope: CoroutineScope, guess: ModelMessage.UserSaid): Speculation {
        ConversationTidy.before(guess, conversation, ottoSpokeThisTurn)
        val heard = heardTurn.trimmed(conversation)
        val live = LiveBlock.of(tools.live(), guess.text, heard)
        val cue = UserCues.read(guess.text, heard, live, tools.car(), tools.adapter())?.cue
        val ahead = lookAhead.ahead(cue, guess.text, heard)
        return Speculation.start(scope, model, guess, live, timer, ahead, request(heard + guess, live, ToolUse.Allowed, cue, ottoSpoke = false, ahead, reports = feedback.summarizes(userTurns + 1, guess.text)))
    }

    private val connectedThisTurn: Boolean
        get() = conversation.takeLastWhile { it !is ModelMessage.FromUser }.any { it is ModelMessage.ToolAnswered && it.tool == OttoTool.ConnectAdapter.toolName }

    override fun answers(turn: ModelMessage.AppNoticed): Boolean = when (turn) {
        ModelMessage.AppNoticed.BluetoothAllowed -> tools.setupDue(SetupTrigger.Allowed)
        is ModelMessage.AppNoticed.Drive -> true
        ModelMessage.AppNoticed.CarMoved -> !connectedThisTurn && tools.adapter().readsAnotherOwnCar && tools.car() !is CarSnapshot.Guest
        ModelMessage.AppNoticed.ToolsBack -> background.hasBack
    }

    override fun runToolsIn(call: CoroutineScope, back: () -> Unit) = background.runIn(call, back)

    override fun answer(turn: ModelMessage.FromUser, speculation: Speculation?): Flow<ReplyText> = flow {
        roundWords?.let(::keep)
        ConversationTidy.before(turn, conversation, ottoSpokeThisTurn)
        confirmed.turnStarted(heardTurn)
        heardTurn.keepOnlyHeard(conversation)
        cards.turnStarted()
        emitted = 0
        ottoSpokeThisTurn = false
        checkedInThisTurn = false
        answeredThisTurn = false
        confirming = null
        replyTone = null
        wordlessTag = null
        reporting = false
        val fromUser = turn !is ModelMessage.AppNoticed
        answering = turn
        val before = conversation.toList()
        val heardLive = speculation?.liveFor(turn) ?: LiveBlock.of(tools.live(), (turn as? ModelMessage.UserSaid)?.text, before)
        cue = (turn as? ModelMessage.UserSaid)?.let { UserCues.read(it.text, conversation, heardLive, tools.car(), tools.adapter()) }
        conversation += turn
        if (fromUser) userTurns++
        userSaid = (turn as? ModelMessage.UserSaid)?.text
        userSaid?.let { cards.userSaid(it, tools.onCall(), tools.units(), tools::leakMap) }
        if (fromUser) {
            control.userTurn()
            val step = feedback.next(userTurns, userSaid)
            reporting = step == ReportStep.Summarize
            val yes = (step as? ReportStep.Send)?.yes ?: clearCodes.answered(userTurns, userSaid)
            YES_QUESTIONS.filter { it !== yes?.question }.forEach { ConversationTidy.unanswered(it, conversation) }
            if (yes != null) return@flow afterYes(yes)
            if (step is ReportStep.Say) {
                if (step.dropped) cards.reportDropped()
                return@flow speak(step.line)
            }
        }
        val toolsBack = background.tell(turn, tools.car().name)
        if (turn is ModelMessage.AppNoticed.ToolsBack && toolsBack == null) {
            conversation.removeAt(conversation.lastIndexOf(turn))
            return@flow
        }
        toolsBack?.let { conversation += it }
        cue?.let(timer::userCue)
        if (turn is ModelMessage.AppNoticed && turn != ModelMessage.AppNoticed.BluetoothAllowed) {
            voidQuestions()
            feedback.appSpoke()
            timer.liveInTurn(heardLive)
            round(1, heardLive, ToolUse.Withheld, speculation = null)
            return@flow
        }
        val carried = SetupCarryOn.of(tools, turn) { checkIn(confirmations.checkingTheCar()) }
        if (carried == null && !fromUser) {
            conversation.removeAt(conversation.lastIndexOf(turn))
            return@flow
        }
        carried?.let { conversation += it }
        val live = if (carried == null) heardLive else LiveBlock.of(tools.live(), userSaid, before)
        timer.liveInTurn(live)
        val ahead = speculation?.lookUpsFor(turn)?.takeIf { carried == null } ?: lookAhead.ahead(cue?.cue, userSaid.orEmpty(), conversation)
        conversation += lookAhead.told(ahead)
        try {
            if (answerInRounds(live, speculation)) confirming?.let { followUp(it) }
            if (answeredThisTurn) userSaid?.let { cards.answeredFromLive(tools.live(), it) }
        } finally {
            confirming?.takeUnless { it.marked }?.let { timer.confirmFixed(it.tools, ConfirmNext.Cut) }
        }
    }

    private suspend fun FlowCollector<ReplyText>.answerInRounds(live: LiveBlock, speculation: Speculation?): Boolean {
        for (round in 1..MAX_ROUNDS) {
            val (calls, unbacked) = try {
                round(round, live, if (round < MAX_ROUNDS) ToolUse.Allowed else ToolUse.Withheld, speculation.takeIf { round == 1 })
            } catch (trouble: VendorTrouble) {
                if (confirming == null) throw trouble
                return true
            }
            if (unbacked != null && round < MAX_ROUNDS) {
                conversation += unbacked.note
                if (spokeThisRound) say(LINE_BREAK, Tone.Advisor)
                continue
            }
            if (calls.isEmpty()) return true
            conversation += calls.map { ModelMessage.ToolCalled(it) }
            if (runAll(calls)) return false
        }
        return true
    }

    private suspend fun FlowCollector<ReplyText>.round(round: Int, live: LiveBlock, toolUse: ToolUse, speculation: Speculation?): RoundEnd {
        val sent = timer.stopwatch()
        var firstToken = true
        val words = RoundWords(emitted).also { roundWords = it }
        val said = words.said
        val calls = mutableListOf<ModelEvent.ToolCall>()
        var finish = ModelFinish.Unstated
        var refused: String? = null
        val request = request(heardTurn.trimmed(conversation), live, toolUse, cue?.cue, ottoSpokeThisTurn, reports = reporting && round == 1)()
        val modelWords = ModelWords()
        val hold = ClaimHold { it.backed(tools, conversation) }
        var unbacked: ToolClaim? = null
        var modelSpoke = false
        var brokeLine = false
        try {
            (speculation?.take(request) ?: model.stream(request).also { timer.modelRequested() }).refusingToolCallsUnless(toolUse != ToolUse.Undeclared).eachWithin(VendorWait.ModelFirstToken, VendorWait.ModelNextToken, timer).collect { event ->
                if (firstToken && event !is ModelEvent.Finished) {
                    timer.firstToken(round, sent)
                    firstToken = false
                }
                when (event) {
                    is ModelEvent.Text -> {
                        modelSpoke = true
                        sayModelWords(hold.feed(modelWords.feed(event.delta)), modelWords, said)
                    }
                    ModelEvent.ToolCallStarted -> if (toolUse == ToolUse.Allowed && modelSpoke && !brokeLine) {
                        sayModelWords(hold.endClause(modelWords.end()), modelWords, said)
                        brokeLine = said.isNotEmpty() && !hold.hasClaim
                        if (brokeLine) say(LINE_BREAK, Tone.Advisor)
                    }
                    is ModelEvent.ToolCall -> if (toolUse == ToolUse.Allowed) calls += event else refused = event.name
                    is ModelEvent.Finished -> finish = event.reason
                }
            }
            if (modelSpoke) hold.end(modelWords.end(), toolsCalled = calls.isNotEmpty()).let { end ->
                sayModelWords(end.words, modelWords, said)
                unbacked = end.unbacked
            }
            if (said.isEmpty()) modelWords.toneHead?.takeIf { it.source != ToneSource.Default }?.let { wordlessTag = it }
        } finally {
            keep(words)
        }
        refused?.let { tool ->
            timer.toolRefused(round, tool)
            if (said.isBlank()) return round(round, live, ToolUse.Undeclared, speculation = null)
        }
        if (said.isBlank() && calls.isEmpty() && (unbacked == null || toolUse != ToolUse.Allowed)) emptyRound(round, finish)
        answeredThisTurn = answeredThisTurn || said.isNotBlank()
        if (said.isNotBlank()) quickCheck.spoke(tools, timer)
        if (said.isNotBlank()) confirming?.modelAdded = true
        spokeThisRound = said.isNotEmpty()
        if (said.isNotEmpty() && calls.isNotEmpty() && !brokeLine) say(LINE_BREAK, Tone.Advisor)
        if (calls.isEmpty() && unbacked == null && ConsultPhrases.offersADeeperLook(said.toString())) consult.offered(userTurns, ConsultWhy.OfferInOwnWords)
        return RoundEnd(calls, unbacked)
    }

    private data class RoundEnd(val calls: List<ModelEvent.ToolCall>, val unbacked: ToolClaim?)

    private suspend fun FlowCollector<ReplyText>.sayModelWords(words: String, from: ModelWords, said: StringBuilder) {
        val head = from.toneHead ?: return
        if (words.isEmpty()) return
        val tone = replyTone ?: (cue?.cue?.tone?.let { ToneRead(it, ToneSource.Rule) } ?: wordlessTag.takeIf { head.source == ToneSource.Default } ?: head).let { read ->
            timer.toneSet(read)
            laughs.toneOf(read.tone, userTurns, opensAnswer = emitted == 0, userSaid).also {
                if (it != read.tone) timer.toneGuarded(read.tone, it)
                replyTone = it
            }
        }
        ottoSpokeThisTurn = true
        said.append(words)
        say(words, tone)
    }

    override fun heard(turn: ModelMessage.FromUser, spokenChars: Int, heardChars: Int) {
        if (turn !== answering) return
        heardTurn.heard(spokenChars)
        cards.heard(heardChars)
    }

    override fun played(turn: ModelMessage.FromUser, heardChars: Int) {
        if (turn === answering) cards.heard(heardChars)
    }

    private suspend fun FlowCollector<ReplyText>.say(text: String, tone: Tone) {
        emitted += text.length
        emit(ReplyText(text, tone))
    }

    private fun keep(words: RoundWords) = words.keepOnce { said ->
        addSaid(said, words.from)
        val on = tools.onCall()
        cards.ottoSaid(said, words.from, on, SpokenCardFinder.find(said, on, tools.live(), tools.units()))
    }

    private fun addSaid(text: String, from: Int) {
        heardTurn.said(conversation.size, from)
        conversation += ModelMessage.OttoSaid(text)
    }

    private fun request(conversation: List<ModelMessage>, live: LiveBlock, toolUse: ToolUse, cue: UserCue?, ottoSpoke: Boolean, ahead: LookUpsAhead = LookUpsAhead.None, reports: Boolean = false): suspend () -> ModelRequest {
        val car = quickCheck.seen(tools.car())
        val state = BriefState(car, tools.adapter(), tools.units(), voice())
        val knownIssues = issues.glance(car)
        val zone = zone()
        val today = CalendarDay.todayFact(now(), zone)
        val hardCase = if (toolUse != ToolUse.Allowed || ottoSpoke || cue?.line != null) null else consult.hardCase(conversation)
        return {
            val facts = listOfNotNull(OttoBrief.facts(car, state.adapter, knownIssues, memory.recall(), state.units, zone), name.facts(), today).joinToString("\n")
            val asked = conversation + ahead.messages()
            val start = PromptStart.of(state, asked)
            ModelRequest(car, start.brief, facts, start.units, asked, live, start.tools, toolUse, cue, hardCase, mustCall = OttoTool.SendFeedback.takeIf { reports && toolUse == ToolUse.Allowed && it in start.tools })
        }
    }

    override fun interrupted() {
        voidQuestions()
        feedback.interrupted()
        control.userTurn()
    }

    private fun voidQuestions() {
        consult.interrupted()
        asking.interrupted()
    }

    private suspend fun FlowCollector<ReplyText>.afterYes(yes: AnsweredYes) = coroutineScope {
        val action = confirmed.start(this, yes, userSaid)
        val settled = try {
            checkInIfSlow({ action.outcome.await() }) { checkIn(OttoBrief.ON_IT) }
            action.outcome.await()
        } catch (cut: CancellationException) {
            confirmed.outlivesTurn(action)
            throw cut
        }
        confirmed.tells(action, from = emitted)
        speak(settled.line)
    }

    private suspend fun FlowCollector<ReplyText>.runAll(calls: List<ModelEvent.ToolCall>): Boolean {
        val answers = mutableListOf<ToolAnswers.Answering>()
        val carBefore = tools.car()
        try {
            return coroutineScope {
                val switchesFirst = calls.withIndex().sortedBy { !it.value.switchesCar }.map { (at, call) ->
                    at to background.answering(this, call, userSaid, carBefore.name) { scope -> toolAnswers.start(scope, call, ottoSpokeThisTurn, userTurns, userSaid, heardTurn.trimmed(conversation)) }
                        .also { if (call.switchesCar) awaitSwitch(it) }
                }
                sayOutcomes(calls, switchesFirst.sortedBy { it.first }.mapTo(answers) { it.second }, carBefore)
            }
        } catch (cutOff: Exception) {
            answers.mapNotNull { it.consult }.filterNot { it.finished || background.keeps(it) }.forEach { consult.cancelled() }
            background.cutOff()
            throw cutOff
        }
    }

    private suspend fun FlowCollector<ReplyText>.awaitSwitch(switch: ToolAnswers.Answering) {
        if (mayCheckIn) checkInIfSlow({ switch.outcome.await() }) { checkIn(confirmations.checkingTheCar()) }
        switch.outcome.await()
    }

    private val mayCheckIn: Boolean get() = !spokeThisRound && !checkedInThisTurn

    private suspend fun FlowCollector<ReplyText>.sayOutcomes(calls: List<ModelEvent.ToolCall>, answers: List<ToolAnswers.Answering>, carBefore: CarSnapshot): Boolean {
        when {
            answers.any { it.consult != null } -> checkIn(OttoBrief.LOOKING_INTO_IT)
            mayCheckIn -> checkInIfSlow({ answers.map { it.outcome }.awaitAll() }) { checkIn(confirmations.checkingTheCar()) }
        }
        val answered = calls.zip(answers).map { (call, answering) ->
            answering.outcome.await().also {
                conversation += ModelMessage.ToolAnswered(call.name, it.result)
                timer.toolAnswered(call.name, it.result)
            } to conversation.lastIndex
        }
        val outcomes = answered.map { it.first }
        val lastSaveAt = answered.lastOrNull { it.first is ToolOutcome.Saved }?.second
        val spoken = outcomes.filterIsInstance<ToolOutcome.Spoken>().firstOrNull()
        if (spoken != null) {
            lastSaveAt?.let { confirmBeside(outcomes.filterIsInstance<ToolOutcome.Saved>(), carBefore, it) }
            if (spoken is ToolOutcome.ClearAsk) cards.ottoSaid(spoken.line, emitted, tools.onCall())
            if (spoken is ToolOutcome.ReadBack) {
                feedback.readBack(userTurns, spoken.feedback)
                cards.reportShown(CallCard.Report(spoken.feedback, ReportState.Asking))
            }
            speak(spoken.line)
            if (spoken is ToolOutcome.Offer) consult.offered(userTurns, spoken.ground)
            if (spoken is ToolOutcome.ClearAsk) clearCodes.asked(userTurns)
            if (spoken is ToolOutcome.HangUp) control.goodbyeSaid()
            return true
        }
        lastSaveAt?.let { tellBeside(outcomes.filterIsInstance<ToolOutcome.Saved>().map { it.save }, carBefore, it) }
        return false
    }

    private suspend fun FlowCollector<ReplyText>.confirmBeside(saves: List<ToolOutcome.Saved>, carBefore: CarSnapshot, at: Int) {
        tellBeside(saves.map { it.save }, carBefore, at)
        confirming?.let {
            it.marked = true
            timer.confirmFixed(it.tools, ConfirmNext.Wait)
        }
    }

    private suspend fun FlowCollector<ReplyText>.tellBeside(saves: List<CleanSave>, carBefore: CarSnapshot, index: Int) {
        val before = TurnWords.of(answeredThisTurn)
        val line = confirmations.line(saves, before)
        quickCheck.saved(saves)
        confirming = confirming?.plus(saves) ?: Confirming(saves.map { it.tool }, carBefore, before)
        conversation[index] = (conversation[index] as ModelMessage.ToolAnswered).copy(told = line)
        heardTurn.said(index, emitted)
        answeredThisTurn = true
        ottoSpokeThisTurn = true
        say(line, Tone.Advisor)
        say(LINE_BREAK, Tone.Advisor)
    }

    private suspend fun FlowCollector<ReplyText>.followUp(confirming: Confirming) {
        val followUp = when {
            confirming.modelAdded -> FollowUp(null, ConfirmNext.ModelWords)
            confirming.before == TurnWords.Said -> FollowUp(null, ConfirmNext.Wait)
            else -> confirmations.followUp(confirming.carBefore, tools.car())
        }
        confirming.marked = true
        timer.confirmFixed(confirming.tools, followUp.next)
        followUp.words?.let { speak(it) }
    }

    private class Confirming(val tools: List<OttoTool>, val carBefore: CarSnapshot, val before: TurnWords) {
        var modelAdded = false
        var marked = false

        fun plus(saves: List<CleanSave>) = Confirming(tools + saves.map { it.tool }, carBefore, before).also { it.modelAdded = modelAdded }
    }

    private suspend fun FlowCollector<ReplyText>.speak(line: String) {
        val from = emitted
        try {
            say(line, Tone.Advisor)
        } finally {
            addSaid(line, from)
        }
    }

    private suspend fun FlowCollector<ReplyText>.checkIn(line: String) {
        ottoSpokeThisTurn = true
        checkedInThisTurn = true
        say(line, Tone.Advisor)
        say(LINE_BREAK, Tone.Advisor)
    }

    private fun emptyRound(round: Int, finish: ModelFinish) {
        timer.modelRoundEmpty(round, finish)
        if (!answeredThisTurn) throw VendorFailure(VendorWait.ModelFirstToken, EmptyRound(round, finish))
    }

    private class EmptyRound(round: Int, finish: ModelFinish) : Exception("model round $round had no words and no tool calls, finish_reason=${finish.wire}")

    companion object {
        const val MAX_ROUNDS = 3
        private val YES_QUESTIONS = listOf(FeedbackOutcome.QUESTION, ClearWords.QUESTION)
        internal const val LINE_BREAK = "\n"
    }
}
