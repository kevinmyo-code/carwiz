package app.otto.voice

import kotlin.time.TimeMark

class TalkCount {
    private val shown = StringBuilder()
    val shownChars: Int get() = shown.length
    val text: String get() = shown.toString()
    private val sentences = mutableListOf<Timed>()
    private var frozen: Frozen? = null
    val isFrozen: Boolean get() = frozen != null
    val spokenChars: Int get() = frozen?.spoken ?: sentences.filter { it.starts.hasPassedNow() }.sumOf { it.chars }
    val handedChars: Int get() = sentences.sumOf { it.chars }
    val heardChars: Int get() = frozen?.heard ?: sentences.takeWhile { it.ends.hasPassedNow() }.sumOf { it.chars }

    fun shown(text: String) {
        shown.append(text)
    }

    fun spoken(chars: Int, starts: TimeMark, ends: TimeMark) {
        if (frozen == null) sentences += Timed(chars, starts, ends)
    }

    fun freeze() {
        frozen = Frozen(spokenChars, heardChars)
    }

    private class Timed(val chars: Int, val starts: TimeMark, val ends: TimeMark)

    private class Frozen(val spoken: Int, val heard: Int)
}
