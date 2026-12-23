package app.otto.bedrock

class EventStreamDecoder {
    private var carried = ByteArray(0)

    fun feed(bytes: ByteArray): List<ByteArray> {
        carried += bytes
        val frames = mutableListOf<ByteArray>()
        var start = 0
        while (carried.size - start >= PRELUDE_BYTES) {
            val total = carried.int(start)
            if (total < MIN_MESSAGE_BYTES || total > MAX_MESSAGE_BYTES) throw BedrockFailed("event stream frame has length $total")
            if (Crc32.of(carried, start, start + PRELUDE_LENGTHS_BYTES) != carried.int(start + PRELUDE_LENGTHS_BYTES)) throw BedrockFailed("event stream prelude failed its CRC")
            if (carried.size - start < total) break
            frames += whole(start, start + total)
            start += total
        }
        carried = carried.copyOfRange(start, carried.size)
        return frames
    }

    fun end() {
        if (carried.isNotEmpty()) throw BedrockFailed("event stream ended inside a frame, ${carried.size} bytes left")
    }

    private fun whole(start: Int, end: Int): ByteArray {
        if (Crc32.of(carried, start, end - CRC_BYTES) != carried.int(end - CRC_BYTES)) throw BedrockFailed("event stream message failed its CRC")
        return carried.copyOfRange(start, end)
    }

    companion object {
        private const val INT_BYTES = 4
        private const val CRC_BYTES = 4
        private const val PRELUDE_LENGTHS_BYTES = 8
        private const val PRELUDE_BYTES = 12
        private const val MIN_MESSAGE_BYTES = 16
        private const val MAX_MESSAGE_BYTES = 16 * 1024 * 1024

        fun message(frame: ByteArray): EventMessage {
            val headersLength = frame.int(INT_BYTES)
            val payloadStart = PRELUDE_BYTES + headersLength
            val payloadEnd = frame.size - CRC_BYTES
            if (headersLength < 0 || payloadStart > payloadEnd) throw BedrockFailed("event stream headers overrun the frame")
            return EventMessage(EventHeaders.read(frame, PRELUDE_BYTES, payloadStart), frame.copyOfRange(payloadStart, payloadEnd))
        }
    }
}

internal fun ByteArray.int(at: Int): Int =
    ((this[at].toInt() and 0xFF) shl 24) or ((this[at + 1].toInt() and 0xFF) shl 16) or ((this[at + 2].toInt() and 0xFF) shl 8) or (this[at + 3].toInt() and 0xFF)

internal fun ByteArray.short(at: Int): Int = ((this[at].toInt() and 0xFF) shl 8) or (this[at + 1].toInt() and 0xFF)
