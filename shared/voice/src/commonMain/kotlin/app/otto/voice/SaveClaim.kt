package app.otto.voice

internal object SaveClaim {
    val NOTHING_SAVED = ModelMessage.AppRan(
        "The app saved nothing: your reply says you saved or noted something, but you called no tool. If the user gave a car " +
            "detail or a service, call the tool that saves it now and say nothing more. If nothing needs saving, say nothing.",
    )

    private val CLAIM = Regex(
        "\\b(i('ve| have| will|'ll)?( (?!not\\b)\\w+){0,2}|(that|it)('s| is| has been)) (saved|noted|updated|logged|recorded|added|stored)\\b",
    )

    fun unbacked(conversation: List<ModelMessage>): Boolean {
        val turn = conversation.drop(conversation.indexOfLast { it is ModelMessage.FromUser } + 1)
        if (turn.any { it is ModelMessage.ToolCalled || it == NOTHING_SAVED }) return false
        val said = turn.filterIsInstance<ModelMessage.OttoSaid>().joinToString(" ") { it.text }.lowercase().replace('\u2019', '\'')
        return CLAIM.containsMatchIn(said)
    }
}
