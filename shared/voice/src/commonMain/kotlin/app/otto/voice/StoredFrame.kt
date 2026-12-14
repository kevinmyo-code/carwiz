package app.otto.voice

sealed interface Measured {
    data class Value(val value: Double) : Measured

    data class Failed(val reason: String) : Measured
}

data class FrameValue(val name: String, val unit: String, val decimals: Int, val measured: Measured, val signed: Boolean = false)

sealed interface StoredFrame {
    data class Unavailable(val reason: String) : StoredFrame

    data object NoneStored : StoredFrame

    data class Frame(val code: String, val meaning: String?, val values: List<FrameValue>, val notInFrame: List<String>) : StoredFrame
}
