package app.otto.voice

internal class SaidSentence(said: String) {
    val words = SaidTurnWords.withoutLeadIns(UserCues.wordsOf(said))
    private val lastClause = said.split(CLAUSE_BREAK).map { SaidTurnWords.withoutLeadIns(UserCues.wordsOf(it)) }.lastOrNull { it.isNotEmpty() }.orEmpty()
    private val opener = openerOf(words)
    private val clauseOpener = openerOf(lastClause)
    private val endsWithAQuestionMark = said.trimEnd().endsWith('?')
    private val asksYesOrNoInside = SaidQuestionWords.ASKS_YES_OR_NO.containsMatchIn(words)
    private val asksOttoHimself = !SaidTurnWords.ANYONE_COULD.containsMatchIn(words) && listOf(words, lastClause).any(SaidTurnWords.CAN_YOU::containsMatchIn)

    val opensLikeAQuestion = opener in SaidQuestionWords.OPENERS
    val plainlyAsks = endsWithAQuestionMark || asksYesOrNoInside
    val wantsAYesOrNo = asksYesOrNoInside || clauseOpener in SaidQuestionWords.YES_OR_NO_OPENERS || endsWithAQuestionMark && clauseOpener !in SaidQuestionWords.OPENERS
    val asks = plainlyAsks || opensLikeAQuestion || clauseOpener in SaidQuestionWords.OPENERS || SaidQuestionWords.ASKS_INSIDE.containsMatchIn(words)
    val orders = !endsWithAQuestionMark && (SaidTurnWords.ORDER.containsMatchIn(words) || !opensLikeAQuestion && SaidTurnWords.ORDER.containsMatchIn(lastClause))
    val asksForAnAction = orders || asksOttoHimself

    private companion object {
        val CLAUSE_BREAK = Regex("[,;]\\s+")

        fun openerOf(words: String): String = if (SaidQuestionWords.OPENS_LIKE_A_QUESTION_BUT_ASKS_NONE.containsMatchIn(words)) "" else words.substringBefore(' ')
    }
}
