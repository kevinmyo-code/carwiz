package app.otto.voice

data class ConsultAsked(val question: String) {
    companion object {
        private const val QUESTION = "question"

        val parameters = listOf(
            ToolParameter(QUESTION, ParameterType.Text, "The user's question in one sentence, in their words where you can."),
        )

        fun of(arguments: Map<String, String>) = ConsultAsked(question = ReportVin.masked(arguments[QUESTION].orEmpty().trim()))
    }
}
