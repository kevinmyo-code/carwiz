package app.otto.voice

fun wav(samples: ShortArray, rate: Int = ReplyAudio.SAMPLE_RATE_HZ, channels: Int = 1): ByteArray {
    val data = samples.flatMap { listOf(it.toByte(), (it.toInt() shr 8).toByte()) }.toByteArray()
    fun int32(value: Int) = ByteArray(4) { (value shr (8 * it)).toByte() }
    fun int16(value: Int) = ByteArray(2) { (value shr (8 * it)).toByte() }
    val format = int16(1) + int16(channels) + int32(rate) + int32(rate * channels * 2) + int16(channels * 2) + int16(16)
    return "RIFF".encodeToByteArray() + int32(36 + data.size) + "WAVE".encodeToByteArray() +
        "fmt ".encodeToByteArray() + int32(format.size) + format + "LIST".encodeToByteArray() + int32(2) + byteArrayOf(0, 0) +
        "data".encodeToByteArray() + int32(data.size) + data
}
