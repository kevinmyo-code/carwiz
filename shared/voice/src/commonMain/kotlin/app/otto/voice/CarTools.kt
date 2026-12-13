package app.otto.voice

interface CarTools {
    fun car(): CarSnapshot

    suspend fun run(call: ModelEvent.ToolCall): String
}
