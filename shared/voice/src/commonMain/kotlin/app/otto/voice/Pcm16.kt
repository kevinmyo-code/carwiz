package app.otto.voice

object Pcm16 {
    fun littleEndian(pcm: ShortArray): ByteArray = ByteArray(pcm.size * Short.SIZE_BYTES) { i ->
        val sample = pcm[i / Short.SIZE_BYTES].toInt()
        (if (i % Short.SIZE_BYTES == 0) sample else sample shr Byte.SIZE_BITS).toByte()
    }
}

class Pcm16Joiner {
    private var carried: Byte? = null
    val halfSampleLeft get() = carried != null

    fun join(bytes: ByteArray): ShortArray {
        val all = carried?.let { byteArrayOf(it) + bytes } ?: bytes
        carried = if (all.size % 2 == 1) all.last() else null
        return ShortArray(all.size / 2) { i -> ((all[2 * i].toInt() and BYTE) or (all[2 * i + 1].toInt() shl Byte.SIZE_BITS)).toShort() }
    }

    private companion object {
        const val BYTE = 0xFF
    }
}
