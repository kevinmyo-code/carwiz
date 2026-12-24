package app.otto.voice

internal object SaidTurnWords {
    val HESITATIONS = setOf("um", "uh", "hm", "hmm", "mm", "ah", "er", "erm")
    private val LEAD_INS = HESITATIONS + setOf(
        "so", "okay", "ok", "yeah", "well", "and", "but", "alright", "all right", "right", "like", "actually", "anyway", "anyways", "now", "then",
        "oh", "man", "cool", "great", "nice", "perfect", "sure", "yes", "yep", "yup", "please", "i mean", "you know",
    )
    private val GREETINGS = setOf("hey", "hi", "hello", "otto")
    private val BEFORE_A_GREETING = leading(LEAD_INS)
    private val BEFORE_A_NO = leading(LEAD_INS + GREETINGS)
    private val BEFORE_ANYTHING = leading(LEAD_INS + GREETINGS + "no")

    val SMALL_TALK = Regex(
        "((hey|hi|hello|yo|otto|there|man|buddy|dude|bro|good (morning|afternoon|evening)|(are )?you( still)? there|((can|do) )?you hear me|" +
            "(is )?(anyone|anybody) there|how are you( doing)?|how's it going|what's up)$WORD_END)+",
    )

    val ENDS_IN_HOW_ARE_YOU = Regex(
        "(^| )(how are (you|things)( doing)?|how's (it going|life|your (day|night|week)( going)?)|how('ve| have)? you been|(how|what) about you|and (you|yourself))( (today|tonight|otto|man|buddy|dude|bro))*$",
    )

    private const val POLITELY = "((please|just|also|quickly) )*"
    private const val OTTOS_ACTIONS = "scan|rescan|check(?! engine\\b)|read|clear|save|log|add|update|show|pull|look|open|find|remind|delete|remove|set|" +
        "switch|send|write|note|file|report|submit|erase|wipe|reset|forward|share"
    val CAN_YOU = Regex(
        "^((can|could|will|would) you( please)?$|((can|could|will) you|would you please) $POLITELY" +
            "($OTTOS_ACTIONS|pass (it|that|this) (on|along)|do (it|that|this|another|a( [a-z0-9']+)? (scan|test|check))|put( [a-z0-9']+){1,4} (log|logbook|notes?|list|records?))\\b)",
    )
    val ANYONE_COULD = Regex("\\b(yourself|without|while|when|with an?)\\b")
    val ORDER = Regex(
        "^((let's|go (ahead|on) and|i (want|need) you to|you (can|could|should)) )*$POLITELY" +
            "((do )?($OTTOS_ACTIONS)|put|run|change|turn|start|stop|try|call|do (it|that|this|a|an|the|another)|(take|have) a( [a-z]+)? look|go (ahead|for it)|pass (it|that|this) (on|along)|(tell|let) (them|him|her|(your|the) [a-z]+))\\b",
    )

    val GOES_AHEAD = Regex("(^| )(please do$WORD_END|(sure|yeah|yes|yep|okay|ok) why not$)")

    val CLOSING_WORDS = setOf("bye", "goodbye", "thanks", "thank")
    val UNFINISHED_ENDING = Regex("(^| )(um|uh|and|but|or|because|like|(?!(think|thought|believe|guess|hope|say|says|said) )[a-z0-9']+ so)$")
    val OTTO = saysAnyPhrase("you(?! know)", "yours?", "yourself", "otto('s)?(?= )")
    val SAYS_NO = Regex("^(no|nope|nah|not|never|((i|it|that|there|they|he|she) )?(don't|doesn't|didn't|can't|won't|isn't|aren't|wasn't|haven't|hasn't)|there's (no|none|nothing))\\b")
    val DOES_NOT_KNOW = saysAnyPhrase("(not|no|[a-z]+n't)( (have|got|really|even|exactly|quite|any|a)){0,2} (know|sure|idea|clue|get|understand|figure out|tell)( (exactly|really))? (what|how|why|when|where|which|who)")

    fun withoutLeadInsBeforeAGreeting(words: String): String = words.replaceFirst(BEFORE_A_GREETING, "")

    fun withoutLeadInsBeforeANo(words: String): String = words.replaceFirst(BEFORE_A_NO, "")

    fun withoutLeadIns(words: String): String = words.replaceFirst(BEFORE_ANYTHING, "")

    private fun leading(words: Set<String>) = Regex("^((${words.joinToString("|")})$WORD_END)+")
}
