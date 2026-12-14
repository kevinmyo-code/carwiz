package app.otto.voice

interface CarTools {
    fun car(): CarSnapshot

    fun adapter(): AdapterSeen

    fun live(): LiveWindow

    suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer

    suspend fun quickCheckOffered()
}
