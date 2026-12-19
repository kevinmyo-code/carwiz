package app.otto.voice

object LivePrompts {
    const val PHOTO = "(the user showed this photo)"

    fun greet(words: String): String = "(The call just connected. Greet the user by saying exactly: \"$words\")"

    fun factsChanged(facts: String): String = "(The car facts changed. They are now:\n$facts)"

    fun callAgainOnYes(tool: OttoTool): String = " If the user says yes, call ${tool.toolName} again."
}
