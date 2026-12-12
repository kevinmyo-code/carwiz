package app.otto.voice.gemini

import app.otto.voice.LanguageModel
import app.otto.voice.ModelEvent
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.Recall
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transform

class GeminiLanguageModel(private val gemini: GeminiStream) : LanguageModel {
    private val call = UUID.randomUUID().toString()

    @Volatile
    private var recall: Recall? = null

    override suspend fun warmUp(recall: Recall) {
        this.recall = recall
        gemini.warmUp()
    }

    override fun stream(request: ModelRequest): Flow<ModelEvent> {
        val remembered = checkNotNull(recall) { "the model was asked before it warmed up" }
        val turn = turnOf(request.conversation)
        return gemini.events(GeminiTextRequest.MODEL, GeminiTextRequest.body(request, remembered))
            .onStart { gemini.startTurn(turn) }
            .transform { event -> GeminiTextEvents.of(event).forEach { emit(it) } }
    }

    private fun turnOf(conversation: List<ModelMessage>): String = "$call-${conversation.count { it is ModelMessage.FromUser }}"
}
