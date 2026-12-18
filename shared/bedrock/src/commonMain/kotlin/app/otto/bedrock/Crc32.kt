package app.otto.bedrock

internal object Crc32 {
    private const val POLYNOMIAL = 0xEDB88320.toInt()
    private const val BYTE_MASK = 0xFF
    private const val BITS_IN_BYTE = 8

    private val TABLE = IntArray(256) { index ->
        var crc = index
        repeat(BITS_IN_BYTE) { crc = if (crc and 1 != 0) (crc ushr 1) xor POLYNOMIAL else crc ushr 1 }
        crc
    }

    fun of(bytes: ByteArray, from: Int = 0, until: Int = bytes.size): Int {
        var crc = -1
        for (at in from until until) crc = TABLE[(crc xor bytes[at].toInt()) and BYTE_MASK] xor (crc ushr BITS_IN_BYTE)
        return crc.inv()
    }
}
