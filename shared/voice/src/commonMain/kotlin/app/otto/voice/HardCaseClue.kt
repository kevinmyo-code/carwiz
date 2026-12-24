package app.otto.voice

internal enum class HardCaseClue {
    PartReplaced, PartHelped, NotFixed, CameBack, Fixed, ShopStumped, ShopFoundIt, ComesAndGoes, ChecksFine, NoCodes, Trouble;

    companion object {
        fun heardIn(line: String): Set<HardCaseClue> = line.split(SENTENCE_END).flatMapTo(mutableSetOf()) { sentence ->
            val clauses = SaidClauses.of(sentence).replace("'", "").split(" | ").filterNot(SUPPOSED::containsMatchIn).map { it.replace(NO_TROUBLE, " ") }
            val whole = clauses.joinToString(" ")
            HardCaseWords.rules.filter { it.heardIn(whole, clauses) }.map { it.clue }
        }

        private val SENTENCE_END = Regex("[.?!\n]+(\\s+|$)")
        private val SUPPOSED = Regex("^((and|but|or|so) )?(if|unless|in case|whether|what if) ")
        private val NO_TROUBLE = saysAnyPhrase("(no|any|without|zero)( more| other| real)? (problems?|issues?|trouble|troubles|noises?|leaks?|smoke)")
    }
}

internal class HardCaseRule(val clue: HardCaseClue, private val span: Span, private val says: Regex, private val unless: Regex? = null) {
    enum class Span { Clause, Sentence }

    fun heardIn(sentence: String, clauses: List<String>): Boolean =
        (if (span == Span.Sentence) listOf(sentence) else clauses).any { says.containsMatchIn(it) && unless?.containsMatchIn(it) != true }
}
