package app.otto.voice

interface CarTools {
    fun car(): CarSnapshot

    fun adapter(): AdapterSeen

    suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): String
}
