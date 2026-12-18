package app.otto.voice.turn

import app.otto.voice.AudioWindow

fun interface SileroModel {
    fun run(audio: FloatArray, state: FloatArray): SileroStep

    companion object {
        const val CONTEXT = 64
        const val STATE_SIZE = 2 * 128
        val AUDIO_SHAPE = longArrayOf(1, (CONTEXT + AudioWindow.SAMPLES).toLong())
        val STATE_SHAPE = longArrayOf(2, 1, 128)
    }
}

class SileroStep(val speech: Float, val state: FloatArray)
