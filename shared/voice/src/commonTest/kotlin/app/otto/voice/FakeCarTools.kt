package app.otto.voice

import kotlinx.coroutines.delay

class FakeCarTools(private val results: Map<String, String>, private val takesMs: Long = 12) : CarTools {
    val ran = mutableListOf<ModelEvent.ToolCall>()

    override suspend fun run(call: ModelEvent.ToolCall): String {
        ran += call
        delay(takesMs)
        return results.getValue(call.name)
    }
}
