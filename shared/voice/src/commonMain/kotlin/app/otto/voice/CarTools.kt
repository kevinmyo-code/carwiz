package app.otto.voice

fun interface CarTools {
    suspend fun run(call: ModelEvent.ToolCall): String
}
