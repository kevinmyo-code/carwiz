package app.otto.voice

import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

internal fun Flow<SpeechSound>.withoutLeadingSilence(quietFor: () -> Duration, onCut: (Duration) -> Unit): Flow<SpeechSound> = flow {
    var held: HeldStart? = HeldStart(ShortArray(0))

    suspend fun letGo(start: HeldStart) {
        held = null
        val cut = start.cutAfter(quietFor())
        if (cut > 0) onCut(Playback.lasts(cut))
        emit(SpeechSound.Audio(ReplyAudio(start.pcm.copyOfRange(cut, start.pcm.size))))
    }

    collect { sound ->
        val start = held
        when {
            start == null -> emit(sound)
            sound is SpeechSound.Audio -> {
                val longer = HeldStart(start.pcm + sound.audio.pcm)
                if (longer.waitsAfter(quietFor())) held = longer else letGo(longer)
            }
            else -> {
                if (start.pcm.isNotEmpty()) letGo(start)
                emit(sound)
            }
        }
    }
    held?.takeIf { it.pcm.isNotEmpty() }?.let { letGo(it) }
}

private class HeldStart(val pcm: ShortArray) {
    private val firstSound = pcm.indexOfFirst { abs(it.toInt()) > LOUDEST_SILENCE }
    private val hasSound = firstSound >= 0
    private val silence = if (hasSound) maxOf(0, firstSound - KEPT_BEFORE_SOUND) else pcm.size

    fun waitsAfter(quiet: Duration): Boolean = silence > 0 && quiet > Duration.ZERO && pcm.size - silence < IN_HAND

    fun cutAfter(quiet: Duration): Int = if (hasSound) minOf(silence, Playback.samplesIn(quiet)) else 0

    private companion object {
        const val LOUDEST_SILENCE = 100
        val KEPT_BEFORE_SOUND = Playback.samplesIn(10.milliseconds)
        val IN_HAND = Playback.samplesIn(200.milliseconds)
    }
}
