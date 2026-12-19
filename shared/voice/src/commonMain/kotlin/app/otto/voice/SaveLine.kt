package app.otto.voice

internal class Wording(private val opener: String?, private val body: (String) -> String) {
    fun said(fill: String, opened: Boolean): String {
        val words = body(fill)
        return if (opened && opener != null) "$opener, $words" else words.replaceFirstChar(Char::uppercaseChar)
    }
}

internal enum class SaveLine(val wordings: List<Wording>) {
    FirstCar(
        listOf(
            Wording(null) { "Added your $it to your garage." },
            Wording(null) { "your $it is in your garage now." },
            Wording(null) { "I've put your $it in your garage." },
        ),
    ),
    Details(
        listOf(
            Wording("Got it") { "saved your $it." },
            Wording("Okay") { "I've saved your $it." },
            Wording("Thanks") { "I've got your $it." },
        ),
    ),
    Odometer(
        listOf(
            Wording("Got it") { "$it." },
            Wording("Okay") { "$it it is." },
            Wording("Thanks") { "the odometer's at $it." },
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
            Wording(null) { "Logged your $it." },
            Wording("Got it") { "I've logged your $it." },
            Wording("Okay") { "I've saved your $it." },
        ),
    ),
    WorkLogged(
        listOf(
            Wording(null) { "Logged it: $it." },
            Wording("Got it") { "that's in your log: $it." },
            Wording("Okay") { "I've saved that to your log: $it." },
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
            Wording(null) { "That's all I need. What can I help you with?" },
            Wording(null) { "That's all I need. What's going on with the car?" },
            Wording(null) { "That's all I need. What can I do for you today?" },
        ),
    ),
}
