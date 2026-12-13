package app.otto.voice

import kotlin.time.TimeMark

class TalkCount {
    var shownChars = 0
        private set
    private val sentences = mutableListOf<Timed>()
    val spokenChars: Int get() = sentences.filter { it.starts.hasPassedNow() }.sumOf { it.chars }
    val heardChars: Int get() = sentences.takeWhile { it.ends.hasPassedNow() }.sumOf { it.chars }

    fun shown(text: String) {
        shownChars += text.length
    }

    fun spoken(chars: Int, starts: TimeMark, ends: TimeMark) {
        sentences += Timed(chars, starts, ends)
    }

    private class Timed(val chars: Int, val starts: TimeMark, val ends: TimeMark)
}
