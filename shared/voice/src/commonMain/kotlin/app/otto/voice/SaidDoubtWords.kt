package app.otto.voice

internal object SaidDoubtWords {
    private const val HIS_ANSWER = "(answer|advice|diagnosis|diagnoses|tip|trick|guess|info|information|idea|suggestion|recommendation|steps|instructions|directions|story|call)"
    val WHAT_OTTO_SAID = saysAnyPhrase(
        "you$WORDS{0,3} (say|said|saying|tell|told|telling|called|mentioned|explained|gave|offered|suggested|recommended|sold|sent)", "your$WORDS{0,2} $HIS_ANSWER",
    )
    val DENIES = saysAnyPhrase(
        "not", "never", "cannot", "ain't", "[a-z]+n't", "but", "different", "opposite", "reverse", "backwards", "else", "instead", "wrong", "worse", "suddenly", "since when", "confus(ed|ing)",
        "(came|comes|coming|popped|right) back",
    )

    private const val ADVICE_OR_A_REMINDER = "(to|not to|about|something|(that|this|it)( (already|before|yourself))?${SaidClauses.END})"
    private const val JUST = "( (just|literally|clearly|literally just))?"
    private const val HIS_WORDS_THROWN_BACK = "(but|wait|no|thought|funny|earlier|now)( \\|)? you$JUST (said|told me|were (saying|telling me))"
    private const val HE_IS_WRONG = "(wrong|incorrect|mistaken|off|bad|useless|no help|nonsense|backwards)"
    val OBJECTS = Regex(
        "(^|\\| )((no|yeah|and|so|well|because|cause) )*you$JUST (said|told me)(?! $ADVICE_OR_A_REMINDER)|" + saysAnyPhrase(
            HIS_WORDS_THROWN_BACK, "you (swore|promised|insisted|claimed)", "thought (you|we)", "(didn't|weren't|haven't) you", "now you(('re| are) (saying|telling|calling|acting)| (say|tell|think|want))",
            "you$JUST (said|told me)(?! (to|not to|about)$WORD_END)( [a-z0-9'|]+){1,12} (now|today)", "(first|previously|earlier) it('s| was)( [a-z0-9'|]+){1,8} (then|now|today)",
            "you (keep|kept) [a-z]+ing", "make up your mind", "chang(ed?|ing) your (mind|story|answer|tune)", "contradict(s|ed|ing)?", "flip flop(ped|ping)?",
            "(the|exact|complete|total) (opposite|reverse)(?! (side|end|way|direction|corner|wheel)$WORD_END)", "something( [a-z]+)? different",
            "you('re| were| are|'ve been)( (?!not )[a-z]+){0,2} (wrong|incorrect|mistaken|way off|useless|(no|zero) help)", "you (got|had|have|heard|read)$WORDS{1,4} (wrong|backwards|mirrored)",
            "your( [a-z']+){1,3} (was|is|were|are)( [a-z]+)? $HE_IS_WRONG", "(wrong|bad|terrible|awful|useless|crappy|dumb|stupid|horrible) $HIS_ANSWER", "(was|is|been|of)( [a-z]+)? (no|zero) help", "not( [a-z]+)? (helpful|helping|buying|convinced)",
            "you( [a-z]+)? (misdiagnosed|(messed|screwed)( [a-z]+){0,2} up)", "you made (a mistake|(that|it|this) up)", "you (lied|misled|misheard|misunderstood|missed|forgot|ignored|suck)",
            "you (didn't|never|haven't) (answer|answered|tell|told|say|said|mention|mentioned|warn|warned)", "you (should|could)('ve| have)", "you were supposed to", "your fault",
            "(hate|sick of|tired of) (you|your|otto|talking to)", "(otto|you're|you are)( (?!not )[a-z0-9'|]+){0,4} (annoying|sucks|stupid|dumb|useless|frustrating)",
            "(that's|that is|that was|this is)( (?!not )[a-z]+)? (wrong|incorrect|false|nonsense|bull|bs|ridiculous)", "(that's|that is|it's) not( (even|really))? (it|right|true|correct|accurate)${SaidClauses.END}",
            "(can't|cannot|couldn't) be (it|right|true|the|a|an|that)", "(makes no|(doesn't|don't|didn't|not)( [a-z]+)? (make|making)( (any|much|a lot of))?) sense", "(doesn't|don't|didn't|not) (add|adding) up",
            "(don't|can't)( [a-z]+)? (believe|buy) (that|it|this|you)${SaidClauses.END}", "don't( [a-z]+)? think (that's|that is|that was|you)", "i( [a-z]+)? (disagree|doubt)", "no way (it|that|this|you|i|we|the|my)",
            "(not|isn't)( [a-z]+)? sure about (that|this|it)", "don't know about that", "(says|say|said) (different|otherwise)", "(doesn't|don't|didn't) (sound|seem|look|feel) right",
            "(tried|already (did|done|checked|changed|replaced)) (that|it|this|them|those|everything|both)( (already|too|twice|before))?${SaidClauses.END}",
        ).pattern,
    )

    private const val A_TROUBLE_THAT_STAYS = "(there|not|won't|can't|doesn't|isn't|the same|acting up|broken|bad|rough|loud|on${SaidClauses.END}|" +
        "(do|happen|mak|leak|shak|rattl|squeal|squeak|click|grind|misfir|overheat|stall|idl|smok|smell|vibrat|pull|blow|flash|blink|clunk|hesitat)(e?s|ing))"
    val DID_NOT_HELP = saysAnyPhrase(
        "(didn't|doesn't|did not|hasn't|haven't)( (really|even|actually))? (work|worked|help|helped|fix|fixed|solve|solved|change (anything|a thing)|do (anything|a thing|much|squat)|make (a|any) difference)",
        "(did|does|done|changed|fixed|helped) nothing", "nothing (changed|worked|works|helped|helps)", "no (luck|dice|difference|improvement)", "still $A_TROUBLE_THAT_STAYS", "only (helped|worked|lasted)",
        "(came|comes|popped) (right|straight) back", "((noise|sound|problem|leak|smell|shaking|shake|rattle|squeak|squeal|vibration)('s| is| came)|it came) back${SaidClauses.END}", "turns out it (wasn't|isn't)",
        "ma(de|kes|king)$WORDS{1,3} worse", "(got|getting|way) worse", "worse (now|than (before|ever))", "now (it|the|my)( [a-z]+)? (won't|doesn't|can't)",
        "wast(e|ed|ing)( [a-z]+){0,2} (time|money|bucks|dollars|day|weekend)", "(bucks|dollars|money|hours) (gone|down the drain|wasted)", "(bought|paid|replaced|changed|spent)$WORDS{0,5} for nothing",
    )
}
