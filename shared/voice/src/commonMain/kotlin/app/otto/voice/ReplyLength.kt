package app.otto.voice

enum class ReplyLength(val note: String, internal val stopAfterWords: Int?) {
    Short(
        "Answer the way a friend would on the phone: one or two short sentences, about 20 words, then stop. If the user told you how " +
            "they feel or what they plan, react to that first, in a few words. When a rule above gives this answer its own length, follow " +
            "that rule instead.",
        35,
    ),
    Told(
        "Tell the user the part that matters most, the way a friend would on the phone: two or three short sentences, about 35 words, " +
            "then stop. They can ask for the rest. When a rule or the tool's answer gives its own length, follow that instead.",
        60,
    ),
    Full(
        "The user wants more this time. Give up to five short sentences, about 70 words in all, one step or one point in each, in the " +
            "order they need them.",
        null,
    ),
    ;

    companion object {
        fun of(conversation: List<ModelMessage>): ReplyLength? {
            val askedAt = conversation.indexOfLast { it is ModelMessage.FromUser }
            val asked = conversation.getOrNull(askedAt) ?: return null
            val since = conversation.drop(askedAt + 1)
            return when {
                asked is ModelMessage.AppNoticed -> null
                since.lastOrNull()?.let(ToolClaim::isCorrection) == true -> null
                asked is ModelMessage.UserSaid && AskedForMore.heardIn(asked.text, conversation.take(askedAt)) -> Full
                since.any(ConsultReport::answeredIn) -> Full
                since.any(::leavesOttoToTellIt) -> Told
                since.any { it is ModelMessage.ToolAnswered } -> null
                conversation.any { it is ModelMessage.UserShowed } -> Told
                else -> Short
            }
        }

        private fun leavesOttoToTellIt(message: ModelMessage): Boolean = when (message) {
            is ModelMessage.AppRan -> !ToolClaim.isCorrection(message)
            is ModelMessage.ToolAnswered -> message.told == null && message.result != ToolsBackNotice.STILL_RUNNING
            else -> false
        }
    }
}
