package app.otto.voice

object MonoWav {
    private const val PCM = 1
    private const val BITS = 16
    private const val HEADER = 12
    private const val CHUNK_HEADER = 8

    fun pcm(bytes: ByteArray, rateHz: Int): ShortArray {
        require(bytes.size >= HEADER && bytes.ascii(0) == "RIFF" && bytes.ascii(8) == "WAVE") { "not a WAV file" }
        var at = HEADER
        var formatChecked = false
        while (at + CHUNK_HEADER <= bytes.size) {
            val size = bytes.int32(at + 4)
            val body = at + CHUNK_HEADER
            require(size >= 0 && body + size <= bytes.size) { "WAV chunk ${bytes.ascii(at)} runs past the file" }
            when (bytes.ascii(at)) {
                "fmt " -> formatChecked = checkFormat(bytes, body, rateHz)
                "data" -> {
                    require(formatChecked) { "WAV data comes before its format" }
                    return ShortArray(size / 2) { bytes.int16(body + 2 * it) }
                }
            }
            at = body + size + size % 2
        }
        throw IllegalArgumentException("WAV file has no data chunk")
    }

    private fun checkFormat(bytes: ByteArray, at: Int, rateHz: Int): Boolean {
        val format = bytes.int16(at).toInt()
        val channels = bytes.int16(at + 2).toInt()
        val rate = bytes.int32(at + 4)
        val bits = bytes.int16(at + 14).toInt()
        require(format == PCM && channels == 1 && bits == BITS && rate == rateHz) {
            "WAV is format $format, $channels channels, $bits bits at $rate Hz; the speaker plays mono $BITS-bit PCM at $rateHz Hz"
        }
        return true
    }

    private fun ByteArray.ascii(at: Int) = (at until at + 4).map { this[it].toInt().toChar() }.joinToString("")

    private fun ByteArray.int16(at: Int): Short = ((this[at].toInt() and 0xFF) or (this[at + 1].toInt() shl Byte.SIZE_BITS)).toShort()

    private fun ByteArray.int32(at: Int): Int = (0 until 4).fold(0) { word, i -> word or ((this[at + i].toInt() and 0xFF) shl (Byte.SIZE_BITS * i)) }
}
