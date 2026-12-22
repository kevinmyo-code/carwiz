package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

class PlaybooksAhead(private val calls: List<ModelEvent.ToolCall>, private val lookUp: suspend (ModelEvent.ToolCall) -> LookedUp) {
    private val asking = Mutex()
    private var held: List<LookedUp>? = null

    suspend fun lookedUp(): List<LookedUp> = asking.withLock { held ?: atOnce().also { held = it } }

    private suspend fun atOnce(): List<LookedUp> = try {
        withTimeoutOrNull(AT_ONCE) { calls.map { lookUp(it) } }.orEmpty()
    } catch (_: VendorTrouble) {
        emptyList()
    }

    suspend fun messages(): List<ModelMessage> = lookedUp().let { all ->
        all.map { ModelMessage.ToolCalled(it.call) } + all.map { ModelMessage.ToolAnswered(it.call.name, it.answer.told) }
    }

    class LookedUp(val call: ModelEvent.ToolCall, val answer: ToolAnswer, val took: Duration)

    companion object {
        val AT_ONCE = 100.milliseconds
        val None = PlaybooksAhead(emptyList()) { error("there is nothing to look up") }
    }
}
