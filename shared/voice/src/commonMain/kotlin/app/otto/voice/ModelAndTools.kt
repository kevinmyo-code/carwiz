package app.otto.voice

import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withTimeoutOrNull

class ModelAndTools(
    private val model: LanguageModel,
    private val tools: CarTools,
    private val issues: KnownIssues,
    private val timer: TurnTimer,
) : Answerer {
    private val conversation = mutableListOf<ModelMessage>()
    private var ottoSpokeThisTurn = false
    private var ottoSpokeThisRound = false
    private var checkedInThisTurn = false

    override suspend fun warmUp(recall: Recall) = model.warmUp(recall)

    override fun opening(): Opening = OpeningQuestion.opening(tools.car())

    override fun asked(question: String) {
        conversation += ModelMessage.OttoSaid(question)
    }

    override fun speculate(scope: CoroutineScope, guess: ModelMessage.UserSaid): Speculation {
        tidyConversation()
        return Speculation.start(scope, model, ModelRequest(tools.car(), tools.adapter(), conversation + guess), timer)
    }

    override fun answer(turn: ModelMessage.FromUser, speculation: Speculation?): Flow<String> = flow {
        tidyConversation()
        conversation += turn
        ottoSpokeThisTurn = false
        checkedInThisTurn = false
        for (round in 1..MAX_ROUNDS) {
            val calls = round(round, toolsAllowed = round < MAX_ROUNDS, speculation.takeIf { round == 1 })
            if (calls.isEmpty()) return@flow
            conversation += calls.map { ModelMessage.ToolCalled(it) }
            runAll(calls)
        }
    }

    private suspend fun FlowCollector<String>.round(round: Int, toolsAllowed: Boolean, speculation: Speculation?): List<ModelEvent.ToolCall> {
        val sent = timer.stopwatch()
        var firstToken = true
        val said = StringBuilder()
        val calls = mutableListOf<ModelEvent.ToolCall>()
        val request = ModelRequest(tools.car(), tools.adapter(), conversation.toList(), toolsAllowed)
        (speculation?.take(request) ?: model.stream(request).also { timer.modelRequested() }).refusingToolCallsUnless(toolsAllowed).eachWithin(VendorWait.ModelFirstToken, VendorWait.ModelNextToken, timer).collect { event ->
            if (firstToken) timer.firstToken(round, sent)
            firstToken = false
            when (event) {
                is ModelEvent.Text -> {
                    ottoSpokeThisTurn = true
                    said.append(event.delta)
                    emit(event.delta)
                }
                is ModelEvent.ToolCall -> calls += event
            }
        }
        ottoSpokeThisRound = said.isNotEmpty()
        if (said.isNotEmpty()) conversation += ModelMessage.OttoSaid(said.toString())
        if (said.isNotEmpty() && calls.isNotEmpty()) emit(LINE_BREAK)
        return calls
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

    private suspend fun FlowCollector<String>.runAll(calls: List<ModelEvent.ToolCall>) = coroutineScope {
        val answers = calls.map { call -> async { answerOf(call) } }
        val mayCheckIn = !ottoSpokeThisRound && !checkedInThisTurn
        if (mayCheckIn && withTimeoutOrNull(CHECK_IN_AFTER) { answers.awaitAll() } == null) {
            ottoSpokeThisTurn = true
            checkedInThisTurn = true
            emit(OttoBrief.CHECKING_THE_CAR)
            emit(LINE_BREAK)
        }
        calls.zip(answers).forEach { (call, answer) -> conversation += ModelMessage.ToolAnswered(call.name, answer.await()) }
    }

    private suspend fun answerOf(call: ModelEvent.ToolCall): String {
        val started = timer.stopwatch()
        val result = timer.within(VendorWait.Tool) { tools.run(call, issues) }
        issues.want(tools.car())
        timer.toolRan(call.name, started)
        return result
    }

    private fun Flow<ModelEvent>.refusingToolCallsUnless(allowed: Boolean): Flow<ModelEvent> =
        if (allowed) this else onEach { if (it is ModelEvent.ToolCall) throw ToolCallNotAllowed(it.name) }

    private class ToolCallNotAllowed(tool: String) : Exception("the model called $tool after it was told to answer without tools")

    companion object {
        const val MAX_ROUNDS = 3
        private val CHECK_IN_AFTER = 300.milliseconds
        private const val LINE_BREAK = "\n"
    }
}
