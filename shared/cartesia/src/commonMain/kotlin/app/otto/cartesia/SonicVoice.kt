package app.otto.cartesia

import app.otto.voice.Tone

private const val PACE = 1.3

enum class SonicVoice(val tone: Tone, val emotion: String?, val speed: Double) {
    Advisor(Tone.Advisor, "confident", PACE),
    Concerned(Tone.Concerned, "sympathetic", PACE),
    Steady(Tone.Steady, "calm", PACE),
    Relaxed(Tone.Relaxed, "content", PACE),
    Sorry(Tone.Sorry, "apologetic", PACE),
    Slower(Tone.Slower, null, 1.0),
    ;

    companion object {
        const val VOICE = "a825d201-a75b-4b03-8edb-3bf4471008cf"

        fun of(tone: Tone): SonicVoice = entries.single { it.tone == tone }
    }
}
