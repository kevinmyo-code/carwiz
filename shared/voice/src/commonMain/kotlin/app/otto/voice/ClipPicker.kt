package app.otto.voice

import kotlin.random.Random

class ClipPicker(private val library: ClipLibrary, private val random: Random) {
    private val last = mutableMapOf<ClipKind, OttoLine>()

    fun greeting(opening: Opening): OttoLine {
        val recorded = library.variants(ClipKind.Pickup).filter { it.fits(opening) }.map(OttoLine::Recorded)
        return pick(ClipKind.Pickup, recorded.ifEmpty { SpokenGreetings.fitting(opening).map(OttoLine::Spoken) })
    }

    fun ring(): Ring = library.variants(ClipKind.Ring).firstOrNull()?.let(Ring::Recorded) ?: Ring.Tone

    fun next(kind: ClipKind): Clip {
        val variants = library.variants(kind).map(OttoLine::Recorded)
        check(variants.isNotEmpty()) { "no recorded $kind clip" }
        return pick(kind, variants).clip
    }

    private fun Clip.fits(opening: Opening): Boolean = opening is Opening.UserLeads || QUESTION !in words

    private fun <T : OttoLine> pick(kind: ClipKind, variants: List<T>): T {
        val fresh = variants.filter { it != last[kind] }.ifEmpty { variants }
        return fresh[random.nextInt(fresh.size)].also { last[kind] = it }
    }

    private companion object {
        const val QUESTION = '?'
    }
}
