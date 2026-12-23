package app.otto.voice

internal object SaidTurnWords {
    val HESITATIONS = setOf("um", "uh", "hm", "hmm", "mm", "ah", "er", "erm")
    private val LEAD_INS = HESITATIONS + setOf(
        "so", "okay", "ok", "yeah", "well", "and", "but", "alright", "all right", "right", "like", "actually", "anyway", "anyways", "now", "then",
        "oh", "man", "cool", "great", "nice", "perfect", "sure", "please", "i mean", "you know",
    )
    private val GREETINGS = setOf("hey", "hi", "hello", "otto")
    private val BEFORE_A_GREETING = leading(LEAD_INS)
    private val BEFORE_A_NO = leading(LEAD_INS + GREETINGS)
    private val BEFORE_ANYTHING = leading(LEAD_INS + GREETINGS + "no")

    private const val PERSON = "dad|father|mom|mother|husband|wife|son|daughter|brother|sister|friend|kid|uncle|aunt|grand[a-z]+|he|she"
    val HURT_OR_GONE = Regex(
        "\\b(passed away|funeral|hospital|($PERSON)('s|s?( [a-z0-9']+)?) (died|passed))\\b|" +
            "(\\b(got|was|were|is|are|am|been|getting)|'(s|m|re))( [a-z0-9']+)? (hurt|injured|killed)\\b",
    )

    val SMALL_TALK = Regex(
        "((hey|hi|hello|yo|otto|there|good (morning|afternoon|evening)|(are )?you( still)? there|((can|do) )?you hear me|" +
            "(is )?(anyone|anybody) there|how are you( doing)?|how's it going|what's up)( |$))+",
    )

    val YES_OR_NO_OPENERS = setOf("is", "are", "can", "could", "should", "would", "will", "does", "do", "did", "am", "was")
    val QUESTION_OPENERS = YES_OR_NO_OPENERS + setOf(
        "what", "what's", "whats", "why", "how", "how's", "when", "where", "which", "who", "tell", "explain", "help",
    )

    private const val A_WORD_BUT_NO_DENIAL = "(?!(not|never|[a-z]+n't) )[a-z0-9']+"
    val DRIVING_ON = Regex(
        "\\b(safe|safely|unsafe|(okay|ok|fine|alright|all right|good) to|(keep|still|can|could|should)( $A_WORD_BUT_NO_DENIAL)? (drive|driving))\\b",
    )

    val ALL_CLEAR = Regex("\\b(okay|ok|fine|alright|all right|normal)\\b")
    val SUMS_UP = Regex(
        "\\bso (it's|that's|this is|(it|this|that) means|i (should|need|can|could|have to)(?!')|you're (saying|telling)|you (mean|think)|basically)( |$)",
    )
    val TAG_QUESTION = Regex(
        "(^| )((?!(the|my|front|rear|back|that's|it's|you're|is|are|was|all|yeah) )[a-z0-9']+ (right|correct|huh)|" +
            "(isn't|aren't|wasn't|doesn't|don't|didn't|won't|can't) (it|they|that|this|he|she|i|we|you))$",
    )

    private const val POLITELY = "((please|just|also|quickly) )*"
    private const val OTTOS_ACTIONS = "scan|rescan|check(?! engine\\b)|read|clear|save|log|add|update|show|pull|look|open|find|remind|delete|remove|set|" +
        "switch|send|write|note"
    val CAN_YOU = Regex(
        "^((can|could|will) you|would you please) $POLITELY($OTTOS_ACTIONS|do (it|that|this|another|a( [a-z0-9']+)? (scan|test|check))|put( [a-z0-9']+){1,4} (log|logbook|notes?|list|records?))\\b",
    )
    val ANYONE_COULD = Regex("\\b(yourself|without|while|when|with an?)\\b")
    val ORDER = Regex(
        "^((let's|go ahead and|i (want|need) you to) )*$POLITELY" +
            "($OTTOS_ACTIONS|put|run|change|turn|start|stop|try|call|do (it|that|this|a|an|the|another))\\b",
    )

    val CLOSING_WORDS = setOf("bye", "goodbye", "thanks", "thank")
    val UNFINISHED_ENDINGS = setOf("um", "uh", "and", "but", "or", "because", "so", "like")

    private const val TROUBLES = "(won't|doesn't|didn't|wouldn't) start|(broke|broken) down|died(?! (down|off))|stranded|accident|crashed|totaled|rear ended|" +
        "((not|isn't) start|keeps (dy|stall))ing|dead|stalled|got (hit|towed|stolen|stuck)|(i'm|we're) stuck|hit (me|my)|stole|stolen|(broke|broken) into|" +
        "flat tire|blew (up|a)|blown|failed (inspection|emissions|smog)|sucks|hate (this|that|it|my|when)|annoying|frustrating|sick of|tired of|fed up|ugh|(came|come) back on|on again|back again"
    val BAD_NEWS = Regex("\\b($TROUBLES)\\b")
    val BAD_NEWS_DENIED = Regex(
        "\\b((never|hasn't|haven't|wasn't|without)( [a-z0-9']+){0,3} ($TROUBLES)|(not|no|isn't|aren't) (dead|blown|stolen)|" +
            "(fixed|replaced|changed|swapped|repaired|patched)( [a-z0-9']+){0,2} ($TROUBLES))\\b",
    )
    val OTTO = Regex("\\b(you|yours?|yourself|otto)\\b")
    val SAYS_NO = Regex("^(no|nope|nah|not|never|(i )?(don't|didn't|can't|haven't))\\b")

    fun withoutLeadInsBeforeAGreeting(words: String): String = words.replaceFirst(BEFORE_A_GREETING, "")

    fun withoutLeadInsBeforeANo(words: String): String = words.replaceFirst(BEFORE_A_NO, "")

    fun withoutLeadIns(words: String): String = words.replaceFirst(BEFORE_ANYTHING, "")

    private fun leading(words: Set<String>) = Regex("^((${words.joinToString("|")})( |$))+")
}
