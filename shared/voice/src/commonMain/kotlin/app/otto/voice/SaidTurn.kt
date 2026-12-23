package app.otto.voice

internal class SaidTurn(private val said: String) {
    val words = UserCues.wordsOf(said)
    private val spokenCount = split(words).count { it !in SaidTurnWords.HESITATIONS }
    private val opening = SaidTurnWords.withoutLeadInsBeforeANo(words)
    private val sentences = SentenceSplitter().run { feed(said) + listOfNotNull(flush()) }.filter { UserCues.wordsOf(it).isNotEmpty() }
    private val told = sentences.filterNot(::isSmallTalk)
    private val last = SaidSentence((told.lastOrNull() ?: sentences.lastOrNull()).orEmpty())
    private val point = last.takeIf { it.orders } ?: told.map(::SaidSentence).lastOrNull { it.plainlyAsks } ?: last
    private val clauses = SaidClauses.of(said)
    private val stillWrong by lazy { clauses.replace(SaidTroubleWords.BAD_NEWS_DENIED, "").replaceFirst(SaidTroubleWords.UP_TO_A_FIX, "") }
    private val speaksOfADanger = SafetyCondition.namedIn(said)
    private val waitsForAgreement = anySentenceHas(SaidQuestionWords.GUESSES) || !isAWordOrTwo && SaidQuestionWords.TAGGED_ON.containsMatchIn(words)

    val onlyHesitates: Boolean get() = spokenCount == 0
    val isAWordOrTwo: Boolean get() = spokenCount <= 2
    val someoneIsHurtOrGone: Boolean get() = SaidLossWords.HURT_OR_GONE.containsMatchIn(clauses)
    val isSmallTalk: Boolean get() = isSmallTalk(said)
    val asksHowOttoIs: Boolean get() = SaidTurnWords.ENDS_IN_HOW_ARE_YOU.containsMatchIn(words)
    val wantsTheAllClear: Boolean
        get() = SaidQuestionWords.DRIVING_ON.containsMatchIn(words) || SaidQuestionWords.PLAYS_IT_DOWN.containsMatchIn(words) ||
            speaksOfADanger && (SaidQuestionWords.ALL_CLEAR.containsMatchIn(last.words) || BUT in words)
    val namesADanger: Boolean get() = speaksOfADanger && !point.opensLikeAQuestion && !point.wantsAYesOrNo && !waitsForAgreement && !objectsToOtto
    val mayTakeAnOkayForAYes: Boolean get() = !speaksOfOtto && (SaidPlanWords.PLANS.containsMatchIn(opening) || SaidPlanWords.SHRUGS.containsMatchIn(opening))
    val asksForAnAction: Boolean get() = point.asksForAnAction || anySentenceHas(SaidTurnWords.GOES_AHEAD)
    val objectsToOtto: Boolean
        get() = SaidDoubtWords.OBJECTS.containsMatchIn(clauses) ||
            !saysItDidNotHelp && SaidDoubtWords.WHAT_OTTO_SAID.containsMatchIn(words) && SaidDoubtWords.DENIES.containsMatchIn(words)
    val asksAQuestion: Boolean get() = point.asks || waitsForAgreement || anySentenceHas(SaidQuestionWords.SUMS_UP)
    val thanksOrLeaves: Boolean get() = split(words).any { it in SaidTurnWords.CLOSING_WORDS }
    val trailsOff: Boolean get() = said.trimEnd().endsWith(',') || SaidTurnWords.UNFINISHED_ENDING.containsMatchIn(words)
    val hasBadNews: Boolean get() = SaidTroubleWords.BAD_NEWS.containsMatchIn(stillWrong)
    val speaksOfOtto: Boolean get() = told.any { SaidTurnWords.OTTO.containsMatchIn(SaidTurnWords.withoutLeadInsBeforeANo(UserCues.wordsOf(it))) }
    val saysItDidNotHelp: Boolean get() = SaidDoubtWords.DID_NOT_HELP.containsMatchIn(clauses)
    val tellsOfAProblem: Boolean get() = SaidTroubleWords.A_PROBLEM.containsMatchIn(stillWrong)
    val saysNo: Boolean get() = SaidTurnWords.SAYS_NO.containsMatchIn(opening) && !SaidTurnWords.DOES_NOT_KNOW.containsMatchIn(words)

    private fun anySentenceHas(phrases: Regex): Boolean = sentences.any { phrases.containsMatchIn(UserCues.wordsOf(it)) }

    private companion object {
        const val BUT = " but "

        fun split(words: String): List<String> = words.split(' ').filter { it.isNotEmpty() }

        fun isSmallTalk(said: String): Boolean = SaidTurnWords.SMALL_TALK.matches(SaidTurnWords.withoutLeadInsBeforeAGreeting(UserCues.wordsOf(said)))
    }
}
