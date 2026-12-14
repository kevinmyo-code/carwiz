package app.otto.gemini

import app.otto.voice.Tone

object GeminiToneStyle {
    private const val BASE = "a seasoned, down-to-earth mechanic with a deep, warm voice, confident and to the point, talking fast, like a busy mechanic between jobs"

    fun of(tone: Tone): String = when (tone) {
        Tone.Advisor -> BASE
        Tone.Concerned -> "$BASE, with gentle concern"
        Tone.Steady -> "$BASE, firm, unhurried and very clear"
        Tone.Relaxed -> "$BASE, relaxed and easygoing"
        Tone.Sorry -> "$BASE, sincere and apologetic"
        Tone.Slower -> "$BASE, speaking slowly and simply"
    }
}
