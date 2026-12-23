package app.otto.voice

internal object SaidQuestionWords {
    val YES_OR_NO_OPENERS = setOf("is", "are", "can", "could", "should", "would", "will", "does", "do", "did", "am", "was")
    val OPENERS = YES_OR_NO_OPENERS + setOf(
        "what", "what's", "whats", "why", "how", "how's", "when", "where", "which", "who", "tell", "explain", "help",
    )

    val OPENS_LIKE_A_QUESTION_BUT_ASKS_NONE = Regex(
        "^" + anyPhrase(
            "what (you|he|she|they) (said|told|mentioned|described|suggested|recommended|asked)", "what an?( [a-z]+){1,2}$",
            "did (like|as|what|exactly|everything)", "did (it|that|this)( (already|twice|before|yesterday|once|last [a-z]+|this [a-z]+))?$",
            "which (i|we|he|she|they|was|makes|means|is (why|what|fine|good|great|nice))", "will do(?! (it|that|this|the|a|you)$WORD_END)",
        ),
    )

    private const val FINE = "fine|okay|ok|alright|all right"
    private const val A_STATE = "(bad|low|high|normal|safe|good|right|serious|dangerous|too|enough|$FINE)"
    private const val NO_QUESTION_AFTER = "(what|how|where|when|why|who|which|things?|problem|issue|trouble|deal|part|news|reason|point|happens|does|did|i|we|you|he|she|they)"
    private val TURNED_AROUND = anyPhrase(
        "is it", "(is|was) (that|this) $A_STATE", "(will|would|can|could|should) (it|that|this|i|we)", "do (i|we) (need|have)", "does (it|that|this) (matter|mean)",
    )
    val ASKS_YES_OR_NO = Regex(
        "(^|(^| )(?!$NO_QUESTION_AFTER )[a-z0-9']+ )$TURNED_AROUND(?![a-z0-9'])|(^| )(wonder|wondering|know|sure|tell me|(ask|asking)( you)?|curious|to find out|question (is|was)|(want|wanna|wanted|like)( to)? see) (if|whether) ",
    )
    val ASKS_INSIDE = saysAnyPhrase(
        "(what|how|why) (is|are|does|do|did|should|can|could|would|will|much|many|long|bad|often|far|come)", "what's", "how's",
        "(wonder|wondering|(to|rather) know|to find out|tell me|(ask|asking)( you)?|ask about|curious|any idea|looking for) (what|how|why|when|where|which|who)",
    )

    private const val A_PLACE_OR_A_NUMBER = "(front|rear|back|left|right|driver|drivers|driver's|passenger|same|first|second|other|[a-z]*[0-9][a-z0-9]*)"
    private const val A_CAUSE = "((the|my) (?!$A_PLACE_OR_A_NUMBER$WORD_END)[a-z]+|an? ([a-z]+ )?(leak|misfire|sensor|fuse|relay|belt|hose|pump|coil|gasket|bearing|battery|alternator|starter))"
    private const val HAVE_SAID = "say|says|said|saying|tells me|told me|thinks"
    private const val ONLY = "( (just|probably|only|it's)){0,2}"
    val GUESSES = saysAnyPhrase(
        "(so|think|thinking|thought|bet|guess|guessing|figure|figured|assume|assuming|sure|$HAVE_SAID)( that)? (it's|its|it is|it was|that's|it (might|could|may|must) be)$ONLY $A_CAUSE",
        "((must|might|could|may|gotta|has to) be|probably|maybe)$ONLY $A_CAUSE",
        "($HAVE_SAID|wants|recommends|recommended)( that)? (i need|it needs|i should|i have to|it's gonna|it's going to)",
    )
    val SUMS_UP = saysAnyPhrase(
        "so (it's|that's|this is|(it|this|that) means|i (should|need|can|could|have to)|i don't (need|have) to|basically|nothing|you're (saying|telling)|you (mean|think))",
        "so ((i'm|we're) (good|safe|set|clear|$FINE)|no (rush|hurry|big deal)|not (a|that|bad|serious|urgent))",
    )
    private const val A_SIDE_OR_AN_AGREEMENT = "(the|my|front|rear|back|far|upper|lower|hard|turn|turning|pulls?|pulling|veers?|drifts?|go|goes|going|" +
        "that's|it's|you're|is|are|was|were|all|yeah|sounds|looks|seems|feels|about|exactly)"
    val TAGGED_ON = Regex(
        "(^| )((?!$A_SIDE_OR_AN_AGREEMENT )[a-z0-9']+ (right|correct|huh)|" +
            "(isn't|aren't|wasn't|doesn't|don't|didn't|won't|can't) (it|they|that|this|he|she|i|we|you))$",
    )

