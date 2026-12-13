package app.otto.voice

class TalkCount {
    private val shown = StringBuilder()
    val shownChars: Int get() = shown.length
    val text: String get() = shown.toString()
    private val sentences = mutableListOf<SpokenSentence>()
    private var frozen: Frozen? = null
    val isFrozen: Boolean get() = frozen != null
    val spokenChars: Int get() = frozen?.spoken ?: sentences.filter { it.started }.sumOf { it.chars }
    val handedChars: Int get() = sentences.sumOf { it.chars }
    val heardChars: Int get() = frozen?.heard ?: sentences.takeWhile { it.heard }.sumOf { it.chars }

    fun shown(text: String) {
        shown.append(text)
    }

    fun spoken(sentence: SpokenSentence) {
        if (frozen == null) sentences += sentence
    }

    fun freeze() {
        frozen = Frozen(spokenChars, heardChars)
    }

    private class Frozen(val spoken: Int, val heard: Int)
}
