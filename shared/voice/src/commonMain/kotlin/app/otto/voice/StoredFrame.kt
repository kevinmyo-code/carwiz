package app.otto.voice

import app.otto.model.rounded
import kotlin.time.Instant

sealed interface Measured {
    data class Value(val value: Double, val atLeast: Boolean = false) : Measured

    data class Failed(val reason: String) : Measured
}

data class FrameValue(val name: String, val unit: String, val decimals: Int, val measured: Measured, val signed: Boolean = false)

internal fun FrameValue.amount(value: Double): String = "${value.rounded(decimals, signed)} $unit"

val FrameValue.readAmount: String? get() = (measured as? Measured.Value)?.let { amount(it.value) }

val FrameValue.readFigure: String? get() = (measured as? Measured.Value)?.value?.rounded(decimals, signed)

sealed interface StoredFrame {
    data class Unavailable(val reason: String) : StoredFrame

    data object NoneStored : StoredFrame

    data class Frame(val code: String, val meaning: String?, val values: List<FrameValue>, val notInFrame: List<String>) : StoredFrame
}

data class SavedFrame(val frame: StoredFrame.Frame, val readAt: Instant, val codeGone: Boolean = false)
