package app.otto.gemini

import app.otto.model.Units
import app.otto.voice.LanguageModel
import app.otto.voice.ModelEvent
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.Memory
import kotlin.concurrent.Volatile
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

@OptIn(ExperimentalUuidApi::class)
class GeminiLanguageModel(private val gemini: GeminiStream, private val units: Units) : LanguageModel {
    private val call = Uuid.random().toString()

    init {
        gemini.startTurn(GeminiTurn(turn(questions = 1)))
    }

    @Volatile
    private var memory: Memory? = null
    private val lock = SynchronizedObject()
    private val signatures = mutableMapOf<Int, String>()

    override suspend fun warmUp(memory: Memory) {
        this.memory = memory
        gemini.warmUp()
    }

    override fun stream(request: ModelRequest): Flow<ModelEvent> {
        val remembered = checkNotNull(memory) { "the model was asked before it warmed up" }
        val turn = turnOf(request.conversation)
        val known = synchronized(lock) { signatures.toMap() }
        val firstNewCall = request.conversation.count { it is ModelMessage.ToolCalled }
        return flow {
            val body = GeminiTextRequest.body(request, remembered.recall(), known, units)
            synchronized(lock) { signatures.keys.removeAll { it >= firstNewCall } }
            var nextCall = firstNewCall
            gemini.startTurn(turn)
            gemini.events(GeminiTextRequest.MODEL, body).collect { event ->
                val events = GeminiTextEvents.of(event)
                GeminiTextEvents.callSignatures(event).forEach { signature ->
                    signature?.let { synchronized(lock) { signatures[nextCall] = it } }
                    nextCall += 1
                }
                events.forEach { emit(it) }
            }
        }
    }

    private fun turnOf(conversation: List<ModelMessage>): GeminiTurn {
        val asked = conversation.filterIsInstance<ModelMessage.FromUser>()
        val alerts = asked.count { GeminiTurn.Kind.of(it) == GeminiTurn.Kind.Alert }
        return when (val kind = GeminiTurn.Kind.of(asked.lastOrNull())) {
            GeminiTurn.Kind.User -> GeminiTurn(turn(asked.size - alerts), kind)
            GeminiTurn.Kind.Alert -> GeminiTurn("$call-alert-$alerts", kind)
            GeminiTurn.Kind.Distil -> error("a call turn is never a distil")
        }
    }

    private fun turn(questions: Int): String = "$call-$questions"
}
