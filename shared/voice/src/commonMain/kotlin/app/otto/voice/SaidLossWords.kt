package app.otto.voice

internal object SaidLossWords {
    private const val PERSON = "(dad|father|mom|mother|husband|wife|son|daughter|brother|sister|friend|buddy|kid|uncle|aunt|grand[a-z]+|dog|cat|puppy)"
    private const val FAMILY = "($PERSON|baby)"
    private const val LIMB = "(hand|arm|leg|foot|finger|thumb|wrist|elbow|shoulder|knee|ankle|face|eye|nose|neck)s?"
    private const val A_LIMB_OF_THE_CAR = "(control|wiper|rocker|pitman|idler|trailing|swing)"
    private const val A_CRASH = "an? ([a-z]+ )?(accident|crash|wreck)"
    private const val THE_CAR = "(over|it|(the|my|our|his|her) (car|truck|van|suv|jeep))"
    private const val AS_A_CAR_DOES = "( on (me|us)| at idle| at (a|the|every)( [a-z]+)? (light|sign|stop|intersection)| again| twice|" +
        "( \\|)?( and)?( now)?( (she|he))? (won't|wouldn't|doesn't) (start|crank|turn))"
    private const val SOMETHING_ELSE_THAN_AWAY = "(me|us|it|his|her|the|inspection|smog|emissions|down|with|out|by|up|on (the|it|that|this|my|your))"

    val HURT_OR_GONE = saysAnyPhrase(
        "passed away", "funeral", "hospital", "hospice", "icu", "cancer", "chemo", "heart attack", "(had|having) a stroke", "my late $FAMILY('s)?",
        "$PERSON('s|s?( [a-z0-9']+)?) died", "(he|she|baby)('s|( [a-z0-9']+)?) died(?!$AS_A_CAR_DOES)",
        "($FAMILY|he|she)('s|s?( [a-z0-9']+)?) passed(?! $SOMETHING_ELSE_THAN_AWAY$WORD_END)", "(lost|buried|burying) my $FAMILY",
        "$FAMILY('s| is) (dying(?! (on|to|for)$WORD_END)|sick(?! of)|gone( now)?${SaidClauses.END})",
        "(got|was|were|is|are|am|been|getting|[a-z]+'(s|m|re))( (?!(gonna|going|to|not) )[a-z0-9']+)? (hurt|injured|killed)",
        "hurt (my|his|her)( [a-z]+)? ($LIMB|back|head|hip|ribs?)", "(hurt|burned|burnt|cut|scalded|shocked|zapped) (myself|himself|herself)", "hit (my|his|her) head",
        "(burned|burnt|cut|broke|smashed|crushed|sliced|pinched) (my|his|her)( (?!$A_LIMB_OF_THE_CAR )[a-z]+)? $LIMB", "($LIMB|head|back) hurts",
        "(i'm|i am|(he|she|somebody|someone|$LIMB|head)('s| is| was)) bleeding(?! (the|my|air|brakes?|out)$WORD_END)",
        "(i|we|he|she|they)( have|'ve)? just (crashed|wrecked|(flipped|rolled)( $THE_CAR)*${SaidClauses.END})",
        "(i|we) just got (hit(?! with)|rear ended|t boned|(in|into) $A_CRASH)", "(?!it )[a-z0-9']+ just (hit|rear ended|t boned|ran into) (me|us)(?! (that|with|up)$WORD_END)",
    )
}
