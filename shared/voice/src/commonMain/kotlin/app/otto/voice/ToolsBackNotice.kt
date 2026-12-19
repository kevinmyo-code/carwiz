package app.otto.voice

internal object ToolsBackNotice {
    const val STILL_RUNNING = "(still running in the background. The app gives you its result on a later turn. Tell the user you're on it " +
        "and they can keep talking. Never state, guess, or hint at its result.)"
    const val UNPROMPTED = "(The user said nothing. A lookup you started earlier came back, and its result follows. Tell the user in one or " +
        "two short sentences, leading with the fact. Do not ask a question.)"
    const val FAILED = "It failed. Tell the user you couldn't get it."

    fun beforeAnswer(back: List<ToolBack>, car: String?) = ModelMessage.AppRan(
        "${facts(back, car)}\nTell the user this first in a sentence or two, starting with \"by the way\", then answer what they just said.",
    )

    fun unprompted(back: List<ToolBack>, car: String?) = ModelMessage.AppRan(facts(back, car))

    private fun facts(back: List<ToolBack>, car: String?): String =
        "(A lookup you started earlier came back:\n${back.joinToString("\n") { line(it, car) }})"

    private fun line(back: ToolBack, car: String?): String {
        val asked = back.asked?.let { " when the user said \"$it\"" }.orEmpty()
        val about = back.car?.takeIf { it != car }?.let { " It was about the $it, not the car this call is on now." }.orEmpty()
        val result = when (back.came) {
            is ToolCame.Answer -> back.came.result
            ToolCame.Failed -> FAILED
        }
        return "- ${back.tool}, asked$asked.$about $result"
    }
}
