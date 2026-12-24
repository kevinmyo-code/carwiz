package app.otto.voice

internal object SaidTroubleWords {
    private const val STARTS_SOMETHING_ELSE = "(until|till|unless|right (away|off)|[a-z]+ing|the|that|a|an|my|any)"
    private const val DEAD_ONLY_IN_NAME = "(pedal|stop|quiet|silent|center|simple|on|cold|easy|slow|last|weight|spot|end|serious|set|of)"
    private const val STUCK = "stuck(?! (behind|with|on (a |the )?(step|screen|page|part|this|that|it|first|second|last))$WORD_END)"
    private const val HIT_BY_SOMEONE = "(?!(okay|ok|alright|yeah|sure|just|go|so|and|then|now|well|cool|right|please|nobody|one|nothing) )[a-z0-9']+ hit (me(?! with)|us)"
    private const val HIT_SOMETHING = "hit (a|an|another|the) ([a-z]+ )?(deer|dog|cat|car|truck|curb|pothole|pole|tree|wall|guardrail)" +
        "(?! (wash|stop|park|switch|button|dealer|dealership|lot|show|meet)$WORD_END)"
    private const val HIT_MY_CAR = "hit my (car|truck|van|suv|jeep|door|bumper|fender|mirror|side|rear|front|hood|trunk|wheel|rim|parked)"
    private const val IS_BACK_ON = "(light|codes?|warning( lights?)?)('s)?( (just|is|are|came|come|comes|went|turned|keeps|coming|has|popped)){0,3} " +
        "(on again|back on|back(?! (clean|clear|fine|good|empty|normal|negative|blank|with|as|to|off|down|[pbcu][0-9]+)$WORD_END))"
    private val TROUBLES = anyPhrase(
        "(won't|doesn't|didn't|wouldn't) (start|crank|turn over)(?! $STARTS_SOMETHING_ELSE$WORD_END)", "(not|isn't) starting(?! $STARTS_SOMETHING_ELSE$WORD_END)",
        "keeps (dying|stalling)", "stalled", "died(?! (down|off))", "dead(?! $DEAD_ONLY_IN_NAME$WORD_END)", "(broke|broken) (down(?! (the|it|what|how|every|each)$WORD_END)|into)",
        "blew (up|(out )?(a|the|my|another) ([a-z]+ )?(fuse|gasket|t[iy]re|engine|motor|transmission|turbo|hose|seal|radiator|speaker)s?)", "blown", "seized", "threw a rod",
        "(engine|transmission|motor|clutch) is (shot|gone)", IS_BACK_ON, "stranded", "(i'm|we're) $STUCK", "side of the (road|highway|freeway)",
        "(got|have) a flat(?! (rate|fee|price|bed|spot|top|screen)$WORD_END)", "flat t[iy]re", "ran over a(?! (hundred|thousand|week|month|year)$WORD_END)",
        "failed ((my|the|its) )?(inspection|emissions|smog)", "accident", "crashed", "wreck", "(i|got|is|it's|was) wrecked", "wrecked (it|my|the|our|his|her)", "totaled", "rear ended",
        "backed into(?! (the|my|a|our|your) (garage|driveway|parking|shop|spot|space|bay|carport)$WORD_END)",
        HIT_BY_SOMEONE, HIT_SOMETHING, HIT_MY_CAR, "got (hit|towed|stolen|$STUCK)", "stole", "stolen", "keyed my", "smashed my", "ripped (off|(me|us) off)", "locked my keys", "lost my (job|keys)",
        "divorce", "(had|having|been|such|just)$WORDS{0,2} (rough|bad|long|terrible|awful|crazy) (day|week|morning|night)", "sucks(?! (air|in|up|gas|fuel|oil|water|the|a)$WORD_END)",
        "hate (this|that|it|my|when)", "annoying", "frustrat(ing|ed)", "sick of", "tired of", "fed up", "ugh",
    )
    val BAD_NEWS = saysAnyPhrase(TROUBLES)

