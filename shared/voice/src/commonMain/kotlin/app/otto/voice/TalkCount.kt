package app.otto.voice

class TalkCount(val guard: ToneGuard = ToneGuard()) {
    private val shown = StringBuilder()
    private val pieces = mutableListOf<ReplyText>()
    val shownChars: Int get() = shown.length
    val text: String get() = shown.toString()
    private val sentences = mutableListOf<SpokenSentence>()
    private var frozen: Frozen? = null
    val isFrozen: Boolean get() = frozen != null
    val spokenChars: Int get() = frozen?.spoken ?: sentences.filter { it.started }.sumOf { it.chars }
    val handedChars: Int get() = sentences.sumOf { it.chars }
    val heardChars: Int get() = frozen?.heard ?: sentences.takeWhile { it.heard }.sumOf { it.chars }

    fun shown(reply: ReplyText) {
        shown.append(reply.words)
        pieces += reply
    }

    fun shownFrom(chars: Int): List<ReplyText> {
        var start = 0
        return pieces.mapNotNull { piece ->
            val skip = (chars - start).coerceIn(0, piece.words.length)
            start += piece.words.length
            piece.copy(words = piece.words.drop(skip), tone = if (chars > 0) piece.tone.afterOpening else piece.tone).takeIf { it.words.isNotEmpty() }
        }
    }

    fun spoken(sentence: SpokenSentence) {
        if (frozen == null) sentences += sentence
    }

    fun freeze() {
        frozen = Frozen(spokenChars, heardChars)
    }

    private class Frozen(val spoken: Int, val heard: Int)
}
