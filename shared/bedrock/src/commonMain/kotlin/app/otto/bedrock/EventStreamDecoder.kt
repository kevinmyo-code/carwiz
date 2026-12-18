package app.otto.bedrock

class EventStreamDecoder {
    private var carried = ByteArray(0)

    fun feed(bytes: ByteArray): List<EventMessage> {
        carried += bytes
        val messages = mutableListOf<EventMessage>()
        var start = 0
        while (carried.size - start >= PRELUDE_BYTES) {
            val total = carried.int(start)
            if (total < MIN_MESSAGE_BYTES || total > MAX_MESSAGE_BYTES) throw BedrockFailed("event stream frame has length $total")
            if (Crc32.of(carried, start, start + PRELUDE_LENGTHS_BYTES) != carried.int(start + PRELUDE_LENGTHS_BYTES)) throw BedrockFailed("event stream prelude failed its CRC")
            if (carried.size - start < total) break
            messages += message(start, total)
            start += total
        }
        carried = carried.copyOfRange(start, carried.size)
        return messages
    }

    fun end() {
        if (carried.isNotEmpty()) throw BedrockFailed("event stream ended inside a frame, ${carried.size} bytes left")
    }

    private fun message(start: Int, total: Int): EventMessage {
        val end = start + total
        if (Crc32.of(carried, start, end - CRC_BYTES) != carried.int(end - CRC_BYTES)) throw BedrockFailed("event stream message failed its CRC")
        val headersLength = carried.int(start + INT_BYTES)
        val headersStart = start + PRELUDE_BYTES
        val payloadStart = headersStart + headersLength
        if (headersLength < 0 || payloadStart > end - CRC_BYTES) throw BedrockFailed("event stream headers overrun the frame")
        return EventMessage(EventHeaders.read(carried, headersStart, payloadStart), carried.copyOfRange(payloadStart, end - CRC_BYTES))
    }

    private companion object {
        const val INT_BYTES = 4
        const val CRC_BYTES = 4
        const val PRELUDE_LENGTHS_BYTES = 8
        const val PRELUDE_BYTES = 12
        const val MIN_MESSAGE_BYTES = 16
        const val MAX_MESSAGE_BYTES = 16 * 1024 * 1024
    }
}

internal fun ByteArray.int(at: Int): Int =
    ((this[at].toInt() and 0xFF) shl 24) or ((this[at + 1].toInt() and 0xFF) shl 16) or ((this[at + 2].toInt() and 0xFF) shl 8) or (this[at + 3].toInt() and 0xFF)

internal fun ByteArray.short(at: Int): Int = ((this[at].toInt() and 0xFF) shl 8) or (this[at + 1].toInt() and 0xFF)
