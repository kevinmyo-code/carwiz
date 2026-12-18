package app.otto.voice.turn

fun interface SmartTurnModel {
    fun finished(features: FloatArray): Float

    companion object {
        val FEATURES_SHAPE = longArrayOf(1, WhisperLogMel.N_MELS.toLong(), WhisperLogMel.N_FRAMES.toLong())
    }
}