    val A_PROBLEM = saysAnyPhrase(
        "not", "no(?! (more|complaints?|problems?|issues?|trouble|point|rush|hurry|worries)$WORD_END)", "never", "none", "nothing", "nobody", "cannot", "ain't", "[a-z]+n't",
        "but", "still(?! (here|with|got|kicking)$WORD_END)", "different", "else", "instead", "suddenly", "(doing|does|did|happen(ed|s|ing)?)( (it|that))? again", "same( [a-z]+)? (noise|sound|problem|issue|codes?|thing|light|as before)",
        "(a|the|this|that|another|big) (problem|issue)", "trouble", "wrong", "worse", "worst", "bad", "weird", "strange", "fault", "mistake", "mess(ed)?", "screwed", "pain", "junk", "crap", "lemon", "damn", "luck",
        "broke", "broken", "busted", "cracked", "snapped", "stripped", "ripped", "scratched", "bent", "torn", "worn", "rust(ed|y)?", "quit", "stopped working", "failed", "lost", "missing", "loose", "stuck", "burn(s|t|ed|ing)?", "forgot", "lied",
        "paid", "charged", "cost(s|ing)?", "expensive", "bucks", "dollars", "wast(e|ed|ing)", "killing (me|my)", "driving me", "tired", "nervous", "worried", "scared",
        "lights?('s)?( [a-z]+){0,3} on", "(shut|shuts|cut|cuts|cutting) (off|out)", "keeps [a-z]+ing", "[a-z]+'s out", "dies", "hard to", "blow(s|ing) (hot|cold)", "noises?", "puddle", "rough", "stiff", "slow", "smells?",
        "(leak|shak|rattl|squeal|squeak|click|grind|misfir|overheat|stall|smok|vibrat|clunk|hesitat|knock|tick|whin|hiss|chirp|drip|jerk|flash|blink|surg|sputter|wobbl|slipp)(e|s|es|y|ed|ing)?",
    )

    private const val NOTHING_DENIED = "(it|it's|its|the|my|that|that's|this|there|i|i'm|i've|we|we're|she|she's|he|he's|they|idea|clue)"
    private const val SAYS_WHAT_IS = "(have|see|look|seem|find|think|feel|sound|get|want|wanna|need|let|be|mean)"
    val BAD_NEWS_DENIED = saysAnyPhrase(
        "(never|hasn't|haven't|hadn't|wasn't|weren't|aren't|(isn't|not)(?! (starting|sure)$WORD_END)|without|neither|nobody|nothing(?! happen(s|ed)$WORD_END)|if|in case)$WORDS{0,3} $TROUBLES",
        "none$WORDS{0,4} $TROUBLES", "no(?! $NOTHING_DENIED$WORD_END)$WORDS{0,3} $TROUBLES",
        "(don't|doesn't|didn't|can't|couldn't|won't)(?= $SAYS_WHAT_IS$WORD_END)$WORDS{0,6} $TROUBLES", "(check|look|test)(ed|ing)? for$WORDS{0,3} $TROUBLES",
        "(i|we|you) (won't|didn't) start", "(i'm|we're) not starting", "(when|whenever|time) (i|we|you) $HIT_SOMETHING", "(fixed|replaced|changed|swapped|repaired|patched)$WORDS{0,2} $TROUBLES",
        "it was( (just|only|a|the|my)){1,3} (dead|blown|flat t[iy]re)", "old one('s)?$WORDS{0,2} $TROUBLES", "$TROUBLES$WORDS{0,4} before (i|we) (bought|got)",
        "(adapter|dongle)( [a-z]+)? $IS_BACK_ON", "by accident", "accident free",
    )

    private const val WORKING = "(fine|good|better|okay|ok|gone|working|running|fixed)"
    val UP_TO_A_FIX = Regex(
        "^(.* )?" + anyPhrase(
            "(i|we|he|she|they|shop|dealer|mechanic|guy|just|already|got$WORDS{1,4}) fixed", "got (it|her|him) (going|started|running|working)",
            "(got|bought|put|installed)( (me|in))? (a |the )?(new|another|different) [a-z]+",
            "now it (does|works|runs|starts|started)", "(it|that) works now", "now it's( all)? $WORKING",
            "(is|are|was|be|all|it's|that's|i'm|we're|they're)( all| running)? $WORKING now",
        ) + "(?![a-z0-9'])",
    )
}
