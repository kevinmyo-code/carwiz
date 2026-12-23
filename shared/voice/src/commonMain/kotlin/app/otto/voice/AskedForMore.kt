package app.otto.voice

internal object AskedForMore {
    private const val SOME = "((a (little|bit|little bit)|some|any|even) )?"

    private val asking = Regex(
        listOf(
            "explain",
            "(you|to|please) elaborate",
            "(elaborate|expand) on",
            "details?",
            "tell me ${SOME}more",
            "more (about|info|information|detailed|specific)",
            "(to|wanna) (hear|know|learn) more",
            "(can|could|will) you say ${SOME}more",
            "(walk|talk|run) me (through|thru)",
            "take me (through|thru) (it|that|this|them)",
            "step by step",
            "the steps",
            "how (do|would|can|should) (i|you|we)",
            "(tell|show) me how to",
            "tell me (everything|all (about|of))",
            "(tell|give) me the (rest|full|whole|entire)",
            "the rest of it",
            "(what's|what is|hear) the rest",
            "read me the",
            "(break|lay|spell) (it|that|this|them) (down|out)",
            "you go over (it|that|this|them|what|everything|the)",
            "(long|longer|full) version",
            "the (full|whole) story",
            "my options",
            "options do (i|we) have",
            "fill me in",
        ).joinToString("|", prefix = "\\b(", postfix = ")\\b"),
    )

    private val onlyOnTheirOwn = listOf(
        "go on",
        "keep (going|talking)",
        "continue",
        "carry on",
        "elaborate",
        "say more",
        "(give me |i want |i'd like |is there )?${SOME}more( to it)?",
        "what else( is there| you got| did you find| can you tell me| should i know)?",
        "(is there )?anything else( i should know| you can tell me)?",
        "the rest",
    )
    private val smallWords = listOf("yeah", "yes", "okay", "ok", "sure", "please", "then", "and", "so", "well", "uh", "um", "otto", "thanks", "thank you")
    private val leadIns = smallWords + listOf(
        "yep", "yup", "oh", "hmm", "right", "all right", "alright", "cool", "great", "good", "nice", "got it", "i see", "interesting",
        "that makes sense", "go ahead", "(can|could|will) you",
    )

    private val askingOnItsOwn = Regex("(${leadIns.oneOf()} )*${onlyOnTheirOwn.oneOf()}( ${smallWords.oneOf()})*")

    fun heardIn(said: String, before: List<ModelMessage>): Boolean {
        val words = UserCues.wordsOf(said)
        return asking.containsMatchIn(words) || askingOnItsOwn.matches(words) || takesUpAnOffer(said, before)
    }

    private fun takesUpAnOffer(said: String, before: List<ModelMessage>): Boolean =
        PlainYes.HearMore.heard(said) && before.mapNotNull(UserCues::ottoWords).lastOrNull()?.let(MoreOffered::endsIn) == true

    private fun List<String>.oneOf(): String = joinToString("|", prefix = "(", postfix = ")")
}
