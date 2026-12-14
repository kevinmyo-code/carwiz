package app.otto.gemini

import app.otto.voice.Tone

object GeminiToneStyle {
    private const val ADVISOR = "pleasant, calm and clear, like a helpful service advisor"

    fun of(tone: Tone): String = when (tone) {
        Tone.Advisor -> ADVISOR
        Tone.Concerned -> "$ADVISOR, with gentle concern"
    }
}
