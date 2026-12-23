package app.otto.voice

internal class SaidTurn(private val said: String) {
    val words = UserCues.wordsOf(said)
    private val spoken = split(words).filter { it !in HESITATIONS }
    private val opening = withoutLeadIns(split(words))
    private val lastSentence = withoutLeadIns(said.split(SENTENCE_BREAK).map { split(UserCues.wordsOf(it)) }.last { it.isNotEmpty() || words.isEmpty() })

    val onlyHesitates: Boolean get() = spoken.isEmpty()
    val isAWordOrTwo: Boolean get() = spoken.size <= 2
    val isSmallTalk: Boolean get() = opening.size <= MOST_SMALL_TALK_WORDS && SMALL_TALK.matches(split(words).dropWhile { it in LEAD_INS }.joinToString(" "))
    val namesADanger: Boolean get() = SafetyCondition.namedIn(said)
    val asksForAnAction: Boolean get() = REQUEST.containsMatchIn(lastSentence.joinToString(" "))
    val opensLikeAQuestion: Boolean get() = lastSentence.firstOrNull() in QUESTION_OPENERS
    val endsLikeAQuestion: Boolean get() = said.trimEnd().endsWith('?')
    val thanksOrLeaves: Boolean get() = spoken.any { it in CLOSING_WORDS }
    val trailsOff: Boolean get() = said.trimEnd().endsWith(',') || split(words).last() in UNFINISHED_ENDINGS
    val hasBadNews: Boolean get() = BAD_NEWS.containsMatchIn(words.replace(BAD_NEWS_DENIED, ""))
    val speaksOfOtto: Boolean get() = OTTO.containsMatchIn(words)
    val saysNo: Boolean get() = SAYS_NO.containsMatchIn(opening.joinToString(" "))

    private companion object {
        const val MOST_SMALL_TALK_WORDS = 5
        val SENTENCE_BREAK = Regex("[.?!]+\\s+")
        val HESITATIONS = setOf("um", "uh", "hmm", "mm", "ah")
        val LEAD_INS = setOf("um", "uh", "so", "okay", "yeah", "well", "and", "but")
        val CALLS_BY_NAME = setOf("hey", "otto")
        val SMALL_TALK = Regex(
            "((hey|hi|hello|yo|otto|there|good (morning|afternoon|evening)|(are )?you( still)? there|(can|do) you hear me|" +
                "(is )?(anyone|anybody) there|how are you( doing)?|how's it going|what's up)( |$))+",
        )
        const val POLITELY = "((please|just|also|quickly) )*"
        const val ACTIONS = "scan|check(?! engine\\b)|read|clear|save|log|put|add|update|show|pull|run|look|open|find|remind|delete|remove|set|change|" +
            "switch|turn|start|stop|try|call|send|write|note"
        val REQUEST = Regex("^((can|could|would|will) you $POLITELY($ACTIONS|do)|$POLITELY($ACTIONS|do (it|that|this|a|an|another)))\\b")
        val QUESTION_OPENERS = setOf(
            "what", "what's", "whats", "why", "how", "how's", "when", "where", "which", "who",
            "is", "are", "can", "could", "should", "would", "will", "does", "do", "did", "am", "was",
            "tell", "explain", "help",
        )
        val CLOSING_WORDS = setOf("bye", "goodbye", "thanks", "thank")
        val UNFINISHED_ENDINGS = setOf("um", "uh", "and", "but", "or", "because", "so", "like")
        const val TROUBLES = "(won't|doesn't|didn't|wouldn't) start|(broke|broken) down|died|stranded|accident|crashed|totaled|rear ended|" +
            "sucks|hate|annoying|frustrating|sick of|tired of|fed up|damn|shit|crap|ugh|(came|come) back on|on again|back again"
        val BAD_NEWS = Regex("\\b($TROUBLES)\\b")
        val BAD_NEWS_DENIED = Regex("\\b(never|hasn't|haven't|wasn't|without)( [a-z0-9']+){0,3} ($TROUBLES)\\b")
        val OTTO = Regex("\\b(you|yours?|yourself|otto)\\b")
        val SAYS_NO = Regex("^(no|nope|nah|not|never|(i )?(don't|didn't|can't|haven't))\\b")

        fun split(words: String): List<String> = words.split(' ').filter { it.isNotEmpty() }

        fun withoutLeadIns(words: List<String>): List<String> = words.dropWhile { it in LEAD_INS || it in CALLS_BY_NAME }
    }
}
