package app.otto.voice.demo

import app.otto.voice.AudioWindow
import app.otto.voice.VoiceActivity
import kotlin.math.sqrt

class LoudnessVoiceActivity : VoiceActivity {
    override suspend fun speechProbability(window: AudioWindow): Float {
        val power = window.pcm.sumOf { it.toDouble() * it } / window.pcm.size.coerceAtLeast(1)
        return if (sqrt(power) >= SPEECH_RMS) SPEECH else QUIET
    }

    private companion object {
        const val SPEECH_RMS = 800.0
        const val SPEECH = 0.9f
        const val QUIET = 0.1f
    }
}
