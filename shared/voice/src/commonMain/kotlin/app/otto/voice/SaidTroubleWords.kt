package app.otto.voice

internal object SaidTroubleWords {
    private const val FAMILY = "(dad|father|mom|mother|husband|wife|son|daughter|brother|sister|friend|buddy|kid|baby|uncle|aunt|grand[a-z]+|dog|cat|puppy)"
    private const val LIMB = "(hand|arm|leg|foot|finger|thumb|wrist|elbow|shoulder|knee|ankle|face|eye|nose|neck)s?"
    private const val AN_INJURY = "(burned|burnt|cut|broke|smashed|crushed|sliced|pinched)"
    private const val A_CRASH = "an? ([a-z]+ )?(accident|crash|wreck)"
    val HURT_OR_GONE = saysAnyPhrase(
        "passed away", "funeral", "hospital", "hospice", "icu", "cancer", "chemo", "heart attack", "(had|having) a stroke", "my late $FAMILY('s)?",
        "($FAMILY|he|she)('s|s?( [a-z0-9']+)?) (died|passed(?! (me|us|it|his|her|the|inspection|smog|emissions|down)$WORD_END))", "(lost|buried|burying) my $FAMILY",
        "$FAMILY('s| is) (dying|sick(?! of)|gone(?! (to|for|on|out|home|away|back)$WORD_END))",
        "(got|was|were|is|are|am|been|getting|[a-z]+'(s|m|re))( [a-z0-9']+)? (hurt|injured|killed)", "hurt (my|his|her|myself|himself|herself)", "hit (my|his|her) head",
        "$AN_INJURY (my|his|her)( [a-z]+)? $LIMB", "($LIMB|head|back) hurts",
        "(i'm|i am|(he|she|somebody|someone|$LIMB|head)('s| is| was)) bleeding(?! (the|my|air|brakes?|out)$WORD_END)",
        "(i|we|he|she|they)( have|'ve)? just (crashed|wrecked|flipped|rolled)", "(i|we) just got (hit(?! with)|rear ended|t boned|(in|into) $A_CRASH)",
        "just (hit|rear ended|t boned|ran into) (me|us)",
    )

    private const val HIT_BY_SOMEONE = "(?!(okay|ok|alright|yeah|sure|just|go|so|and|then|now|well|cool|right|please) )[a-z0-9']+ hit (me(?! with)|us)"
    private const val HIT_SOMETHING = "hit (a|an|another|the) ([a-z]+ )?(deer|dog|cat|car|truck|curb|pothole|pole|tree|wall|guardrail)"
    private const val HIT_MY_CAR = "hit my (car|truck|van|suv|jeep|door|bumper|fender|mirror|side|rear|front|hood|trunk|wheel|rim|parked)"
    private const val IS_BACK_ON = "(lights?|codes?|warning)('s)?( (just|is|are|came|come|comes|went|turned|keeps|coming|has|popped)){0,3} " +
        "(on again|back on|back(?! (clean|clear|fine|good|empty|normal)$WORD_END))"
    private val TROUBLES = anyPhrase(
        "(won't|doesn't|didn't|wouldn't) (start|crank|turn over)", "(not|isn't) starting", "keeps (dying|stalling)", "stalled", "died(?! (down|off))", "dead(?! pedal)",
        "(broke|broken) (down|into)", "blew (up|a|the)", "blown", "seized", "threw a rod", "(engine|transmission|motor|clutch) is (shot|gone)", IS_BACK_ON,
        "stranded", "(i'm|we're) stuck", "side of the (road|highway|freeway)", "(got|have) a flat", "flat tire", "ran over a", "failed ((my|the|its) )?(inspection|emissions|smog)",
        "accident", "crashed", "wreck", "wrecked", "totaled", "rear ended", "backed into", HIT_BY_SOMEONE, HIT_SOMETHING, HIT_MY_CAR, "got (hit|towed|stolen|stuck)",
        "stole", "stolen", "keyed my", "smashed my", "ripped off", "locked my keys", "lost my (job|keys)", "divorce", "(rough|bad|long) (day|week)",
        "sucks", "hate (this|that|it|my|when)", "annoying", "frustrat(ing|ed)", "sick of", "tired of", "fed up", "ugh",
    )
    val BAD_NEWS = saysAnyPhrase(TROUBLES)
    val BAD_NEWS_DENIED = saysAnyPhrase(
        "(never|hasn't|haven't|wasn't|without)( [a-z0-9']+){0,3} $TROUBLES",
        "(no|not|isn't|aren't)( (a|an|any|been|in|really|completely|totally|that|even)){0,3} (dead|blown|stolen|stranded|accident|wreck|crashed|totaled|stuck|stalled|flat tire)",
        "(fixed|replaced|changed|swapped|repaired|patched)( [a-z0-9']+){0,2} $TROUBLES",
        "it was( (just|only|a|the|my)){1,3} (dead|blown|flat tire)", "(adapter|dongle)( [a-z]+)? $IS_BACK_ON",
    )

    private const val WORKING = "(fine|good|better|okay|ok|gone|working|running|fixed)"
    val UP_TO_A_FIX = Regex(
        "^(.* )?" + anyPhrase(
            "(i|we|he|she|they|shop|dealer|mechanic|guy|just|already|got( [a-z0-9']+){1,4}) fixed", "got (it|her|him) (going|started|running|working)",
            "now it (does|works|runs|starts|started)", "(it|that) works now", "now it's( all)? $WORKING",
            "(is|are|was|be|all|it's|that's|i'm|we're|they're)( all| running)? $WORKING now",
        ) + "(?![a-z0-9'])",
    )
}
