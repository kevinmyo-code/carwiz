package app.otto.voice

sealed interface PromptTurn {
    data class Note(val text: String) : PromptTurn

    data class Said(val message: ModelMessage) : PromptTurn
}

object ModelPrompt {
    const val MAX_OUTPUT_TOKENS = 800

    fun turns(request: ModelRequest): List<PromptTurn> {
        val conversation = request.conversation.map(PromptTurn::Said)
        val afterLatestUserMessage = request.conversation.indexOfLast { it is ModelMessage.FromUser } + 1
        val notes = listOfNotNull(request.live.text, request.cue?.line).map(PromptTurn::Note)
        return listOf(PromptTurn.Note(request.facts)) + conversation.take(afterLatestUserMessage) + notes + conversation.drop(afterLatestUserMessage)
    }
}
