package app.otto.voice

import kotlin.random.Random

internal data class QuickSound(val kind: ClipKind, val clip: Clip) {
    val words: String = UserCues.wordsOf(clip.words)
}

internal class QuickSounds(private val library: ClipLibrary, private val random: Random) {
    private class LastPlay(val at: Int, val clip: Clip)

    private val lastPlays = mutableMapOf<String, LastPlay>()
    private var plays = 0

    fun next(kinds: List<ClipKind>, said: String): QuickSound? {
        val recorded = kinds.flatMap { kind -> library.variants(kind).map { QuickSound(kind, it) } }.ifEmpty { return null }
        val justSaid = " ${UserCues.wordsOf(said)} "
        val words = rested(recorded.map { it.words }.distinct().let { all -> all.filter { " $it " !in justSaid }.ifEmpty { all } }).random(random)
        val takes = recorded.filter { it.words == words }
        val picked = takes.filter { it.clip != lastPlays[words]?.clip }.ifEmpty { takes }.random(random)
        lastPlays[words] = LastPlay(plays++, picked.clip)
        return picked
    }

    private fun rested(words: List<String>): List<String> =
        words.filter { othersSince(it) >= OTHERS_BEFORE_A_REPEAT }.ifEmpty { listOf(words.minBy { lastPlays.getValue(it).at }) }

    private fun othersSince(words: String): Int = lastPlays[words]?.let { plays - 1 - it.at } ?: OTHERS_BEFORE_A_REPEAT

    private companion object {
        const val OTHERS_BEFORE_A_REPEAT = 3
    }
}
