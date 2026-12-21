package app.otto.voice

internal object PlaybookCalls {
    private const val MOST_AT_ONCE = 3

    fun due(cue: UserCue?, said: String, before: List<ModelMessage>, car: CarSnapshot): List<ModelEvent.ToolCall> = when (cue) {
        UserCue.CodesAsked -> codesAsked(said, car).map(::lookUp)
        UserCue.TestDone -> lastLookUp(before)
        else -> emptyList()
    }.takeIf { it.size <= MOST_AT_ONCE }.orEmpty()

    private fun codesAsked(said: String, car: CarSnapshot): List<String> {
        val onCar = (car as? CarSnapshot.Scanned)?.codes.orEmpty().map { it.code }.distinct()
        val named = CodeMention.codesIn(said)
        return when {
            named.isEmpty() -> onCar
            onCar.containsAll(named) -> named
            else -> emptyList()
        }
    }

    private fun lastLookUp(before: List<ModelMessage>): List<ModelEvent.ToolCall> =
        before.map(::lookUpIn).dropLastWhile { it == null }.takeLastWhile { it != null }.filterNotNull().distinct()

    private fun lookUpIn(message: ModelMessage): ModelEvent.ToolCall? =
        (message as? ModelMessage.ToolCalled)?.call?.takeIf { it.name == OttoTool.CodePlaybook.toolName }

    private fun lookUp(code: String) = ModelEvent.ToolCall(OttoTool.CodePlaybook.toolName, mapOf(OttoTool.CODE_ARGUMENT to code))
}
