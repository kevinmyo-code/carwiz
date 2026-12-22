package app.otto.sims

import app.otto.voice.LanguageModel
import app.otto.voice.ModelEvent
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onEach

class RecordedModel(private val model: LanguageModel) : LanguageModel by model {
    private val calls = mutableListOf<SimToolCall>()
    private var answers = emptyList<String>()
    private var answersBefore = 0
    private var toldBack = emptyList<String>()
    private var toldBackBefore = 0
    private var firstAsk: ModelRequest? = null

    fun turnStarted() = synchronized(this) {
        calls.clear()
        answersBefore = answers.size
        toldBackBefore = toldBack.size
        firstAsk = null
    }

    fun calls(): List<SimToolCall> = synchronized(this) { calls.toList() }

    fun answers(): List<String> = synchronized(this) { answers.drop(answersBefore) }

    fun toldBack(): List<String> = synchronized(this) { toldBack.drop(toldBackBefore) }

    fun facts(): String = synchronized(this) { firstAsk?.facts.orEmpty() }

    fun ottoSaidBeforeTurn(): List<String> = synchronized(this) { firstAsk?.conversation.orEmpty().filterIsInstance<ModelMessage.OttoSaid>().map { it.text } }

    override fun stream(request: ModelRequest): Flow<ModelEvent> {
        val told = request.conversation.filterIsInstance<ModelMessage.ToolAnswered>().map { "${it.tool}: ${it.result}" }
        val back = request.conversation.filterIsInstance<ModelMessage.AppRan>().flatMap { ran -> BACK_LINE.findAll(ran.text).map { it.groupValues[1] } }
        synchronized(this) {
            if (told.size >= answers.size) answers = told
            if (back.size >= toldBack.size) toldBack = back
            if (firstAsk == null) calls += calledAhead(request)
            if (firstAsk == null) firstAsk = request
        }
        return model.stream(request).onEach { event ->
            if (event is ModelEvent.ToolCall) synchronized(this) { calls += SimToolCall(event.name, event.arguments) }
        }
    }

    private fun calledAhead(request: ModelRequest) =
        request.conversation.takeLastWhile { it !is ModelMessage.FromUser }.filterIsInstance<ModelMessage.ToolCalled>().map { SimToolCall(it.call.name, it.call.arguments) }

    private companion object {
        val BACK_LINE = Regex("""^- ([a-z_]+), asked""", RegexOption.MULTILINE)
    }
}
