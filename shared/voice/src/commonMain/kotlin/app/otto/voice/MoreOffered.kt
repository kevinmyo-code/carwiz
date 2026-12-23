package app.otto.voice

internal object MoreOffered {
    private val offering = Regex("\\b(want|wanna|would you like|(should|shall|can|could) (i|we)|how about i|need (me to|the))\\b")
    private val pointsBack =
        Regex("((do )?you )?(want|wanna)( me)?( to| that| it| them)?|would you like( me to| that| it| them)?|(should|shall) (i|we)|ready|sound good")
    private val whatICanDo = Regex("\\b(i('ll|'d| can| could| will| would)|let me)\\b")

    private val telling = Regex(
        listOf(
            "explain",
            "(walk|talk|take|run) you (through|thru)",
            "go over",
            "go (through|thru) (it|that|this|them|the)",
            "go (deeper|into (it|that|more))",
            "(me to|should i|shall i) (keep going|go on|continue)",
            "(break|lay|spell) (it|that|this|them) (down|out)",
            "(tell|show) you (how|why|what|more|about)",
            "(to|wanna) (hear|know) (how|why|what|more|about|it|them)",
            "the (\\w+ )?steps",
            "(want|wanna|like|need|hear|know|or|give you|tell you|read you) (the|some|any|a few|all the) (\\w+ )?(steps|details?|rest|things|tips)",
            "(want|like|give you|say) (some |any |a bit |a little )?more( (details?|info|on|about)|$)",
            "(the|a) (\\w+ )?rundown",
            "(long|longer|full|whole) (version|story|answer)",
            "your options",
        ).joinToString("|", prefix = "\\b(", postfix = ")\\b"),
    )

    fun endsIn(ottoLine: String): Boolean {
        val sentences = SentenceSplitter().run { feed(ottoLine) + listOfNotNull(flush()) }
        if (sentences.lastOrNull()?.endsWith('?') != true) return false
        val said = sentences.map(UserCues::wordsOf)
        val question = said.last()
        val offer = if (pointsBack.matches(question)) said.lastOrNull(whatICanDo::containsMatchIn) else question.takeIf(offering::containsMatchIn)
        return offer != null && telling.containsMatchIn(offer)
    }
}
