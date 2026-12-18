package app.otto.voice

import kotlin.random.Random

class CallClips(val picker: ClipPicker, val sounds: ClipSounds)

class ClipSets(load: (ClipSet) -> FixedClips, random: Random) {
    private val sets = ClipSet.entries.associateWith { set -> lazy { load(set).let { CallClips(ClipPicker(it, random), it) } } }

    fun of(set: ClipSet): CallClips = sets.getValue(set).value
}
