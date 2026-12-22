package app.otto.voice

object SpokenGreetings {
    const val INTRODUCTION = "Hi, I'm Otto, your mechanic on call. Ask me about warning lights, trouble codes, odd noises, or when service is due. " +
        "You can talk, type, or send me a photo."

    val pickups: List<String> = listOf(
        "Hey, it's Otto.",
        "Otto here.",
        "Hey, this is Otto.",
        "Hey, it's Otto. What's up?",
        "Otto here. What's going on?",
        "Hey, Otto here. How's the car?",
    )

    private val carFollowUps: List<(String) -> String> = listOf(
        { car -> "How's $car doing?" },
        { car -> "What's going on with $car?" },
    )

    fun pickups(followUpComing: Boolean): List<String> = if (followUpComing) pickups.filterNot(::asks) else pickups

    fun followUps(opening: Opening): List<String> = when (opening) {
        is Opening.OttoAsks -> listOf(opening.question)
        is Opening.UserLeads -> questions(opening).map { toUser(opening.name, it) }
        is Opening.TellsBuild -> listOf(toUser(opening.name, listOfNotNull(opening.build, opening.codes, opening.question).joinToString(" ")))
    }

    private fun toUser(name: String?, line: String): String = name?.let { "$it, ${midSentence(line)}" } ?: line

    private fun midSentence(question: String): String = if (question.substringBefore(' ') == "I") question else question.replaceFirstChar(Char::lowercase)

    private fun questions(opening: Opening.UserLeads): List<String> =
        opening.followUp?.let(::listOf) ?: opening.car?.takeIf(String::isNotBlank)?.let { car -> carFollowUps.map { it(car) } }.orEmpty()

    fun asks(words: String): Boolean = words.trimEnd().endsWith(QUESTION)

    private const val QUESTION = '?'
}
