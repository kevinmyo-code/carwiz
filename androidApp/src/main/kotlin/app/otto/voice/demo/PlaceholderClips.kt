package app.otto.voice.demo

import app.otto.voice.Clip
import app.otto.voice.ClipKind
import app.otto.voice.ClipLibrary
import app.otto.voice.ClipSounds
import app.otto.voice.ReplyAudio
import kotlin.math.PI
import kotlin.math.sin

object PlaceholderClips : ClipLibrary, ClipSounds {
    private class Placeholder(val clip: Clip, val notesHz: List<Int>)

    private val placeholders = mapOf(
        ClipKind.Pickup to listOf(
            Placeholder(Clip("placeholder_pickup_1", "Otto here!"), listOf(660, 880)),
            Placeholder(Clip("placeholder_pickup_2", "Hey, Otto here."), listOf(660, 990)),
        ),
        ClipKind.Filler to listOf(Placeholder(Clip("placeholder_filler_1", "One sec."), listOf(520))),
        ClipKind.Apology to listOf(Placeholder(Clip("placeholder_apology_1", "Sorry, I lost you there. Say that again?"), listOf(660, 440))),
    )
    private val notesById = placeholders.values.flatten().associate { it.clip.id to it.notesHz }

    override fun variants(kind: ClipKind): List<Clip> = placeholders[kind].orEmpty().map { it.clip }

    override fun pcm(clip: Clip): ShortArray {
        val notes = checkNotNull(notesById[clip.id]) { "no placeholder sound for ${clip.id}" }
        return notes.flatMap { tone(it).asIterable() }.toShortArray()
    }

    private fun tone(hz: Int): ShortArray = ShortArray(NOTE_SAMPLES) { i ->
        (sin(2 * PI * hz * i / ReplyAudio.SAMPLE_RATE_HZ) * LOUDNESS).toInt().toShort()
    }

    private const val NOTE_SAMPLES = ReplyAudio.SAMPLE_RATE_HZ * 3 / 20
    private const val LOUDNESS = 6_000
}
