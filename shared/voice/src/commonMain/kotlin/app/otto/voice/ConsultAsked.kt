package app.otto.voice

data class ConsultAsked(val ask: ConsultAsk?, val pushback: Boolean, val question: String) {
    companion object {
        private const val ASK = "ask"
        private const val PUSHBACK = "pushback"
        private const val QUESTION = "question"

        val parameters = listOf(
            ToolParameter(
                ASK,
                ParameterType.OneOf(ConsultAsk.entries.map { it.wire }),
                "How the user asked: ${ConsultAsk.DeeperLook.wire} when the user asked in their own words for a deeper look, " +
                    "or ${ConsultAsk.AcceptedOffer.wire} when the user said yes to your offer of one.",
            ),
            ToolParameter(PUSHBACK, ParameterType.YesNo, "True when the user pushed back on your answer, such as asking whether you are sure."),
            ToolParameter(QUESTION, ParameterType.Text, "The user's question in one sentence, in their words where you can."),
        )

        fun of(arguments: Map<String, String>) = ConsultAsked(
            ask = ConsultAsk.entries.firstOrNull { it.wire == arguments[ASK] },
            pushback = arguments[PUSHBACK] == "true",
            question = arguments[QUESTION].orEmpty().trim(),
        )
    }
}
