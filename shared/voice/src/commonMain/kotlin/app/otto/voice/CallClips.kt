package app.otto.voice

import kotlin.random.Random

class CallClips(val picker: ClipPicker, val sounds: ClipSounds) {
    companion object {
        fun of(clips: FixedClips, random: Random): CallClips = CallClips(ClipPicker(clips, random), clips)
    }
}
