package app.otto.voice

import kotlin.random.Random

class ClipPicker(private val library: ClipLibrary, private val random: Random) {
    private val last = mutableMapOf<ClipKind, Clip>()

    fun next(kind: ClipKind): Clip {
        val variants = library.variants(kind)
        check(variants.isNotEmpty()) { "no recorded $kind clip" }
        val fresh = variants.filter { it != last[kind] }.ifEmpty { variants }
        return fresh[random.nextInt(fresh.size)].also { last[kind] = it }
    }
}