    private const val A_WORD_BUT_NO_DENIAL = "(?!(not|never|[a-z]+n't) )[a-z0-9']+"
    private const val PLANS_TO = "((?!(was|were|just) )[a-z0-9']+( just)? (gonna|going to)|(i|we)('ll| will)|(have|need|got|about) to)( [a-z0-9']+){0,4}"
    val DRIVING_ON = saysAnyPhrase(
        "safe", "safely", "unsafe", "($FINE|good) to(?! (go|know|hear|see|meet|talk|have|be|me|us)$WORD_END)", "(it's|she's|he's|that's|is|are) good to go",
        "(keep|still|can|could|should)( $A_WORD_BUT_NO_DENIAL)? (drive|driving)", "been driving (it|on|with|around|like)",
        "(i'm|we're|be) driving (it|to|home|all|on|around)", "$PLANS_TO (drive(?! (belt|shaft|train|axle)s?$WORD_END)|keep driving|take it (on|home|out|anyway|easy))",
        "(plan to|want to|wanna|let's|scared to|afraid to|nervous to)( just)? drive", "(about|on) driving (it|to|home|there|back)", "road trip",
        "$A_WORD_BUT_NO_DENIAL (drive|drove|driven|driving) (it|her|him)( [a-z0-9']+){0,4} (like (that|this)|anyway|with (the|that|an?)( [a-z]+){1,2} light)", "let( [a-z']+){1,2} drive",
        "still (drives|runs)(?= ($FINE|good|great|smooth)|$)", "kept (driving|going(?! (down|up|off|on|out|away)$WORD_END))", "(i'm|we're) taking (it|her|him) (to (work|school)|on|out|home)",
        "(i|we) (can't|cannot|won't|don't (wanna|want to|need to|have( the)? time to)) (stop(?! (it|the|that|this)$WORD_END)|pull over)",
        "(limp|limping|nurse|nursing) (it|her|him)", "(head|heading|headed) (home|to work)", "(almost|halfway|nearly) home", "$A_WORD_BUT_NO_DENIAL (run|running|use|using) it (till|until|like)",
        "$A_WORD_BUT_NO_DENIAL make it (home|to|there|back)",
        "(need|want|have|hope|trying) to get (home|there|back|to work)", "gets? me (home|there|back|to work)", "(i|we|just|to|gonna|[a-z]+'ll|should|can|could) keep going",
    )
    val PLAYS_IT_DOWN = saysAnyPhrase(
        "(?!(i|we|you) )[a-z0-9']+ (can|could)( $A_WORD_BUT_NO_DENIAL)? wait", "(probably|should be|(?!that)[a-z]+'ll be)( just)? (nothing|good|normal|$FINE)",
        "(think|guess|figure|sure|tell me|$HAVE_SAID)( that)? (it's|that's|it is|it was|it'll be)( (just|probably))? (nothing|good|normal|$FINE)",
        "(it's|that's|is|was) (no|not a) big deal", "nothing (serious|major|to worry about)", "(don't|doesn't) (need|have) to (stop|pull|fix|worry|change|replace|tow)",
        "not (that|too|so) bad", "(don't|won't|not|not gonna|not going to) worr(y|ied) about", "(just|only) a (small|little|tiny|minor)", "[a-z]+'ll (hold|last)",
        "((it's|that's|is|was) (just|only)|(just|only) (a|the|some))( [a-z]+)? (noise|sound|wobble|vibration|rattle|squeak|smell|leak|drip|steam|smoke)",
        "ignor(e|ing) (it|that|this|the)", "put(ting)? (it|that) off", "([a-z]+'ll|gonna|going to|could|should)( just)? leave it",
        "not (to )?(pull(ing)? over|stop(ping)?)", "deal with (it|that) later",
        "(gonna|going to) (wait|skip|hold off)", "not (gonna|going to) (fix|bother|pay|take)",
        "(open|opening|pop|popping|remove|removing|unscrew|unscrewing|take|taking|pull|pulling)( [a-z]+){0,2} (radiator|coolant|pressure) cap",
    )
    val ALL_CLEAR = saysAnyPhrase(
        "normal", FINE, "good", "great", "solid", "perfect", "(is|are|was|were|it's|that's) nothing", "no (big deal|problems?)", "still (work|stop|hold)s?",
        "(just|only) (the|some|smok(e|ing)|a(?! (lot|ton|bunch)$WORD_END))", "a (little|bit)", "slightly", "not( [a-z]+)? much",
    )
}
