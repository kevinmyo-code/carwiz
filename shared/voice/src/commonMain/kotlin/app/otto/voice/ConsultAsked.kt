package app.otto.voice

data class ConsultAsked(val acceptedOffer: Boolean, val pushback: Boolean, val question: String) {
    companion object {
        private const val ACCEPTED_OFFER = "accepted_offer"
        private const val PUSHBACK = "pushback"
        private const val QUESTION = "question"

        val parameters = listOf(
            ToolParameter(ACCEPTED_OFFER, ParameterType.YesNo, "True only when this tool told you to offer a deeper look on your last turn and the user said yes."),
            ToolParameter(PUSHBACK, ParameterType.YesNo, "True when the user pushed back on your answer, such as asking whether you are sure."),
            ToolParameter(QUESTION, ParameterType.Text, "The user's question in one sentence, in their words where you can."),
        )

        fun of(arguments: Map<String, String>) = ConsultAsked(
            acceptedOffer = arguments[ACCEPTED_OFFER] == "true",
            pushback = arguments[PUSHBACK] == "true",
            question = arguments[QUESTION].orEmpty().trim(),
        )
    }
}
