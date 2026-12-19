package app.otto.ios

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun FloatArray.toNsData(): NSData = usePinned { NSData.create(bytes = it.addressOf(0), length = (size * Float.SIZE_BYTES).toULong()) }

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun LongArray.toNsData(): NSData = usePinned { NSData.create(bytes = it.addressOf(0), length = (size * Long.SIZE_BYTES).toULong()) }

@OptIn(ExperimentalForeignApi::class)
internal fun NSData.toFloatArray(): FloatArray {
    val count = length.toInt() / Float.SIZE_BYTES
    require(count > 0) { "the model gave an empty tensor" }
    return FloatArray(count).apply { usePinned { memcpy(it.addressOf(0), bytes, length) } }
}
