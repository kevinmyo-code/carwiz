package app.otto.voice

import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

internal fun Flow<SpeechSound>.withoutOpeningSilence(quietFor: () -> Duration, onCut: (Duration) -> Unit): Flow<SpeechSound> = flow {
    var held: HeldOpening? = HeldOpening(ShortArray(0))

    suspend fun letGo(opening: HeldOpening) {
        held = null
        val cut = opening.cutAfter(quietFor())
        if (cut > 0) onCut(Playback.lasts(cut))
        emit(SpeechSound.Audio(ReplyAudio(opening.pcm.copyOfRange(cut, opening.pcm.size))))
    }

    collect { sound ->
        val opening = held
        when {
            opening == null -> emit(sound)
            sound is SpeechSound.Audio -> {
                val longer = HeldOpening(opening.pcm + sound.audio.pcm)
                if (longer.waitsAfter(quietFor())) held = longer else letGo(longer)
            }
            else -> {
                if (opening.pcm.isNotEmpty()) letGo(opening)
                emit(sound)
            }
        }
    }
    held?.takeIf { it.pcm.isNotEmpty() }?.let { letGo(it) }
}

private class HeldOpening(val pcm: ShortArray) {
    private val firstSound = pcm.indexOfFirst { abs(it.toInt()) > LOUDEST_SILENCE }
    private val hasSound = firstSound >= 0
    private val silence = if (hasSound) maxOf(0, firstSound - KEPT_BEFORE_SOUND) else pcm.size

    fun waitsAfter(quiet: Duration): Boolean = silence > 0 && quiet > Duration.ZERO && pcm.size - silence < IN_HAND

    fun cutAfter(quiet: Duration): Int = if (hasSound) minOf(silence, Playback.samplesIn(quiet)) else 0

    private companion object {
        const val LOUDEST_SILENCE = 100
        const val KEPT_BEFORE_SOUND = ReplyAudio.SAMPLE_RATE_HZ / 100
        val IN_HAND = Playback.samplesIn(200.milliseconds)
    }
}
