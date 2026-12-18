package app.otto.bedrock

object EventFrames {
    fun event(type: String, payload: String): ByteArray =
        frame(stringHeaders(":event-type" to type, ":content-type" to "application/json", ":message-type" to "event"), payload.encodeToByteArray())

    fun exception(type: String, message: String): ByteArray =
        frame(stringHeaders(":exception-type" to type, ":content-type" to "application/json", ":message-type" to "exception"), """{"message":"$message"}""".encodeToByteArray())

    fun stringHeaders(vararg headers: Pair<String, String>): ByteArray = headers.fold(ByteArray(0)) { all, (name, value) ->
        val nameBytes = name.encodeToByteArray()
        val valueBytes = value.encodeToByteArray()
        all + byteArrayOf(nameBytes.size.toByte()) + nameBytes + byteArrayOf(STRING) + short(valueBytes.size) + valueBytes
    }

    fun frame(headers: ByteArray, payload: ByteArray): ByteArray {
        val total = PRELUDE_BYTES + headers.size + payload.size + CRC_BYTES
        val lengths = int(total) + int(headers.size)
        val body = lengths + int(Crc32.of(lengths)) + headers + payload
        return body + int(Crc32.of(body))
    }

    fun int(value: Int): ByteArray = byteArrayOf((value ushr 24).toByte(), (value ushr 16).toByte(), (value ushr 8).toByte(), value.toByte())

    private fun short(value: Int): ByteArray = byteArrayOf((value ushr 8).toByte(), value.toByte())

    private const val STRING: Byte = 7
    private const val PRELUDE_BYTES = 12
    private const val CRC_BYTES = 4
}
