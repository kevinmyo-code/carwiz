package app.otto.voice

internal class SaidTurn(private val said: String) {
    val words = UserCues.wordsOf(said)
    private val spokenCount = split(words).count { it !in SaidTurnWords.HESITATIONS }
    private val opening = SaidTurnWords.withoutLeadInsBeforeANo(words)
    private val lastSentenceSaid = said.split(SENTENCE_BREAK).lastOrNull { UserCues.wordsOf(it).isNotEmpty() }.orEmpty()
    private val lastSentence = SaidTurnWords.withoutLeadIns(UserCues.wordsOf(lastSentenceSaid))
    private val lastClause = lastSentenceSaid.split(CLAUSE_BREAK).map { SaidTurnWords.withoutLeadIns(UserCues.wordsOf(it)) }.lastOrNull { it.isNotEmpty() }.orEmpty()
    private val clauseOpener = firstWord(lastClause)
    private val speaksOfADanger = SafetyCondition.namedIn(said)
    private val sentenceOpensLikeAQuestion = firstWord(lastSentence) in SaidTurnWords.QUESTION_OPENERS
    private val endsWithAQuestionMark = said.trimEnd().endsWith('?')
    private val wantsAYesOrNo = clauseOpener in SaidTurnWords.YES_OR_NO_OPENERS || endsWithAQuestionMark && clauseOpener !in SaidTurnWords.QUESTION_OPENERS
    private val waitsForAYes = SaidTurnWords.SUMS_UP.containsMatchIn(words) || !isAWordOrTwo && SaidTurnWords.TAG_QUESTION.containsMatchIn(words)
    private val ordersOtto = !endsWithAQuestionMark &&
        (SaidTurnWords.ORDER.containsMatchIn(lastSentence) || !sentenceOpensLikeAQuestion && SaidTurnWords.ORDER.containsMatchIn(lastClause))
    private val asksOttoHimself = !SaidTurnWords.ANYONE_COULD.containsMatchIn(lastSentence) && listOf(lastSentence, lastClause).any(SaidTurnWords.CAN_YOU::containsMatchIn)

    val onlyHesitates: Boolean get() = spokenCount == 0
    val isAWordOrTwo: Boolean get() = spokenCount <= 2
    val someoneIsHurtOrGone: Boolean get() = SaidTurnWords.HURT_OR_GONE.containsMatchIn(words)
    val isSmallTalk: Boolean get() = split(opening).size <= MOST_SMALL_TALK_WORDS && SaidTurnWords.SMALL_TALK.matches(SaidTurnWords.withoutLeadInsBeforeAGreeting(words))
    val wantsTheAllClear: Boolean get() = SaidTurnWords.DRIVING_ON.containsMatchIn(words) || speaksOfADanger && SaidTurnWords.ALL_CLEAR.containsMatchIn(lastSentence)
    val namesADanger: Boolean get() = speaksOfADanger && !sentenceOpensLikeAQuestion && !wantsAYesOrNo
    val asksForAnAction: Boolean get() = ordersOtto || asksOttoHimself
    val asksAQuestion: Boolean get() = endsWithAQuestionMark || sentenceOpensLikeAQuestion || clauseOpener in SaidTurnWords.QUESTION_OPENERS || waitsForAYes
    val thanksOrLeaves: Boolean get() = split(words).any { it in SaidTurnWords.CLOSING_WORDS }
    val trailsOff: Boolean get() = said.trimEnd().endsWith(',') || split(words).last() in SaidTurnWords.UNFINISHED_ENDINGS
    val hasBadNews: Boolean get() = SaidTurnWords.BAD_NEWS.containsMatchIn(words.replace(SaidTurnWords.BAD_NEWS_DENIED, ""))
    val speaksOfOtto: Boolean get() = SaidTurnWords.OTTO.containsMatchIn(words)
    val saysNo: Boolean get() = SaidTurnWords.SAYS_NO.containsMatchIn(opening)

    private companion object {
        const val MOST_SMALL_TALK_WORDS = 5
        val SENTENCE_BREAK = Regex("[.?!]+\\s+")
        val CLAUSE_BREAK = Regex("[,;]\\s+")

        fun split(words: String): List<String> = words.split(' ').filter { it.isNotEmpty() }

        fun firstWord(words: String): String = words.substringBefore(' ')
    }
}
