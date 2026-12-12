package app.otto.voice.gemini

import app.otto.model.Units
import app.otto.voice.LanguageModel
import app.otto.voice.ModelEvent
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.Recall
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class GeminiLanguageModel(private val gemini: GeminiStream, private val units: Units) : LanguageModel {
    private val call = UUID.randomUUID().toString()

    @Volatile
    private var recall: Recall? = null
    private var asked: ModelMessage? = null
    private var turns = 0
    private val signatures = ConcurrentHashMap<Int, String>()

    override suspend fun warmUp(recall: Recall) {
        this.recall = recall
        gemini.warmUp()
    }

    override fun stream(request: ModelRequest): Flow<ModelEvent> {
        val remembered = checkNotNull(recall) { "the model was asked before it warmed up" }
        val turn = turnOf(request.conversation)
        val body = GeminiTextRequest.body(request, remembered, signatures.toMap(), units)
        val firstNewCall = request.conversation.count { it is ModelMessage.ToolCalled }
        return flow {
            signatures.keys.removeAll { it >= firstNewCall }
            var nextCall = firstNewCall
            gemini.startTurn(turn)
            gemini.events(GeminiTextRequest.MODEL, body).collect { event ->
                val events = GeminiTextEvents.of(event)
                GeminiTextEvents.callSignatures(event).forEach { signature ->
                    signature?.let { signatures[nextCall] = it }
                    nextCall += 1
                }
                events.forEach { emit(it) }
            }
        }
    }

    private fun turnOf(conversation: List<ModelMessage>): String = synchronized(this) {
        val latest = conversation.lastOrNull { it is ModelMessage.FromUser }
        if (latest !== asked) {
            asked = latest
            turns += 1
        }
        "$call-$turns"
    }
}
