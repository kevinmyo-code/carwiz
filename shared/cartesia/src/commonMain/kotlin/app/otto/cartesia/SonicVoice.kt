package app.otto.cartesia

import app.otto.voice.Tone

enum class SonicVoice(val tone: Tone, val emotion: String?, val speed: Double?) {
    Advisor(Tone.Advisor, null, null),
    Concerned(Tone.Concerned, "sympathetic", null),
    Steady(Tone.Steady, "calm", null),
    Relaxed(Tone.Relaxed, "content", null),
    Sorry(Tone.Sorry, "apologetic", null),
    Slower(Tone.Slower, null, 0.8),
    ;

    companion object {
        const val VOICE = "0834f3df-e650-4766-a20c-5a93a43aa6e3"

        fun of(tone: Tone): SonicVoice = entries.single { it.tone == tone }
    }
}
