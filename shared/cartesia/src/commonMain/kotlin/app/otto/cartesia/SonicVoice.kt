package app.otto.cartesia

import app.otto.voice.Tone

private const val PACE = 1.3

enum class SonicVoice(val tone: Tone, val emotion: String?, val speed: Double) {
    Advisor(Tone.Advisor, null, PACE),
    Concerned(Tone.Concerned, "sympathetic", PACE),
    Steady(Tone.Steady, "calm", PACE),
    Relaxed(Tone.Relaxed, "content", PACE),
    Sorry(Tone.Sorry, "apologetic", PACE),
    Slower(Tone.Slower, null, 1.0),
    ;

    companion object {
        const val VOICE = "ed82c17b-4704-4d34-be43-5d19065acdf1"

        fun of(tone: Tone): SonicVoice = entries.single { it.tone == tone }
    }
}
