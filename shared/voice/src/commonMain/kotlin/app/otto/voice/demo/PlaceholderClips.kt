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
        ClipKind.Filler to listOf(Placeholder(Clip("placeholder_filler_1", "One sec."), listOf(520))),
        ClipKind.Ack to listOf(Placeholder(Clip("placeholder_ack_1", "Mm-hm."), listOf(480))),
        ClipKind.NotedAck to listOf(Placeholder(Clip("placeholder_noted_ack_1", "Okay."), listOf(500))),
        ClipKind.QuestionAck to listOf(Placeholder(Clip("placeholder_question_ack_1", "Hmm."), listOf(440))),
        ClipKind.UpsetAck to listOf(Placeholder(Clip("placeholder_upset_ack_1", "Oh man."), listOf(480, 400))),
        ClipKind.Apology to listOf(Placeholder(Clip("placeholder_apology_1", "Sorry, I lost you there. Say that again?"), listOf(660, 440))),
        ClipKind.AppTurnApology to listOf(Placeholder(Clip("placeholder_app_turn_apology_1", "Sorry, I couldn't check the car just then."), listOf(550, 440))),
        ClipKind.LimitReached to listOf(Placeholder(Clip("placeholder_limit_reached_1", "Sorry, you've reached today's limit. I can help again tomorrow."), listOf(440, 330))),
        ClipKind.StillThere to listOf(Placeholder(Clip("placeholder_still_there_1", "Still there?"), listOf(440, 550))),
        ClipKind.IdleGoodbye to listOf(Placeholder(Clip("placeholder_idle_goodbye_1", "I'll let you go. Call me back anytime."), listOf(550, 440, 330))),
        ClipKind.WrapUp to listOf(Placeholder(Clip("placeholder_wrap_up_1", "That's as long as a call can run for now, so I'll let you go. Call me back if you need more."), listOf(550, 440, 330))),
        ClipKind.OutOfMinutes to listOf(Placeholder(Clip("placeholder_out_of_minutes_1", "Sorry, you've used today's testing minutes."), listOf(440, 330))),
        ClipKind.OutOfMonth to listOf(Placeholder(Clip("placeholder_out_of_month_1", "Sorry, you're out of talk time until next month. Call me back then."), listOf(440, 330))),
        ClipKind.CannotTalk to listOf(Placeholder(Clip("placeholder_cannot_talk_1", "Sorry, I can't talk right now. Try me again in a little while."), listOf(440, 330))),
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
