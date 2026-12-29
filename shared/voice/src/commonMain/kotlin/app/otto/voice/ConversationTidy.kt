package app.otto.voice

internal object ConversationTidy {
    fun before(next: ModelMessage.FromUser, conversation: MutableList<ModelMessage>, ottoSpoke: Boolean) {
        answerCutOffToolCalls(conversation)
        forgetPhotoBytes(next, conversation, ottoSpoke)
    }

    fun unanswered(question: YesQuestion, conversation: MutableList<ModelMessage>) {
        settle(answersSaying(question.asked, conversation), question.unanswered, conversation)
    }

    fun underWay(question: YesQuestion, conversation: MutableList<ModelMessage>): List<ModelMessage.ToolAnswered> {
        val waiting = answersSaying(question.asked, conversation).ifEmpty { answersSaying(question.unanswered, conversation).takeLast(1) }
        return settle(waiting, question.underWay, conversation)
    }

    fun settle(waiting: List<ModelMessage.ToolAnswered>, result: String, conversation: MutableList<ModelMessage>): List<ModelMessage.ToolAnswered> =
        conversation.indices.filter { at -> waiting.any { it === conversation[at] } }.map { at ->
            (conversation[at] as ModelMessage.ToolAnswered).copy(result = result).also { conversation[at] = it }
        }

    private fun answersSaying(result: String, conversation: List<ModelMessage>): List<ModelMessage.ToolAnswered> =
        conversation.filterIsInstance<ModelMessage.ToolAnswered>().filter { it.result == result }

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
