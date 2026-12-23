package app.otto.voice

internal enum class ForgetTarget(val wire: String) {
    Note("note"),
    AllNotes("all_notes"),
    PastCall("past_call"),
    AllPastCalls("all_past_calls"),
    PutBack("put_back"),
}

internal object ForgetArguments {
    const val WHAT = "what"
    private const val NUMBER = "number"

    val parameters: List<ToolParameter> = listOf(
        ToolParameter(WHAT, ParameterType.OneOf(ForgetTarget.entries.map { it.wire }), "What to forget or delete. put_back restores the note just forgotten."),
        ToolParameter(NUMBER, ParameterType.Integer, "For note or past_call, its number in the list this tool gives. Leave it out to get the list.", required = false),
    )

    fun target(arguments: Map<String, String>): ForgetTarget? = ForgetTarget.entries.firstOrNull { it.wire == arguments[WHAT] }

    fun number(arguments: Map<String, String>): Int? = arguments[NUMBER]?.toDoubleOrNull()?.toInt()
}
