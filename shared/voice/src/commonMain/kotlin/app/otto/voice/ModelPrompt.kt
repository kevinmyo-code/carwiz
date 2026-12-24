package app.otto.voice

sealed interface PromptTurn {
    data class Note(val text: String) : PromptTurn

    data class Said(val message: ModelMessage) : PromptTurn
}

object ModelPrompt {
    const val MAX_OUTPUT_TOKENS = 800
    const val PRIMER_OUTPUT_TOKENS = 1
    const val ANSWER_WITHOUT_TOOLS = "Answer in words now. Do not call a tool in this reply."

    val PRIMER: List<PromptTurn> = listOf(PromptTurn.Said(ModelMessage.UserSaid("Hi")))

    fun turns(request: ModelRequest): List<PromptTurn> {
        val conversation = request.conversation.map(PromptTurn::Said)
        val afterLatestUserMessage = request.conversation.indexOfLast { it is ModelMessage.FromUser } + 1
        val notes = listOfNotNull(request.live.text, request.cue?.line, request.hardCase?.let(OttoBrief::hardCaseOpen)).map(PromptTurn::Note)
        val toolsWithheld = listOfNotNull(ANSWER_WITHOUT_TOOLS.takeIf { request.toolUse == ToolUse.Withheld && request.tools.isNotEmpty() }).map(PromptTurn::Note)
        val length = listOfNotNull(ReplyLength.of(request.conversation)?.note).map(PromptTurn::Note)
        return listOf(PromptTurn.Note(request.facts)) + conversation.take(afterLatestUserMessage) + notes + conversation.drop(afterLatestUserMessage) + toolsWithheld + length
    }
}
