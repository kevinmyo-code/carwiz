package app.otto.voice

internal class LengthStop(length: ReplyLength?) {
    private val stopAfterWords = length?.stopAfterWords
    private val sentences = SentenceSplitter(cutsFirstClause = false)
    private var saidWords = 0
    private var stopped = false
    var droppedWords = 0
        private set

    fun feed(text: String): String = buildString { text.forEach { append(step(it)) } }

    fun end(): String = sentences.flush()?.takeIf { stopped }?.let(::onlyIfItWarns).orEmpty()

    private fun step(char: Char): String {
        val ended = sentences.feed(char.toString()).singleOrNull()
        if (stopped) return ended?.let(::onlyIfItWarns)?.plus(char).orEmpty()
        if (ended != null) {
            saidWords += wordsIn(ended)
            stopped = stopAfterWords != null && saidWords >= stopAfterWords
        }
        return char.toString()
    }

    private fun onlyIfItWarns(sentence: String): String? {
        if (SafetyCondition.namedIn(sentence) || SafetyWarning.heardIn(sentence)) return sentence
        droppedWords += wordsIn(sentence)
        return null
    }

    private fun wordsIn(sentence: String): Int = sentence.split(WHITESPACE).size

    private companion object {
        val WHITESPACE = Regex("\\s+")
    }
}
