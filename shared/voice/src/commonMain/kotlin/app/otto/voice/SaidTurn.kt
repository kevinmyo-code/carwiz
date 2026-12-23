package app.otto.voice

internal class SaidTurn(private val said: String) {
    val words = UserCues.wordsOf(said)
    private val spokenCount = split(words).count { it !in SaidTurnWords.HESITATIONS }
    private val opening = SaidTurnWords.withoutLeadInsBeforeANo(words)
    private val sentences = SentenceSplitter().run { feed(said) + listOfNotNull(flush()) }.filter { UserCues.wordsOf(it).isNotEmpty() }
    private val last = SaidSentence(sentences.lastOrNull().orEmpty())
    private val point = last.takeIf { it.orders } ?: sentences.filterNot(::isSmallTalk).map(::SaidSentence).lastOrNull { it.plainlyAsks } ?: last
    private val clauses = SaidClauses.of(said)
    private val speaksOfADanger = SafetyCondition.namedIn(said)
    private val waitsForAgreement = SaidQuestionWords.GUESSES.containsMatchIn(words) || !isAWordOrTwo && SaidQuestionWords.TAGGED_ON.containsMatchIn(words)

    val onlyHesitates: Boolean get() = spokenCount == 0
    val isAWordOrTwo: Boolean get() = spokenCount <= 2
    val someoneIsHurtOrGone: Boolean get() = SaidLossWords.HURT_OR_GONE.containsMatchIn(clauses)
    val isSmallTalk: Boolean get() = isSmallTalk(said)
    val wantsTheAllClear: Boolean
        get() = SaidQuestionWords.DRIVING_ON.containsMatchIn(words) || SaidQuestionWords.PLAYS_IT_DOWN.containsMatchIn(words) ||
            speaksOfADanger && (SaidQuestionWords.ALL_CLEAR.containsMatchIn(last.words) || BUT in words)
    val namesADanger: Boolean get() = speaksOfADanger && !point.opensLikeAQuestion && !point.wantsAYesOrNo && !waitsForAgreement
    val asksForAnAction: Boolean get() = point.asksForAnAction
    val asksAQuestion: Boolean get() = point.asks || waitsForAgreement || SaidQuestionWords.SUMS_UP.containsMatchIn(words)
    val thanksOrLeaves: Boolean get() = split(words).any { it in SaidTurnWords.CLOSING_WORDS }
    val trailsOff: Boolean get() = said.trimEnd().endsWith(',') || SaidTurnWords.UNFINISHED_ENDING.containsMatchIn(words)
    val hasBadNews: Boolean get() = SaidTroubleWords.BAD_NEWS.containsMatchIn(clauses.replace(SaidTroubleWords.BAD_NEWS_DENIED, "").replaceFirst(SaidTroubleWords.UP_TO_A_FIX, ""))
    val speaksOfOtto: Boolean get() = SaidTurnWords.OTTO.containsMatchIn(opening)
    val saysNo: Boolean get() = SaidTurnWords.SAYS_NO.containsMatchIn(opening)

    private companion object {
        const val BUT = " but "

        fun split(words: String): List<String> = words.split(' ').filter { it.isNotEmpty() }

        fun isSmallTalk(said: String): Boolean = SaidTurnWords.SMALL_TALK.matches(SaidTurnWords.withoutLeadInsBeforeAGreeting(UserCues.wordsOf(said)))
    }
}
