package app.otto.voice

internal class Wording(private val opener: String?, private val alone: ((String) -> String)? = null, private val body: (String) -> String) {
    fun said(fill: String, opened: Boolean): String =
        if (opened && opener != null) "$opener, ${body(fill)}" else (alone ?: body)(fill).replaceFirstChar(Char::uppercaseChar)
}

internal enum class SaveLine(val wordings: List<Wording>) {
    FirstCar(
        listOf(
            Wording("Nice") { "your $it is in the garage." },
            Wording("Okay") { "your $it is in the garage." },
            Wording("All right") { "I've got your $it down." },
        ),
    ),
    Details(
        listOf(
            Wording("Got it", alone = { "$it, all saved." }) { "$it." },
            Wording("Okay") { "$it. That's saved." },
            Wording("Right") { "$it. I've got that down." },
        ),
    ),
    DetailsSkipped(
        listOf(
            Wording("No problem") { "we'll skip the $it." },
            Wording("That's fine") { "we'll leave the $it for now." },
            Wording("No worries") { "we can skip the $it." },
        ),
    ),
    ServiceLogged(
        listOf(
            Wording("Got it", alone = { "$it, all logged." }) { "$it." },
            Wording("Okay") { "$it. It's in the log." },
            Wording("Nice") { "$it. That's in the log." },
        ),
    ),
    ServiceSkipped(
        listOf(
            Wording("No problem") { "I'll skip the $it." },
            Wording("That's fine") { "we'll leave the $it out." },
            Wording("No worries") { "I'll skip the $it for now." },
        ),
    ),
    CloseOut(
        listOf(
            Wording(null) { "That's all I need. What's going on with the car?" },
            Wording(null) { "That's all I need. So, what's it doing?" },
            Wording(null) { "That's all I need. What can I help you with?" },
        ),
    ),
}
