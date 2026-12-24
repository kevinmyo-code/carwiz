package app.otto.voice

import kotlin.random.Random

internal data class QuickSound(val kind: ClipKind, val clip: Clip) {
    val words: String = UserCues.wordsOf(clip.words)
    val heardAs: Set<String> = if (words in ONE_HESITATION) ONE_HESITATION else setOf(words)

    private companion object {
        val ONE_HESITATION = setOf("um", "uh")
    }
}

internal class QuickSounds(private val library: ClipLibrary, private val random: Random) {
    private class LastPlay(val at: Int, val clip: Clip)

    private val lastPlays = mutableMapOf<Set<String>, LastPlay>()
    private var plays = 0

    fun next(fitting: List<AckSound>, said: String): QuickSound? {
        val recorded = fitting.flatMap(::recordingsOf).ifEmpty { return null }
        val justSaid = " ${UserCues.wordsOf(said)} "
        val sounds = recorded.map { it.heardAs }.distinct()
        val sound = rested(sounds.filter { words -> words.none { " $it " in justSaid || it == RIGHT && A_SIDE.containsMatchIn(justSaid) } }.ifEmpty { sounds }).random(random)
        val takes = recorded.filter { it.heardAs == sound }
        val picked = takes.filter { it.clip != lastPlays[sound]?.clip }.ifEmpty { takes }.random(random)
        lastPlays[sound] = LastPlay(plays++, picked.clip)
        return picked
    }

    private fun recordingsOf(sound: AckSound): List<QuickSound> = library.variants(sound.kind).filter { it.words == sound.words }.map { QuickSound(sound.kind, it) }

    private fun rested(sounds: List<Set<String>>): List<Set<String>> =
        sounds.filter { othersSince(it) >= OTHERS_BEFORE_A_REPEAT }.ifEmpty { listOf(sounds.minBy { lastPlays.getValue(it).at }) }

    private fun othersSince(sound: Set<String>): Int = lastPlays[sound]?.let { plays - 1 - it.at } ?: OTHERS_BEFORE_A_REPEAT

    private companion object {
        const val OTHERS_BEFORE_A_REPEAT = 2
        const val RIGHT = "right"
        val A_SIDE = Regex("\\b(left|sides?|front|rear|back|drivers?|passengers?)\\b")
    }
}
