package app.otto.voice

import kotlin.math.log10
import kotlin.math.sqrt

class LoudnessVoiceActivity(private val quietDb: Float = QUIET_DB, private val loudDb: Float = LOUD_DB) : VoiceActivity {
    override suspend fun speechProbability(window: AudioWindow): Float {
        val meanSquare = window.pcm.sumOf { (it.toDouble() / Short.MAX_VALUE).let { level -> level * level } } / window.pcm.size
        if (meanSquare == 0.0) return 0f
        val db = (10 * log10(meanSquare)).toFloat()
        return ((db - quietDb) / (loudDb - quietDb)).coerceIn(0f, 1f)
    }

    companion object {
        const val QUIET_DB = -55f
        const val LOUD_DB = -30f
    }
}
