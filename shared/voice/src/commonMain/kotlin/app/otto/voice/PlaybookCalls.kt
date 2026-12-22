package app.otto.voice

internal object PlaybookCalls {
    private const val MOST_AT_ONCE = 3

    private val CAUSE_OR_FIX_ASKED = Regex(
        "\\b(caus(e|es|ed|ing)|why|fix(es|ed|ing)?|repair(s|ed)?|replac(e|ing)|cost|how much|what now|next step|find out|" +
            "what (do|should|can|could) (we|i|you) (do|check)|how (do|can|should|would) (we|i|you) (find|check|test|tell|know|figure|solve))\\b",
    )
    private val RESULT_ASKED = Regex("\\b(what (does|did|do) (it|that|you|the test) (show|say|find|see)|how (does|did) (it|that) (look|go))\\b")

    fun due(cue: UserCue?, said: String, before: List<ModelMessage>, car: CarSnapshot): List<ModelEvent.ToolCall> = when (cue) {
        UserCue.CodesAsked -> codesAsked(said, car).map(::lookUp)
        UserCue.TestDone -> lastLookUp(before)
        UserCue.Swearing, null -> followUp(UserCues.wordsOf(said), before, car)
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

    private fun followUp(words: String, before: List<ModelMessage>, car: CarSnapshot): List<ModelEvent.ToolCall> = when {
        CAUSE_OR_FIX_ASKED.containsMatchIn(words) -> CodeMention.named(ottosLastReply(before), car).map { lookUp(it.code) }
        RESULT_ASKED.containsMatchIn(words) -> lastLookUp(before)
        else -> emptyList()
    }

    private fun ottosLastReply(before: List<ModelMessage>): String =
        before.dropLastWhile { UserCues.ottoWords(it) == null }.takeLastWhile { it !is ModelMessage.FromUser }.mapNotNull(UserCues::ottoWords).joinToString(" ")

    private fun lastLookUp(before: List<ModelMessage>): List<ModelEvent.ToolCall> =
        before.map(::lookUpIn).dropLastWhile { it == null }.takeLastWhile { it != null }.filterNotNull().distinct()

    private fun lookUpIn(message: ModelMessage): ModelEvent.ToolCall? =
        (message as? ModelMessage.ToolCalled)?.call?.takeIf { it.name == OttoTool.CodePlaybook.toolName }

    private fun lookUp(code: String) = ModelEvent.ToolCall(OttoTool.CodePlaybook.toolName, mapOf(OttoTool.CODE_ARGUMENT to code))
}
