package app.otto.voice

internal object ConversationTidy {
    fun before(next: ModelMessage.FromUser, conversation: MutableList<ModelMessage>, ottoSpoke: Boolean) {
        answerCutOffToolCalls(conversation)
        forgetPhotoBytes(next, conversation, ottoSpoke)
    }

    fun settle(asked: String, result: String, conversation: MutableList<ModelMessage>) {
        conversation.indices.filter { (conversation[it] as? ModelMessage.ToolAnswered)?.result == asked }.forEach {
            conversation[it] = (conversation[it] as ModelMessage.ToolAnswered).copy(result = result)
        }
    }

    private fun forgetPhotoBytes(next: ModelMessage.FromUser, conversation: MutableList<ModelMessage>, ottoSpoke: Boolean) {
        val unanswered = conversation.lastIndex.takeIf { conversation.lastOrNull() is ModelMessage.UserShowed && !ottoSpoke && next !is ModelMessage.UserShowed }
        conversation.indices.filter { it != unanswered && conversation[it] is ModelMessage.UserShowed }.forEach {
            conversation[it] = ModelMessage.UserSaid(OttoBrief.PHOTO_SHOWN_EARLIER)
        }
    }

    private fun answerCutOffToolCalls(conversation: MutableList<ModelMessage>) {
        val answered = conversation.count { it is ModelMessage.ToolAnswered }
        val cutOff = conversation.filterIsInstance<ModelMessage.ToolCalled>().drop(answered)
        conversation += cutOff.map { ModelMessage.ToolAnswered(it.call.name, OttoBrief.TOOL_GAVE_NO_ANSWER) }
    }
}
