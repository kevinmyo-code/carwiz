package app.otto.cartesia

import app.otto.voice.Tone

private const val PACE = 1.5

enum class SonicVoice(val tone: Tone, val emotion: String?, val speed: Double, val opensWith: String = "") {
    Advisor(Tone.Advisor, "confident", PACE),
    Concerned(Tone.Concerned, "sympathetic", PACE),
    Steady(Tone.Steady, "calm", PACE),
    Relaxed(Tone.Relaxed, "happy", PACE),
    Glad(Tone.Glad, "enthusiastic", PACE),
    Laughing(Tone.Laughing, "happy", PACE, "[laughter] "),
    Guessing(Tone.Guessing, null, PACE),
    Sorry(Tone.Sorry, "apologetic", PACE),
    Slower(Tone.Slower, null, 1.0),
    ;

    companion object {
        const val VOICE = "3d83e30f-c31b-4f26-b442-7075feafa53a"

        fun of(tone: Tone): SonicVoice = entries.single { it.tone == tone }
    }
}
