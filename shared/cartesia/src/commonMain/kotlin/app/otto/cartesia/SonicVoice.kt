package app.otto.cartesia

import app.otto.voice.Tone

private const val PACE = 1.1

enum class SonicVoice(val tone: Tone, val emotion: String?, val speed: Double) {
    Advisor(Tone.Advisor, "confident", PACE),
    Concerned(Tone.Concerned, "sympathetic", PACE),
    Steady(Tone.Steady, "calm", PACE),
    Relaxed(Tone.Relaxed, "content", PACE),
    Sorry(Tone.Sorry, "apologetic", PACE),
    Slower(Tone.Slower, null, 1.0),
    ;

    companion object {
        const val VOICE = "3d83e30f-c31b-4f26-b442-7075feafa53a"

        fun of(tone: Tone): SonicVoice = entries.single { it.tone == tone }
    }
}
