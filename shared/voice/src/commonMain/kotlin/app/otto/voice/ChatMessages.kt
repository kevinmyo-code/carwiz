package app.otto.voice

object ChatMessages {
    fun of(turns: List<PromptTurn>, toolBlocks: Boolean): List<ChatMessage> {
        val drafts = mutableListOf<Draft>()
        var calls = 0
        var answers = 0
        var askedAt = -1
        for (turn in turns) {
            when (turn) {
                is PromptTurn.Note -> drafts.say(ChatRole.User, turn.text)
                is PromptTurn.Said -> when (val said = turn.message) {
                    is ModelMessage.UserSaid -> drafts.say(ChatRole.User, said.text)
                    is ModelMessage.UserShowed -> drafts.add(ChatRole.User, ChatBlock.Picture(said.photo))
                    is ModelMessage.AppNoticed -> drafts.say(ChatRole.User, said.text)
                    is ModelMessage.AppRan -> drafts.say(ChatRole.User, said.text)
                    is ModelMessage.OttoSaid -> drafts.say(ChatRole.Assistant, said.text)
                    is ModelMessage.ToolCalled -> drafts.add(ChatRole.Assistant, if (toolBlocks) ChatBlock.ToolUse(toolUseId(calls++), said.call) else ChatBlock.Words(called(said.call)))
                    is ModelMessage.ToolAnswered -> drafts.add(ChatRole.User, if (toolBlocks) ChatBlock.ToolResult(toolUseId(answers++), said.result, said.note) else ChatBlock.Words(answered(said)))
                }.also { if (turn.message is ModelMessage.FromUser) askedAt = drafts.lastIndex }
            }
        }
        drafts.getOrNull(askedAt - 1)?.blocks?.add(ChatBlock.CachePoint)
        return drafts.map { draft -> ChatMessage(draft.role, draft.blocks.sortedBy { if (it is ChatBlock.ToolResult) 0 else 1 }) }
    }

    private class Draft(val role: ChatRole, val blocks: MutableList<ChatBlock>)

    private fun toolUseId(n: Int) = "call_$n"

    private fun MutableList<Draft>.add(role: ChatRole, block: ChatBlock) {
        val last = lastOrNull()
        if (last?.role == role) last.blocks += block else add(Draft(role, mutableListOf(block)))
    }

    private fun MutableList<Draft>.say(role: ChatRole, words: String) {
        val blocks = lastOrNull()?.takeIf { it.role == role }?.blocks
        val earlier = blocks?.lastOrNull() as? ChatBlock.Words
        when {
            earlier != null -> blocks[blocks.lastIndex] = ChatBlock.Words(earlier.text + joiner(role) + words)
            words.isNotBlank() -> add(role, ChatBlock.Words(words))
        }
    }

    private fun joiner(role: ChatRole): String = when (role) {
        ChatRole.User -> "\n\n"
        ChatRole.Assistant -> ""
    }

    private fun called(call: ModelEvent.ToolCall): String {
        val arguments = call.arguments.entries.joinToString(", ") { (name, value) -> "$name=$value" }
        return if (arguments.isEmpty()) "(called ${call.name})" else "(called ${call.name} with $arguments)"
    }

    private fun answered(answered: ModelMessage.ToolAnswered): String =
        listOfNotNull("(${answered.tool} returned) ${answered.result}", answered.note).joinToString("\n")
}
