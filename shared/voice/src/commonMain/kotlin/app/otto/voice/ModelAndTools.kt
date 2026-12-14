package app.otto.voice

import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.TimeZone

class ModelAndTools(
    private val model: LanguageModel,
    private val tools: CarTools,
    private val issues: KnownIssues,
    private val timer: TurnTimer,
    consultant: Consultant,
    log: VoiceLog,
    private val confirmations: SaveConfirmations,
    private val feedback: FeedbackTool,
    private val zone: TimeZone,
) : Answerer {
    private val consult = ConsultTool(consultant, tools, issues, log, zone)
    private val quickCheck = QuickCheckCall()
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

    override suspend fun warmUp(recall: Recall) = model.warmUp(recall)

    override fun opening(): Opening = OpeningQuestion.opening(tools.car())

    override fun asked(question: String) {
        conversation += ModelMessage.OttoSaid(question)
    }

    override fun speculate(scope: CoroutineScope, guess: ModelMessage.UserSaid): Speculation {
        tidyConversation()
        return Speculation.start(scope, model, request(heardConversation() + guess, LiveBlock.of(tools.live()), toolsAllowed = true), timer)
    }

    override fun answer(turn: ModelMessage.FromUser, speculation: Speculation?): Flow<ReplyText> = flow {
        tidyConversation()
        keepOnlyWhatWasHeard()
        emitted = 0
        ottoSpokeThisTurn = false
        checkedInThisTurn = false
        answeredThisTurn = false
        confirming = null
        replyTone = null
        val carried = SetupCarryOn.of(tools, turn) { checkIn(OttoBrief.CHECKING_THE_CAR) }
        if (carried == null && turn is ModelMessage.AppNoticed) return@flow
        answering = turn
        conversation += turn
        carried?.let { conversation += it }
        userTurns++
        userSaid = (turn as? ModelMessage.UserSaid)?.text
        val live = speculation?.live ?: LiveBlock.of(tools.live())
        timer.liveInTurn(live)
        feedback.answered(userTurns, userSaid)?.let { due ->
            sendFeedback(due)
            return@flow
        }
        settleReadBacks(FeedbackOutcome.NOT_SENT)
        try {
            if (answerInRounds(live, speculation)) confirming?.let { followUp(it) }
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
        val request = request(heardConversation(), live, toolsAllowed)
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
        } finally {
            if (said.isNotEmpty()) addSaid(said.toString(), saidFrom)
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
        val tone = replyTone ?: head.tone.also {
            replyTone = it
            timer.toneSet(head)
        }
        ottoSpokeThisTurn = true
        said.append(words)
        say(words, tone)
    }

    override fun heard(turn: ModelMessage.FromUser, chars: Int) {
        if (turn === answering) turnHeard = chars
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

    private fun request(conversation: List<ModelMessage>, live: LiveBlock, toolsAllowed: Boolean): ModelRequest {
        val car = quickCheck.seen(tools.car())
        return ModelRequest(car, tools.adapter(), issues.glance(car), conversation, live, zone, toolsAllowed)
    }

    private fun tidyConversation() {
        answerCutOffToolCalls()
        forgetPhotoBytes()
    }

    private fun forgetPhotoBytes() {
        if (conversation.lastOrNull() is ModelMessage.UserShowed && !ottoSpokeThisTurn) conversation.removeAt(conversation.lastIndex)
        conversation.indices.filter { conversation[it] is ModelMessage.UserShowed }.forEach {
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
    }

    private suspend fun FlowCollector<ReplyText>.sendFeedback(due: Feedback) = coroutineScope {
        val sending = async { feedback.send(due) }
        if (withTimeoutOrNull(CHECK_IN_AFTER) { sending.await() } == null) checkIn(OttoBrief.SENDING_IT)
        val sent = sending.await()
        settleReadBacks(FeedbackOutcome.result(sent))
        speak(FeedbackOutcome.line(sent))
    }

    private fun settleReadBacks(result: String) {
        conversation.indices.filter { (conversation[it] as? ModelMessage.ToolAnswered)?.result == FeedbackOutcome.READ_BACK }.forEach {
            conversation[it] = (conversation[it] as ModelMessage.ToolAnswered).copy(result = result)
        }
    }

    private suspend fun FlowCollector<ReplyText>.runAll(calls: List<ModelEvent.ToolCall>): Boolean {
        val answers = mutableListOf<Answering>()
        val carBefore = tools.car()
        try {
            return coroutineScope { sayOutcomes(calls, calls.mapTo(answers) { call -> answering(call) }, carBefore) }
        } catch (cutOff: Exception) {
            answers.mapNotNull { it.consult }.filterNot { it.finished }.forEach { consult.cancelled() }
            throw cutOff
        }
    }

    private suspend fun FlowCollector<ReplyText>.sayOutcomes(calls: List<ModelEvent.ToolCall>, answers: List<Answering>, carBefore: CarSnapshot): Boolean {
        val mayCheckIn = !spokeThisRound && !checkedInThisTurn
        when {
            answers.any { it.consult != null } -> checkIn(OttoBrief.LOOKING_INTO_IT)
            mayCheckIn && withTimeoutOrNull(CHECK_IN_AFTER) { answers.map { it.outcome }.awaitAll() } == null -> checkIn(OttoBrief.CHECKING_THE_CAR)
        }
        val answered = calls.zip(answers).map { (call, answering) ->
            answering.outcome.await().also { conversation += ModelMessage.ToolAnswered(call.name, it.result) } to conversation.lastIndex
        }
        val outcomes = answered.map { it.first }
        val lastSaveAt = answered.lastOrNull { it.first is ToolOutcome.Saved }?.second
        val spoken = outcomes.filterIsInstance<ToolOutcome.Spoken>().firstOrNull()
        if (spoken != null) {
            lastSaveAt?.let { confirmBeside(outcomes.filterIsInstance<ToolOutcome.Saved>(), carBefore, it) }
            speak(spoken.line)
            if (spoken is ToolOutcome.Offer) consult.offered(userTurns, spoken.ground)
            if (spoken is ToolOutcome.ReadBack) feedback.readBack(userTurns, spoken.feedback)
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

    private fun CoroutineScope.answering(call: ModelEvent.ToolCall): Answering {
        timer.toolCalled(call)
        return when (call.name) {
            OttoTool.Consult.toolName -> consultAnswering(call)
            OttoTool.SendFeedback.toolName -> Answering(CompletableDeferred(feedback.admit(call, userTurns, userSaid)))
            else -> Answering(async { outcomeOf(answerOf(call, VendorWait.Tool) { tools.run(call, issues) }) })
        }
    }

    private fun CoroutineScope.consultAnswering(call: ModelEvent.ToolCall): Answering =
        when (val gate = consult.admit(ottoSpokeThisTurn, userTurns, userSaid)) {
            is ConsultGate.Eligible -> consulting(call, gate.why)
            is ConsultGate.OfferInstead -> Answering(CompletableDeferred(ToolOutcome.Offer(gate.ground)))
            is ConsultGate.Refused -> Answering(CompletableDeferred(ToolOutcome.Told(gate.reason.told)))
        }

    private fun outcomeOf(answer: ToolAnswer): ToolOutcome = when (answer) {
        is ToolAnswer.Told -> ToolOutcome.Told(answer.told)
        is ToolAnswer.Saved -> ToolOutcome.Saved(answer.told, answer.save)
    }

    private fun CoroutineScope.consulting(call: ModelEvent.ToolCall, why: ConsultWhy): Answering {
        val running = RunningConsult()
        val outcome = async {
            try {
                answerOf(call, VendorWait.Consult) { consult.run(call, why) }
            } finally {
                running.finished = isActive
            }
        }
        return Answering(outcome, running)
    }

    private suspend fun <T : Any> answerOf(call: ModelEvent.ToolCall, wait: VendorWait, run: suspend () -> T): T {
        val started = timer.stopwatch()
        val result = timer.within(wait) { run() }
        issues.want(tools.car())
        timer.toolRan(call.name, started)
        return result
    }

    private class Answering(val outcome: Deferred<ToolOutcome>, val consult: RunningConsult? = null)

    private class RunningConsult {
        var finished = false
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
        internal val CHECK_IN_AFTER = 300.milliseconds
        private const val LINE_BREAK = "\n"
    }
}
