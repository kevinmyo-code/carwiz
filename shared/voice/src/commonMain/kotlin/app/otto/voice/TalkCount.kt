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
    val sounding: Boolean get() = sentences.any { it.started && !it.heard }
    val takenIn: String get() = text.take(takenInChars)
    private val takenInChars: Int get() = frozen?.takenIn ?: sentences.takeWhile { it.takenIn }.sumOf { it.chars }
    var written = false
        private set

    fun shown(reply: ReplyText) {
        shown.append(reply.words)
        pieces += reply
    }

    fun allWritten() {
        written = true
    }

    fun shownFrom(chars: Int): List<ReplyText> {
        var start = 0
        return pieces.mapNotNull { piece ->
            val skip = (chars - start).coerceIn(0, piece.words.length)
            start += piece.words.length
            piece.copy(words = piece.words.drop(skip), tone = piece.tone.afterOpening).takeIf { it.words.isNotEmpty() }
        }
    }

    fun spoken(sentence: SpokenSentence) {
        if (frozen == null) sentences += sentence
    }

    fun freeze() {
        frozen = Frozen(spokenChars, heardChars, takenInChars)
    }

    private class Frozen(val spoken: Int, val heard: Int, val takenIn: Int)
}
