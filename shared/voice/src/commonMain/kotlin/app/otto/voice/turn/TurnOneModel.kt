package app.otto.voice.turn

import app.otto.voice.AudioWindow

fun interface TurnOneModel {
    fun step(audio: FloatArray, state: List<FloatArray>): TurnOneStep

    companion object {
        const val STEP_WINDOWS = 5
        const val STEP_SAMPLES = STEP_WINDOWS * AudioWindow.SAMPLES
        const val FRAMES = 8
        const val FRAME_SAMPLES = STEP_SAMPLES / FRAMES
        const val AUDIO = "audio"
        val AUDIO_SHAPE = longArrayOf(1, STEP_SAMPLES.toLong())
    }
}

class TurnOneStep(val over: FloatArray, val state: List<FloatArray>)

enum class TurnOneState(val input: String, vararg val shape: Long) {
    Audio("state_audio", 1, 304),
    Conv1("state_conv1", 1, 80, 2),
    Conv2("state_conv2", 1, 256, 2),
    Keys("state_k", 6, 4, 60, 64),
    Values("state_v", 6, 4, 60, 64),
    ValidKeys("state_k_valid", 60),
    LastLayer("state_h6", 60, 256),
    ;

    companion object {
        fun atStart(): List<FloatArray> = entries.map { state -> FloatArray(state.shape.fold(1L, Long::times).toInt()) }
    }
}
