package app.otto.voice

import app.otto.voice.demo.NoNameBook
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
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
) : Answerer {
    private val name = CallName(names, log)
    private val consult = ConsultTool(consultant, tools, issues, log, zone)
    private val quickCheck = QuickCheckCall()
    private val clearCodes = ClearCodesTool(tools, log)
    private val background = BackgroundTools(log)
    private val toolAnswers = ToolAnswers(tools, issues, timer, consult, feedback, watch, cards, clearCodes)
    private val conversation = mutableListOf<ModelMessage>()
    private val turnSaid = mutableListOf<SaidAt>()
    private var turnHeard: Int? = null
    private var answering: ModelMessage.FromUser? = null
    private var emitted = 0
    private var ottoSpokeThisTurn = false
    private var spokeThisRound = false
    private var checkedInThisTurn = false
    private var answeredThisTurn = false
    private var confirming: Confirming? = null
    private var userTurns = 0
    private var userSaid: String? = null
    private var replyTone: Tone? = null
    private var wordlessTag: ToneRead? = null
    private var cue: CueRead? = null

    override suspend fun warmUp() = model.warmUp()

    override suspend fun opening(): Opening = OpeningQuestion.opening(tools.car(), name.read().takeIf { memory.recall() != Recall.Off })

    override fun said(words: String) {
        conversation += ModelMessage.OttoSaid(words)
    }

    override fun speculate(scope: CoroutineScope, guess: ModelMessage.UserSaid): Speculation {
        tidyConversation(next = guess)
        val heard = heardConversation()
        val live = LiveBlock.of(tools.live())
        return Speculation.start(scope, model, guess, live, timer, request(heard + guess, live, toolsAllowed = true, UserCues.read(guess.text, heard, live, tools.car(), tools.adapter())?.cue))
    }

    override fun answers(turn: ModelMessage.AppNoticed): Boolean = when (turn) {
        ModelMessage.AppNoticed.BluetoothAllowed -> tools.setupDue(SetupTrigger.Allowed)
        is ModelMessage.AppNoticed.Drive -> true
        ModelMessage.AppNoticed.ToolsBack -> background.hasBack
    }

    override fun runToolsIn(call: CoroutineScope, back: () -> Unit) = background.runIn(call, back)

    override fun answer(turn: ModelMessage.FromUser, speculation: Speculation?): Flow<ReplyText> = flow {
        tidyConversation(next = turn)
        keepOnlyWhatWasHeard()
        cards.turnStarted()
        emitted = 0
        ottoSpokeThisTurn = false
        checkedInThisTurn = false
        answeredThisTurn = false
        confirming = null
        replyTone = null
        wordlessTag = null
        val fromUser = turn !is ModelMessage.AppNoticed
        answering = turn
        val heardLive = speculation?.live ?: LiveBlock.of(tools.live())
        cue = (turn as? ModelMessage.UserSaid)?.let { UserCues.read(it.text, conversation, heardLive, tools.car(), tools.adapter()) }
        conversation += turn
        if (fromUser) userTurns++
        userSaid = (turn as? ModelMessage.UserSaid)?.text
        userSaid?.let { cards.userSaid(it, tools.onCall(), tools.units()) }
        if (fromUser) {
            val yes = feedback.answered(userTurns, userSaid) ?: clearCodes.answered(userTurns, userSaid)
            UNANSWERED.filterKeys { it != yes?.asked }.forEach { (asked, result) -> settle(asked, result) }
            if (yes != null) return@flow afterYes(yes)
        }
        val toolsBack = background.tell(turn, tools.car().name)
        if (turn is ModelMessage.AppNoticed.ToolsBack && toolsBack == null) {
            conversation.removeAt(conversation.lastIndexOf(turn))
            return@flow
        }
        toolsBack?.let { conversation += it }
        cue?.let(timer::userCue)
        if (turn is ModelMessage.AppNoticed.Drive || turn is ModelMessage.AppNoticed.ToolsBack) {
            timer.liveInTurn(heardLive)
            round(1, heardLive, toolsAllowed = false, speculation = null)
            return@flow
        }
        val carried = SetupCarryOn.of(tools, turn) { checkIn(OttoBrief.CHECKING_THE_CAR) }
        if (carried == null && !fromUser) {
            conversation.removeAt(conversation.lastIndexOf(turn))
            return@flow
        }
        carried?.let { conversation += it }
        val live = if (carried == null) heardLive else LiveBlock.of(tools.live())
        timer.liveInTurn(live)
        try {
            if (answerInRounds(live, speculation)) confirming?.let { followUp(it) }
            if (answeredThisTurn) userSaid?.let { cards.answeredFromLive(tools.live(), it) }
        } finally {
            confirming?.takeUnless { it.marked }?.let { timer.confirmFixed(it.tools, ConfirmNext.Cut) }
        }
    }

    private suspend fun FlowCollector<ReplyText>.answerInRounds(live: LiveBlock, speculation: Speculation?): Boolean {
        for (round in 1..MAX_ROUNDS) {
            val calls = try {
                round(round, live, toolsAllowed = round < MAX_ROUNDS, speculation.takeIf { round == 1 })
            } catch (trouble: VendorTrouble) {
                if (confirming == null) throw trouble
                return true
            }
            if (calls.isEmpty() && round < MAX_ROUNDS && SaveClaim.unbacked(conversation)) {
                conversation += SaveClaim.NOTHING_SAVED.also { say(LINE_BREAK, Tone.Advisor) }
                continue
            }
            if (calls.isEmpty()) return true
            conversation += calls.map { ModelMessage.ToolCalled(it) }
            if (runAll(calls)) return false
        }
        return true
    }

    private suspend fun FlowCollector<ReplyText>.round(round: Int, live: LiveBlock, toolsAllowed: Boolean, speculation: Speculation?): List<ModelEvent.ToolCall> {
        val sent = timer.stopwatch()
        var firstToken = true
        val said = StringBuilder()
        val saidFrom = emitted
        val calls = mutableListOf<ModelEvent.ToolCall>()
        var finish = ModelFinish.Unstated
        val request = request(heardConversation(), live, toolsAllowed, cue?.cue)()
        val tag = ToneTag()
        var modelSpoke = false
        try {
            (speculation?.take(request) ?: model.stream(request).also { timer.modelRequested() }).refusingToolCallsUnless(toolsAllowed).eachWithin(VendorWait.ModelFirstToken, VendorWait.ModelNextToken, timer).collect { event ->
                if (firstToken && event !is ModelEvent.Finished) {
                    timer.firstToken(round, sent)
                    firstToken = false
                }
                when (event) {
                    is ModelEvent.Text -> {
                        modelSpoke = true
                        sayModelWords(tag.feed(event.delta), tag, said)
                    }
                    is ModelEvent.ToolCall -> calls += event
                    is ModelEvent.Finished -> finish = event.reason
                }
            }
            if (modelSpoke) sayModelWords(tag.end(), tag, said)
            if (said.isEmpty()) tag.head?.takeIf { it.source != ToneSource.Default }?.let { wordlessTag = it }
        } finally {
            if (said.isNotEmpty()) addSaid(said.toString(), saidFrom)
            if (said.isNotEmpty()) cards.ottoSaid(said.toString(), saidFrom, tools.onCall())
        }
        if (said.isBlank() && calls.isEmpty()) emptyRound(round, finish)
        answeredThisTurn = answeredThisTurn || said.isNotBlank()
        if (said.isNotBlank()) quickCheck.spoke(tools, timer)
        if (said.isNotBlank()) confirming?.modelAdded = true
        spokeThisRound = said.isNotEmpty()
        if (said.isNotEmpty() && calls.isNotEmpty()) say(LINE_BREAK, Tone.Advisor)
        return calls
    }

    private suspend fun FlowCollector<ReplyText>.sayModelWords(words: String, tag: ToneTag, said: StringBuilder) {
        val head = tag.head ?: return
        if (words.isEmpty()) return
        val tone = replyTone ?: (cue?.cue?.tone?.let { ToneRead(it, ToneSource.Rule) } ?: wordlessTag.takeIf { head.source == ToneSource.Default } ?: head).let { read ->
            timer.toneSet(read)
            read.tone.also { replyTone = it }
        }
        ottoSpokeThisTurn = true
        said.append(words)
        say(words, tone)
    }

    override fun heard(turn: ModelMessage.FromUser, spokenChars: Int, heardChars: Int) {
        if (turn !== answering) return
        turnHeard = spokenChars
        cards.heard(heardChars)
    }

    override fun played(turn: ModelMessage.FromUser, heardChars: Int) {
        if (turn === answering) cards.heard(heardChars)
    }

    private fun heardConversation(): List<ModelMessage> {
        val heard = heardThisTurn()
        return conversation.mapIndexedNotNull { index, message ->
            if (index !in heard) return@mapIndexedNotNull message
            trimmed(conversation[index], heard.getValue(index))
        }
    }

    private fun keepOnlyWhatWasHeard() {
        heardThisTurn().entries.sortedByDescending { it.key }.forEach { (index, kept) ->
            val message = trimmed(conversation[index], kept)
            if (message == null) conversation.removeAt(index) else conversation[index] = message
        }
        turnSaid.clear()
        turnHeard = null
    }

    private fun heardThisTurn(): Map<Int, String> {
        val chars = turnHeard ?: return emptyMap()
        return turnSaid.associate { said ->
            val full = spoken(conversation[said.index])
            said.index to full.take((chars - said.from).coerceIn(0, full.length))
        }
    }

    private fun spoken(message: ModelMessage): String = when (message) {
        is ModelMessage.OttoSaid -> message.text
        is ModelMessage.ToolAnswered -> message.told.orEmpty()
        else -> error("only spoken words and a line told beside a tool answer are trimmed to what was heard")
    }

    private fun trimmed(message: ModelMessage, kept: String): ModelMessage? = when (message) {
        is ModelMessage.ToolAnswered -> message.copy(told = kept.ifBlank { null })
        else -> kept.takeIf { it.isNotBlank() }?.let(ModelMessage::OttoSaid)
    }

    private suspend fun FlowCollector<ReplyText>.say(text: String, tone: Tone) {
        emitted += text.length
        emit(ReplyText(text, tone))
    }

    private fun addSaid(text: String, from: Int) {
        turnSaid += SaidAt(conversation.size, from)
        conversation += ModelMessage.OttoSaid(text)
    }

    private class SaidAt(val index: Int, val from: Int)

    private fun request(conversation: List<ModelMessage>, live: LiveBlock, toolsAllowed: Boolean, cue: UserCue?): suspend () -> ModelRequest {
        val car = quickCheck.seen(tools.car())
        val state = BriefState(car, tools.adapter(), tools.units())
        val knownIssues = issues.glance(car)
        val zone = zone()
        return {
            val facts = OttoBrief.facts(car, state.adapter, knownIssues, memory.recall(), state.units, zone).let { facts -> name.facts()?.let { "$facts\n$it" } ?: facts }
            ModelRequest(car, OttoBrief.compose(state), facts, state.units, conversation, live, ToolOffer.of(state, conversation), toolsAllowed, cue)
        }
    }

    private fun userLines(): List<String> = conversation.filterIsInstance<ModelMessage.UserSaid>().map { it.text }

    private fun tidyConversation(next: ModelMessage.FromUser) {
        answerCutOffToolCalls()
        forgetPhotoBytes(next)
    }

    private fun forgetPhotoBytes(next: ModelMessage.FromUser) {
        val unanswered = conversation.lastIndex.takeIf { conversation.lastOrNull() is ModelMessage.UserShowed && !ottoSpokeThisTurn && next !is ModelMessage.UserShowed }
        conversation.indices.filter { it != unanswered && conversation[it] is ModelMessage.UserShowed }.forEach {
            conversation[it] = ModelMessage.UserSaid(OttoBrief.PHOTO_SHOWN_EARLIER)
        }
    }

    private fun answerCutOffToolCalls() {
        val answered = conversation.count { it is ModelMessage.ToolAnswered }
        val cutOff = conversation.filterIsInstance<ModelMessage.ToolCalled>().drop(answered)
        conversation += cutOff.map { ModelMessage.ToolAnswered(it.call.name, OttoBrief.TOOL_GAVE_NO_ANSWER) }
    }

    override fun interrupted() {
        consult.interrupted()
        feedback.interrupted()
        clearCodes.interrupted()
    }

    private suspend fun FlowCollector<ReplyText>.afterYes(yes: AnsweredYes) = coroutineScope {
        val running = async { yes.run() }
        checkInIfSlow({ running.await() }) { checkIn(yes.checkIn) }
        val settled = running.await()
        settle(yes.asked, settled.result)
        speak(settled.line)
    }

    private fun settle(asked: String, result: String) {
        conversation.indices.filter { (conversation[it] as? ModelMessage.ToolAnswered)?.result == asked }.forEach {
            conversation[it] = (conversation[it] as ModelMessage.ToolAnswered).copy(result = result)
        }
    }

    private suspend fun FlowCollector<ReplyText>.runAll(calls: List<ModelEvent.ToolCall>): Boolean {
        val answers = mutableListOf<ToolAnswers.Answering>()
        val carBefore = tools.car()
        try {
            return coroutineScope {
                val switchesFirst = calls.withIndex().sortedBy { !it.value.switchesCar }.map { (at, call) ->
                    at to background.answering(this, call, userSaid, carBefore.name) { scope -> toolAnswers.start(scope, call, ottoSpokeThisTurn, userTurns, userSaid, userLines(), photoInTurn = conversation.any { it is ModelMessage.UserShowed }) }
                        .also { if (call.switchesCar) it.outcome.await() }
                }
                sayOutcomes(calls, switchesFirst.sortedBy { it.first }.mapTo(answers) { it.second }, carBefore)
            }
        } catch (cutOff: Exception) {
            answers.mapNotNull { it.consult }.filterNot { it.finished || background.keeps(it) }.forEach { consult.cancelled() }
            background.cutOff()
            throw cutOff
        }
    }

    private suspend fun FlowCollector<ReplyText>.sayOutcomes(calls: List<ModelEvent.ToolCall>, answers: List<ToolAnswers.Answering>, carBefore: CarSnapshot): Boolean {
        val mayCheckIn = !spokeThisRound && !checkedInThisTurn
        when {
            answers.any { it.consult != null } -> checkIn(OttoBrief.LOOKING_INTO_IT)
            mayCheckIn -> checkInIfSlow({ answers.map { it.outcome }.awaitAll() }) { checkIn(OttoBrief.CHECKING_THE_CAR) }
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
            speak(spoken.line)
            if (spoken is ToolOutcome.Offer) consult.offered(userTurns, spoken.ground)
            if (spoken is ToolOutcome.ReadBack) feedback.readBack(userTurns, spoken.feedback)
            if (spoken is ToolOutcome.ClearAsk) clearCodes.asked(userTurns)
            return true
        }
        val saves = outcomes.filterIsInstance<ToolOutcome.Saved>().takeIf { it.size == outcomes.size } ?: return false
        tellBeside(saves.map { it.save }, carBefore, conversation.lastIndex)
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
        turnSaid += SaidAt(index, emitted)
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

    private fun Flow<ModelEvent>.refusingToolCallsUnless(allowed: Boolean): Flow<ModelEvent> =
        if (allowed) this else onEach { if (it is ModelEvent.ToolCall) throw ToolCallNotAllowed(it.name) }

    private class ToolCallNotAllowed(tool: String) : Exception("the model called $tool after it was told to answer without tools")

    companion object {
        const val MAX_ROUNDS = 3
        private val UNANSWERED = mapOf(FeedbackOutcome.READ_BACK to FeedbackOutcome.NOT_SENT, ClearWords.ASKED to ClearWords.NOT_CLEARED)
        private const val LINE_BREAK = "\n"
    }
}
