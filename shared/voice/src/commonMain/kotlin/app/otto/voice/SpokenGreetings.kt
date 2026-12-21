package app.otto.voice

object SpokenGreetings {
    const val INTRODUCTION = "Hi, I'm Otto, your mechanic on call. Ask me about warning lights, trouble codes, odd noises, or when service is due. " +
        "You can talk, type, or send me a photo."

    val pickups: List<String> = listOf(
        "Hi, this is Otto.",
        "Otto here.",
        "Hi, Otto speaking.",
        "Hi, this is Otto. How can I help?",
        "Otto here. What can I do for you?",
        "Hi, Otto speaking. What's going on with the car?",
    )

    private val carFollowUps: List<(String) -> String> = listOf(
        { car -> "How's $car doing?" },
        { car -> "What's going on with $car?" },
    )

    fun pickups(followUpComing: Boolean): List<String> = if (followUpComing) pickups.filterNot(::asks) else pickups

    fun followUps(opening: Opening): List<String> = when (opening) {
        is Opening.OttoAsks -> listOf(opening.question)
        is Opening.UserLeads -> questions(opening).map { question -> opening.name?.let { "Hey $it. $question" } ?: question }
    }

    private fun questions(opening: Opening.UserLeads): List<String> =
        opening.followUp?.let(::listOf) ?: opening.car?.takeIf(String::isNotBlank)?.let { car -> carFollowUps.map { it(car) } }.orEmpty()

    fun asks(words: String): Boolean = words.trimEnd().endsWith(QUESTION)

    private const val QUESTION = '?'
}
