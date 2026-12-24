package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

class LookUpsAhead(private val calls: List<ModelEvent.ToolCall>, private val lookUp: suspend (ModelEvent.ToolCall) -> LookedUp) {
    private val asking = Mutex()
    private var held: List<LookedUp>? = null

    suspend fun lookedUp(): List<LookedUp> = asking.withLock { held ?: atOnce().also { held = it } }

    private suspend fun atOnce(): List<LookedUp> {
        val inTime = mutableListOf<LookedUp>()
        withTimeoutOrNull(AT_ONCE) { calls.forEach { call -> found(call)?.let { inTime += it } } }
        return inTime
    }

    private suspend fun found(call: ModelEvent.ToolCall): LookedUp? = try {
        lookUp(call)
    } catch (_: VendorTrouble) {
        null
    }

    suspend fun messages(): List<ModelMessage> = lookedUp().let { all ->
        all.map { ModelMessage.ToolCalled(it.call) } + all.map { ModelMessage.ToolAnswered(it.call.name, it.answer.told) }
    }

    class LookedUp(val call: ModelEvent.ToolCall, val answer: ToolAnswer, val took: Duration)

    companion object {
        val AT_ONCE = 100.milliseconds
        val TOOL_NAMES: Set<String> = (AskedLookUp.entries.map { it.tool } + OttoTool.CodePlaybook).map { it.toolName }.toSet()
        val None = LookUpsAhead(emptyList()) { error("there is nothing to look up") }
    }
}
