package app.otto.voice

import kotlin.random.Random

class AckChoice(private val random: Random) {
    private var ackedLastTurn = false

    fun kindFor(said: String): ClipKind? {
        val words = WORD.findAll(said.lowercase()).map { it.value }.toList()
        val kind = when {
            words.size < MIN_WORDS -> null
            words.any { it in CLOSING_WORDS } -> null
            ackedLastTurn && random.nextFloat() < SKIP_AFTER_ACK -> null
            asks(said, words) -> ClipKind.QuestionAck
            else -> ClipKind.Ack
        }
        ackedLastTurn = kind != null
        return kind
    }

    private fun asks(said: String, words: List<String>): Boolean = said.trimEnd().endsWith('?') || words.first() in QUESTION_OPENERS

    companion object {
        const val MIN_WORDS = 3
        const val SKIP_AFTER_ACK = 0.5f
        private val WORD = Regex("[a-z0-9']+")
        private val CLOSING_WORDS = setOf("bye", "goodbye", "thanks", "thank")
        private val QUESTION_OPENERS = setOf(
            "what", "what's", "whats", "why", "how", "how's", "when", "where", "which", "who",
            "is", "are", "can", "could", "should", "would", "will", "does", "do", "did", "am", "was",
        )
    }
}
