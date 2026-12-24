package app.otto.voice

internal object SaidPlanWords {
    private const val A_GARAGE = "(in|to (the|my|a|our) (shop|mechanic|mechanic's|dealer|dealership|garage|guy))"
    private const val GETS_HELP_OR_DOES_A_STEP = "(pull|stop|park|call|tow|get (it|this|her|him|them) (towed|checked|looked|fixed|scanned|done)|get that|let you|do (that|it|this)( (now|right now))?$|try(?! (to|and))|" +
        "check( (it|that|the [a-z]+))?( (now|right now))?$|look for|see (if|what|how much)|order|buy|pick|take (it|her|him) $A_GARAGE|have (my|the|a)|find out|be (right )?(back|there)|turn|shut|start|" +
        "go (outside|out|check|look|get|grab)|grab|send|read|plug|book|wash|sell|text|tell|ask)"
    val PLANS = saysAnyPhrase(
        "(i'll|we'll|i will|we will|gonna|going to|(figured|thinking|thought) (i'd|we'd)|rather not|let's not|(plan|planning|hoping) (to|on))(?! ((just|probably|go ahead and|go and) )*$GETS_HELP_OR_DOES_A_STEP)",
        "(i'm|we're|i am|we are)( (just|only|still|already|probably))? (going|heading|headed|leaving|keeping|taking(?! (it|her|him) $A_GARAGE)|driving (it|to|home|on|up|out|down)|waiting (till|until|for (the|my))|" +
            "not (stopping|waiting|canceling|cancelling|bothering|worrying|fixing|paying|spending))",
    )

    private const val NO_SHRUG_AFTER_JUST = "([a-z]+ed|got|had|did|bought|put|went|came|found|hit|saw|heard|left|sold|drove|ran|blew|broke|said|told|made|took|lost|sitting|checking|calling|saying|kidding|chatting|wondering|curious|like|now|in|out|a (minute|sec|second|lot|ton|bunch|[0-9]+))"
    val SHRUGS = Regex(
        "(^|(^| )(?!(was|were) )[a-z0-9']+ )just(?! $NO_SHRUG_AFTER_JUST$WORD_END)|" + saysAnyPhrase(
            "though", "anyways?", "probably(?! (get|call|take|have|stop|pull|check|should)$WORD_END)", "guess(?! (so|not|go)$WORD_END)", "figured?(?! out$WORD_END)", "reckon", "likely", "enough", "whatever", "so what",
            "still (gonna|going|works|stops|starts|goes)", "(been|had|seen) worse", "overreact(s|ed|ing)?", "worry too much", "not worth", "driv(e)?able",
        ).pattern,
    )
}
